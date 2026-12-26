package it.minimal.tvlauncher.data;

import android.content.Context;
import android.content.Intent;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/** Discovers real TV HDMI / Tuner inputs on Fire TV / Android TV with graceful fallback. */
public final class TvInputsHelper {

    public static final class InputItem {
        public final String id;
        public final String label;
        public final String detail;
        public final boolean connected;
        public final String tvInputId; // null for fallback rows

        public InputItem(String id, String label, String detail, boolean connected, String tvInputId) {
            this.id = id;
            this.label = label;
            this.detail = detail;
            this.connected = connected;
            this.tvInputId = tvInputId;
        }
    }

    private TvInputsHelper() {}

    public static List<InputItem> loadInputs(Context c) {
        List<InputItem> out = new ArrayList<InputItem>();
        try {
            TvInputManager tim = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
            if (tim != null) {
                List<TvInputInfo> list = tim.getTvInputList();
                int idx = 1;
                for (TvInputInfo info : list) {
                    if (info.isHidden(c)) continue;
                    int type = info.getType();
                    if (type != TvInputInfo.TYPE_HDMI && type != TvInputInfo.TYPE_TUNER
                            && type != TvInputInfo.TYPE_COMPOSITE && type != TvInputInfo.TYPE_COMPONENT) {
                        continue;
                    }
                    CharSequence custom = info.loadCustomLabel(c);
                    CharSequence lbl = custom != null && custom.length() > 0 ? custom : info.loadLabel(c);
                    String label = lbl == null ? ("Ingresso " + idx) : lbl.toString();
                    int state = tim.getInputState(info.getId());
                    boolean connected = state == TvInputManager.INPUT_STATE_CONNECTED;
                    String detail = type == TvInputInfo.TYPE_TUNER ? "Antenna / TV Digitale"
                            : (connected ? "Segnale rilevato" : "Nessun segnale");
                    out.add(new InputItem("tv-" + idx, label, detail, connected, info.getId()));
                    idx++;
                }
            }
        } catch (Exception ignored) {
        }

        if (out.isEmpty()) {
            out.add(new InputItem("hdmi-1", "HDMI 1", "Apri selettore ingressi TV", true, null));
            out.add(new InputItem("hdmi-2", "HDMI 2 (eARC)", "Audio / Soundbar", true, null));
            out.add(new InputItem("hdmi-3", "HDMI 3", "Sorgente esterna", false, null));
            out.add(new InputItem("live-tv", "Live TV", "Antenna / Tuner", false, null));
        }
        return out;
    }

    public static boolean switchToInput(Context c, InputItem item) {
        if (item.tvInputId != null) {
            try {
                Uri uri = TvContract.buildChannelUriForPassthroughInput(item.tvInputId);
                Intent i = new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                return true;
            } catch (Exception ignored) {
            }
        }
        // Fallback: try Fire TV / Android TV input selector settings
        try {
            Intent i = new Intent("com.amazon.tv.action.VIEW_INPUTS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception ignored) {
        }
        try {
            c.startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
