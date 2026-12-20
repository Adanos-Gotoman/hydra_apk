package com.example.myapplication;

import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.*;
import android.view.*;
import java.util.Locale;
import org.libsdl.app.SDLActivity;

public final class SdlTestActivity extends SDLActivity {
    public static volatile boolean approved;
    public static volatile int usbState, packets, lastSize;
    private static volatile boolean direct;
    private static final Rm510Input input = new Rm510Input();
    public static void onUsbPacket(byte[] packet) {
        if (!approved) return;
        if (direct) input.accept(packet, SystemClock.elapsedRealtime());
        else {
            packets++;
            lastSize = packet.length;
        }
    }
    private int lastFrames, seen, lastState = -99;
    private long changed, logged;
    private final int[] low = new int[6], high = new int[6];
    private boolean started;
    private TextView status, info;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView label(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        direct = getIntent().getBooleanExtra("direct", false);
        input.reset();
        approved = getIntent().getBooleanExtra("bench", false) && b == null;
        usbState = packets = lastSize = 0;
        super.onCreate(b);
        if (!approved || mBrokenLibraries) { finish(); return; }
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.rgb(13,15,22));
        panel.setPadding(dp(20),dp(6),dp(20),dp(8));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(17, Color.WHITE);
        title.setText(direct ? "DJI RM510   /   USB v2" : "SDL 3.4.2   /   DJI RM510   •   2CA3:1501");
        bar.addView(title, new LinearLayout.LayoutParams(0,-2,1));
        Button clear = new Button(this);
        clear.setText("Сбросить");
        clear.setOnClickListener(v -> { if (direct) input.reset(); else { started = false; seen = 0; } });
        bar.addView(clear);
        Button exit = new Button(this);
        exit.setText("Назад");
        exit.setOnClickListener(v -> finish());
        bar.addView(exit);
        panel.addView(bar);
        status = label(15, Color.rgb(255,195,103));
        status.setText("Запуск SDL…");
        panel.addView(status);
        info = label(direct ? 14 : 15, Color.WHITE);
        info.setTypeface(Typeface.MONOSPACE);
        info.setPadding(0,dp(8),0,dp(8));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(info);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        addContentView(panel, new ViewGroup.LayoutParams(-1,-1));
    }

    public void report(int devices, int frames, int buttons, int[] axes) {
        if (direct) {
            reportDirect(devices, frames, buttons);
            return;
        }
        int[] values = axes.clone();
        runOnUiThread(() -> {
            if (isFinishing() || status == null) return;
            long now = SystemClock.elapsedRealtime();
            if (frames != lastFrames) { changed = now; lastFrames = frames; }
            boolean live = frames > 0 && buttons >= 0 && now - changed < 1000 && usbState == 1;
            String state = usbState == -1 ? "USB занят" : usbState == -2 ? "Ошибка чтения USB" :
                usbState == 0 ? "Ожидание USB" : buttons < 0 ? "Нет джойстика RM510" :
                live ? "Данные поступают" : "Нет свежих отчётов RM510";
            status.setTextColor(live ? Color.rgb(105,235,181) : Color.rgb(255,195,103));
            status.setText(state + "   •   USB " + packets + "   •   размер " + lastSize + " Б   •   RM510 " + frames);
            if (now - logged >= 2000 || lastState != usbState) {
                logged = now; lastState = usbState;
                android.util.Log.i("HYDRA_RC", "SDL usb=" + usbState + " packets=" + packets + " size=" + lastSize + " frames=" + frames + " devices=" + devices);
            }
            StringBuilder output = new StringBuilder("Ось     Сейчас       Мин       Макс\n");
            for (int i=0; i<6; i++) {
                if (live) {
                    low[i] = started ? Math.min(low[i],values[i]) : values[i];
                    high[i] = started ? Math.max(high[i],values[i]) : values[i];
                    output.append(String.format(Locale.ROOT,"A%d   %9d %9d %9d\n", i,values[i],low[i],high[i]));
                } else output.append("A").append(i).append("           —         —          —\n");
            }
            if (live) { started = true; seen |= buttons; }
            output.append("\nНажаты     ").append(live ? Rm510Input.names(buttons) : "—");
            output.append("\nЗамечены   ").append(Rm510Input.names(seen));
            info.setText(output);
        });
    }

    private void reportDirect(int devices, int frames, int buttons) {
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
