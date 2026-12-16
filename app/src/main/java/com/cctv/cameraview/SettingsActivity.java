package com.cctv.cameraview;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private EditText ip, port, user, pass, channels, custom;
    private RadioButton mainStream, subStream;
    private CheckBox tcp, autostart;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        ip = findViewById(R.id.ip);
        port = findViewById(R.id.port);
        user = findViewById(R.id.user);
        pass = findViewById(R.id.pass);
        channels = findViewById(R.id.channels);
        custom = findViewById(R.id.custom);
        mainStream = findViewById(R.id.main_stream);
        subStream = findViewById(R.id.sub_stream);
        tcp = findViewById(R.id.tcp);
        autostart = findViewById(R.id.autostart);

        SharedPreferences p = Prefs.get(this);
        ip.setText(p.getString(Prefs.IP, ""));
        port.setText(p.getString(Prefs.PORT, "554"));
        user.setText(p.getString(Prefs.USER, "admin"));
        pass.setText(p.getString(Prefs.PASS, ""));
        channels.setText(p.getString(Prefs.CHANNELS, "1"));
        custom.setText(p.getString(Prefs.CUSTOM, ""));
        boolean sub = p.getBoolean(Prefs.SUB, false);
        mainStream.setChecked(!sub);
        subStream.setChecked(sub);
        tcp.setChecked(p.getBoolean(Prefs.TCP, true));
        autostart.setChecked(p.getBoolean(Prefs.AUTOSTART, true));

        findViewById(R.id.save).setOnClickListener(v -> save());
        findViewById(R.id.overlay).setOnClickListener(v -> requestOverlay());
        ip.requestFocus();
    }

    private void save() {
        String ipText = ip.getText().toString().trim();
        String customText = custom.getText().toString().trim();
        if (ipText.isEmpty() && customText.isEmpty()) {
            Toast.makeText(this, "Camera ka IP address daalein", Toast.LENGTH_LONG).show();
            ip.requestFocus();
            return;
        }
        Prefs.get(this).edit()
                .putString(Prefs.IP, ipText)
                .putString(Prefs.PORT, port.getText().toString().trim())
                .putString(Prefs.USER, user.getText().toString().trim())
                .putString(Prefs.PASS, pass.getText().toString())
                .putString(Prefs.CHANNELS, channels.getText().toString().trim())
                .putString(Prefs.CUSTOM, customText)
                .putBoolean(Prefs.SUB, subStream.isChecked())
                .putBoolean(Prefs.TCP, tcp.isChecked())
                .putBoolean(Prefs.AUTOSTART, autostart.isChecked())
                .putInt(Prefs.LAST_CAM, 0)
                .apply();
        Toast.makeText(this, "Save ho gaya", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void requestOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Auto-start permission pehle se mili hui hai ✔", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            Toast.makeText(this,
                    "Yeh TV is screen ko support nahi karta. Laptop se yeh command chalayein:\n"
                            + "adb shell appops set " + getPackageName() + " SYSTEM_ALERT_WINDOW allow",
                    Toast.LENGTH_LONG).show();
        }
    }
}
