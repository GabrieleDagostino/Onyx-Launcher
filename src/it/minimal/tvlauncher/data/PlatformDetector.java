package it.minimal.tvlauncher.data;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;

/** Detects Fire OS vs pure Android TV / Google TV, plus device/network details. */
public final class PlatformDetector {
    private static final String AMAZON_LAUNCHER = "com.amazon.tv.launcher";

    private PlatformDetector() {}

    public static boolean isFireOs(Context c) {
        String mfg = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase();
        String brand = Build.BRAND == null ? "" : Build.BRAND.toLowerCase();
        String model = Build.MODEL == null ? "" : Build.MODEL.toLowerCase();
        String display = Build.DISPLAY == null ? "" : Build.DISPLAY.toLowerCase();
        if (mfg.contains("amazon") || brand.contains("amazon") || model.startsWith("aft") || display.contains("fireos")) {
            return true;
        }
        try {
            c.getPackageManager().getPackageInfo(AMAZON_LAUNCHER, 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        try {
            c.getPackageManager().getPackageInfo("com.amazon.tv.settings.v2", 0);
            return true;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return false;
    }

    public static boolean isDefaultHomeApp(Context c) {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = c.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null
                    && c.getPackageName().equals(ri.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasSystemAlertWindow(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        return Settings.canDrawOverlays(c);
    }

    public static boolean hasReadLogs(Context c) {
        return c.checkSelfPermission("android.permission.READ_LOGS") == PackageManager.PERMISSION_GRANTED;
    }

    public static String deviceLabel() {
        String m = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        String model = Build.MODEL == null ? "" : Build.MODEL;
        if (model.toLowerCase().startsWith(m.toLowerCase())) return model;
        return (m + " " + model).trim();
    }

    public static String osLabel(Context c) {
        if (isFireOs(c)) {
            return "Fire OS (Android " + Build.VERSION.RELEASE + " · API " + Build.VERSION.SDK_INT + ")";
        }
        return "Android TV " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
    }

    public static String getNetworkSummary(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return null;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc == null || nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue;
                if (!nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue;
                if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
                if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    try {
                        WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                        if (wm != null) {
                            WifiInfo info = wm.getConnectionInfo();
                            String ssid = info == null ? null : info.getSSID();
                            if (ssid != null && ssid.length() > 0 && !"<unknown ssid>".equals(ssid)) {
                                return ssid.replace("\"", "");
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    return "Wi-Fi";
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String getLocalIpAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                if (!intf.isUp() || intf.isLoopback()) continue;
                String name = intf.getName() == null ? "" : intf.getName();
                if (name.matches("(tun|ppp|wg|tailscale|ipsec)[0-9]*")) continue;
                for (InetAddress addr : Collections.list(intf.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "IP-DELLA-TV";
    }
}
