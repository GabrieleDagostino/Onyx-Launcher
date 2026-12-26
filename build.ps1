# Builds Onyx Launcher APK without Gradle (Windows PowerShell).
# Requires: Android SDK (platforms/android-34, build-tools/36.0.0), NDK 28.2.x, JDK (11+).
$ErrorActionPreference = "Stop"

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$BuildTools = "$Sdk\build-tools\36.0.0"
$AndroidJar = "$Sdk\platforms\android-34\android.jar"
$NdkBin = "$Sdk\ndk\28.2.13676358\toolchains\llvm\prebuilt\windows-x86_64\bin"

$Aapt = "$BuildTools\aapt.exe"
$D8 = "$BuildTools\d8.bat"
$ZipAlign = "$BuildTools\zipalign.exe"
$ApkSigner = "$BuildTools\apksigner.bat"
$Clang = "$NdkBin\armv7a-linux-androideabi30-clang.cmd"
$Strip = "$NdkBin\llvm-strip.exe"

foreach ($tool in @($Aapt, $D8, $ZipAlign, $ApkSigner, $Clang, $Strip, $AndroidJar)) {
    if (-not (Test-Path $tool)) {
        throw "Missing required tool or SDK file: $tool"
    }
}

$BuildDir = "$Root\build"
if (Test-Path $BuildDir) { Remove-Item -Recurse -Force $BuildDir }
New-Item -ItemType Directory -Force -Path "$BuildDir\gen", "$BuildDir\classes", "$BuildDir\lib\armeabi-v7a" | Out-Null

Write-Host "[1/6] Compiling native Instant Home helper (libhomekeyd.so)..."
& $Clang -O2 -static -Wall -Wextra -Werror -o "$BuildDir\lib\armeabi-v7a\libhomekeyd.so" "$Root\native\homekeyd.c"
if ($LASTEXITCODE -ne 0) { throw "clang failed with exit code $LASTEXITCODE" }
& $Strip "$BuildDir\lib\armeabi-v7a\libhomekeyd.so"
if ($LASTEXITCODE -ne 0) { throw "llvm-strip failed with exit code $LASTEXITCODE" }

Write-Host "[2/6] Packaging resources and generating R.java..."
& $Aapt package -f -m -J "$BuildDir\gen" -M "$Root\AndroidManifest.xml" -S "$Root\res" -A "$Root\assets" -I $AndroidJar -F "$BuildDir\unsigned.apk"
if ($LASTEXITCODE -ne 0) { throw "aapt package failed with exit code $LASTEXITCODE" }

Write-Host "[3/6] Compiling Java sources (JDK --release 8)..."
$Sources = Get-ChildItem -Recurse "$Root\src", "$BuildDir\gen" -Filter "*.java" | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }
[System.IO.File]::WriteAllLines("$BuildDir\sources.txt", $Sources, (New-Object System.Text.UTF8Encoding($false)))
& javac --release 8 -encoding UTF-8 -Xlint:-options -classpath $AndroidJar -d "$BuildDir\classes" "@$BuildDir\sources.txt"
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

Write-Host "[4/6] Dexing classes with d8..."
$ClassFiles = Get-ChildItem -Recurse "$BuildDir\classes" -Filter "*.class" | ForEach-Object { $_.FullName }
[System.IO.File]::WriteAllLines("$BuildDir\classes.txt", $ClassFiles, (New-Object System.Text.UTF8Encoding($false)))
& $D8 --min-api 24 --lib $AndroidJar --output $BuildDir "@$BuildDir\classes.txt"
if ($LASTEXITCODE -ne 0) { throw "d8 failed with exit code $LASTEXITCODE" }

Write-Host "[5/6] Packing classes.dex and libhomekeyd.so into APK..."
Push-Location $BuildDir
try {
    & $Aapt add unsigned.apk classes.dex "lib/armeabi-v7a/libhomekeyd.so" | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "aapt add failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}

& $ZipAlign -f 4 "$BuildDir\unsigned.apk" "$BuildDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed with exit code $LASTEXITCODE" }

Write-Host "[6/6] Signing and verifying APK..."
$Ks = "$Root\release.keystore"
$Pass = "minimaltvlauncher"
if (-not (Test-Path $Ks)) {
    & keytool -genkeypair -keystore $Ks -storepass $Pass -keypass $Pass -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Onyx Launcher"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed with exit code $LASTEXITCODE" }
}

$OutApk = "$Root\OnyxLauncher.apk"
& $ApkSigner sign --v1-signing-enabled true --v2-signing-enabled true --ks $Ks --ks-pass "pass:$Pass" --key-pass "pass:$Pass" --out $OutApk "$BuildDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed with exit code $LASTEXITCODE" }
& $ApkSigner verify --verbose $OutApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed with exit code $LASTEXITCODE" }

$SizeKb = [Math]::Round((Get-Item $OutApk).Length / 1KB, 1)
Write-Host "SUCCESS: Built $OutApk ($SizeKb KB)"
