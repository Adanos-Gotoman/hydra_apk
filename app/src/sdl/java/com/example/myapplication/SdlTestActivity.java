package com.example.myapplication;

import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.*;
import android.view.*;

import org.libsdl.app.SDLActivity;

public final class SdlTestActivity extends SDLActivity {
    public static volatile boolean approved;
    public static volatile int usbState;
    private static final Rm510Input input = new Rm510Input();
    public static void onUsbPacket(byte[] packet) {
        if (approved) input.accept(packet, SystemClock.elapsedRealtime());
    }
    private TextView status, info;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView label(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        approved = getIntent().getBooleanExtra("bench", false) && b == null;
        usbState = 0;
        input.reset();
        super.onCreate(b);
        if (!approved || mBrokenLibraries) { finish(); return; }
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.rgb(13,15,22));
        panel.setPadding(dp(20),dp(6),dp(20),dp(8));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(17, Color.WHITE);
        title.setText("DJI RM510   /   USB v2");
        bar.addView(title, new LinearLayout.LayoutParams(0,-2,1));
        Button clear = new Button(this);
        clear.setText("Сбросить");
        clear.setOnClickListener(v -> { input.reset(); });
        bar.addView(clear);
        Button exit = new Button(this);
        exit.setText("Назад");
        exit.setOnClickListener(v -> finish());
        bar.addView(exit);
        panel.addView(bar);
        status = label(15, Color.rgb(255,195,103));
        status.setText("Запуск SDL…");
        panel.addView(status);
        info = label(14, Color.WHITE);
        info.setTypeface(Typeface.MONOSPACE);
        info.setPadding(0,dp(8),0,dp(8));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(info);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        addContentView(panel, new ViewGroup.LayoutParams(-1,-1));
    }

    public void report(int devices, int frames, int buttons, int[] axes) {
        runOnUiThread(() -> {
            if (isFinishing() || status == null) return;
            Rm510Input.ViewData v = input.read(SystemClock.elapsedRealtime(), usbState);
            status.setTextColor(v.live ? Color.rgb(105,235,181) : Color.rgb(255,195,103));
            status.setText(v.status);
            info.setText(v.details + "\nSDL   устройств " + devices + "   RM510 " +
                (buttons >= 0 ? "открыт" : "не открыт") + "   кадров " + frames);
        });
    }

    @Override protected void onDestroy() {
        approved = false;
        super.onDestroy();
    }
}
