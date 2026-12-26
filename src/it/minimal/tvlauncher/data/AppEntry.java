package it.minimal.tvlauncher.data;

import android.content.Intent;
import android.graphics.drawable.Drawable;

/** Mirrors a real installed TV / Android application record. */
public final class AppEntry {
    public final String packageName;
    public final String title;
    public final String category;
    public final String meta;
    public final String version;
    public final String sizeLabel;
    public final String badge;
    public final Drawable banner;     // Non-null => Treatment A (native TV banner)
    public final Drawable icon;       // Used for Treatment B, drawer & sheets
    public final int accentColor;     // Subtle radial ambient tint (ARGB with low alpha)
    public final int fallbackTint;    // Soft matte surface tint for Treatment B
    public final boolean isSystem;
    public final boolean isSystemSettingsShortcut;

    public AppEntry(String packageName, String title, String category, String meta,
                    String version, String sizeLabel, String badge,
                    Drawable banner, Drawable icon, int accentColor, int fallbackTint,
                    boolean isSystemSettingsShortcut) {
        this(packageName, title, category, meta, version, sizeLabel, badge,
                banner, icon, accentColor, fallbackTint, false, isSystemSettingsShortcut);
    }

    public AppEntry(String packageName, String title, String category, String meta,
                    String version, String sizeLabel, String badge,
                    Drawable banner, Drawable icon, int accentColor, int fallbackTint,
                    boolean isSystem, boolean isSystemSettingsShortcut) {
        this.packageName = packageName;
        this.title = title;
        this.category = category;
        this.meta = meta;
        this.version = version;
        this.sizeLabel = sizeLabel;
        this.badge = badge;
        this.banner = banner;
        this.icon = icon;
        this.accentColor = accentColor;
        this.fallbackTint = fallbackTint;
        this.isSystem = isSystem;
        this.isSystemSettingsShortcut = isSystemSettingsShortcut;
    }
}
