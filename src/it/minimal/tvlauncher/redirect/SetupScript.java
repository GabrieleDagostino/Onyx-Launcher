// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT Licence.
package it.minimal.tvlauncher.redirect;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;

/**
 * Hands setup, instant-home and undo shell scripts to ADB:
 *   adb shell "content read --uri content://it.minimal.tvlauncher/setup | sh"
 */
public class SetupScript extends ContentProvider {
    public static final String AUTHORITY = "it.minimal.tvlauncher";
    public static final String COMMAND = "adb shell \"content read --uri content://" + AUTHORITY + "/setup | sh\"";

    public static String[] steps(String pkg) {
        return new String[]{
                "pm grant " + pkg + " android.permission.WRITE_SECURE_SETTINGS",
                "pm grant " + pkg + " android.permission.READ_LOGS",
                "appops set " + pkg + " SYSTEM_ALERT_WINDOW allow",
                "dumpsys deviceidle whitelist +" + pkg,
        };
    }

    static String script(String pkg) {
        StringBuilder sh = new StringBuilder();
        for (String step : steps(pkg)) {
            sh.append(step).append(" >/dev/null\n");
        }
        sh.append("am force-stop ").append(pkg).append('\n');
        sh.append("am start -n ").append(pkg).append("/.SetupActivity >/dev/null 2>&1\n");
        sh.append("echo 'Done. Onyx Launcher setup is opening on your TV.'\n");
        return sh.toString();
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        String path = uri.getPath();
        boolean instant = "/instant".equals(path);
        boolean undo = "/undo".equals(path);
        boolean atvSetup = "/atv-setup".equals(path);
        boolean atvUndo = "/atv-undo".equals(path);
        if (!(instant || undo || atvSetup || atvUndo || "/setup".equals(path)) || !"r".equals(mode)) {
            throw new FileNotFoundException();
        }
        try {
            File f = new File(getContext().getCacheDir(),
                    instant ? "instant.sh"
                            : undo ? "undo.sh"
                            : atvSetup ? "atv-setup.sh"
                            : atvUndo ? "atv-undo.sh"
                            : "setup.sh");
            FileOutputStream out = new FileOutputStream(f);
            String sh = instant ? FastHome.externalScript(getContext())
                    : undo ? UndoSetup.script(getContext())
                    : atvSetup ? AndroidTvHomeSetup.enableScript(getContext(), false) + "\n"
                    : atvUndo ? AndroidTvHomeSetup.restoreScript(getContext(), false) + "\n"
                    : script(getContext().getPackageName());
            out.write(sh.getBytes("UTF-8"));
            out.close();
            return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (java.io.IOException e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return "text/plain"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
