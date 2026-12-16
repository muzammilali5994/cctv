package com.cctv.cameraview;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

/** Saved camera settings + RTSP URL builder (Hikvision format). */
final class Prefs {
    static final String IP = "ip", PORT = "port", USER = "user", PASS = "pass",
            CHANNELS = "channels", SUB = "sub", TCP = "tcp", AUTOSTART = "autostart",
            CUSTOM = "custom", LAST_CAM = "last_cam";

    private Prefs() {}

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("cctv", Context.MODE_PRIVATE);
    }

    static boolean isConfigured(Context c) {
        SharedPreferences p = get(c);
        return !p.getString(IP, "").trim().isEmpty() || !p.getString(CUSTOM, "").trim().isEmpty();
    }

    static boolean useTcp(Context c) { return get(c).getBoolean(TCP, true); }

    static boolean autoStart(Context c) { return get(c).getBoolean(AUTOSTART, true); }

    /** One entry per camera: [label, url]. */
    static List<String[]> cameras(Context c) {
        SharedPreferences p = get(c);
        List<String[]> out = new ArrayList<>();

        String custom = p.getString(CUSTOM, "").trim();
        if (!custom.isEmpty()) {
            int n = 1;
            for (String line : custom.split("\\r?\\n")) {
                line = line.trim();
                if (!line.isEmpty()) out.add(new String[]{"Camera " + (n++), line});
            }
            if (!out.isEmpty()) return out;
        }

        String ip = p.getString(IP, "").trim();
        String port = p.getString(PORT, "554").trim();
        if (port.isEmpty()) port = "554";
        String user = p.getString(USER, "admin");
        String pass = p.getString(PASS, "");
        boolean sub = p.getBoolean(SUB, false);

        String auth = "";
        if (!user.isEmpty()) auth = Uri.encode(user) + ":" + Uri.encode(pass) + "@";

        for (String ch : p.getString(CHANNELS, "1").split(",")) {
            ch = ch.trim();
            if (ch.isEmpty()) continue;
            int num;
            try { num = Integer.parseInt(ch); } catch (NumberFormatException e) { continue; }
            String streamId = num + (sub ? "02" : "01");   // 101 = ch1 main, 102 = ch1 sub
            String url = "rtsp://" + auth + ip + ":" + port + "/Streaming/Channels/" + streamId;
            out.add(new String[]{"CH " + num + (sub ? " (sub)" : " (HD)"), url});
        }
        if (out.isEmpty()) {
            out.add(new String[]{"CH 1", "rtsp://" + auth + ip + ":" + port + "/Streaming/Channels/" + (sub ? "102" : "101")});
        }
        return out;
    }
}
