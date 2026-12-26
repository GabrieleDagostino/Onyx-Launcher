// Adapted from Home Redirect (https://github.com/Home-Redirect/firetv-home-redirect), MIT License.
package it.minimal.tvlauncher.redirect;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.Resources;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.util.Log;

/** Optional Home click sound loaded from Fire OS's own launcher resources. */
final class HomeSound {
    private static final String AMAZON = "com.amazon.tv.launcher";
    private static final String NAME = "ftv_system_nav_home_01";

    private static SoundPool pool;
    private static int sound;
    private static boolean on;

    private HomeSound() {}

    static void set(Context c, boolean wanted) {
        if (wanted == on) return;
        on = wanted;
        if (!wanted) {
            if (pool != null) pool.release();
            pool = null;
            sound = 0;
            return;
        }
        try {
            Resources r = c.createPackageContext(AMAZON, 0).getResources();
            int id = r.getIdentifier(NAME, "raw", AMAZON);
            if (id == 0) throw new Resources.NotFoundException(NAME);
            AssetFileDescriptor f = r.openRawResourceFd(id);
            final SoundPool p = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            pool = p;
            p.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
                @Override public void onLoadComplete(SoundPool from, int sampleId, int status) {
                    if (from != pool) return;
                    if (status == 0) sound = sampleId;
                }
            });
            p.load(f, 1);
            f.close();
        } catch (Exception e) {
            Log.i(RedirectService.TAG, "Home sound fallback click: " + e);
        }
    }

    static void play(Context c) {
        if (!on) return;
        if (pool != null && sound != 0) {
            pool.play(sound, 1f, 1f, 1, 0, 1f);
            return;
        }
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) am.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f);
    }
}
