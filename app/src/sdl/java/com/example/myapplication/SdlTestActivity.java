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
    public static volatile int usbState;
    private static final Rm510Input input = new Rm510Input();
    public static void onUsbPacket(byte[] packet) {
        if (approved) input.accept(packet, SystemClock.elapsedRealtime());
    }
    private TextView status, info, prompt;
    private boolean testing;
    private Button buttons;
    private LinearLayout steps;
    private void selectStep(int i) {
        input.selectTest(i,SystemClock.elapsedRealtime(),usbState);
        for(int j=0;j<steps.getChildCount();j++) {
            Button b=(Button)steps.getChildAt(j);
            b.setTextColor(j==i ? Color.BLACK : Color.WHITE);
            b.setBackgroundColor(j==i ? 0xff58e4bd : 0xff253043);
        }
    }

    private void toggleButtons() {
        stopGuide();
        testing=!testing;
        showPanel(false);
        toggle.setVisibility(testing ? View.GONE : View.VISIBLE);
        identify.setVisibility(testing ? View.GONE : View.VISIBLE);
        steps.setVisibility(testing ? View.VISIBLE : View.GONE);
        buttons.setText(testing ? "К данным" : "Кнопки");
        info.setTextSize(testing ? 13 : 14);
        scroll.scrollTo(0,0);
        selectStep(testing ? 0 : -1);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (approved && testing && hasWindowFocus() && event.getRepeatCount()==0 &&
            (event.getAction()==KeyEvent.ACTION_DOWN || event.getAction()==KeyEvent.ACTION_UP)) {
            InputDevice device=event.getDevice();
            boolean gamepad=event.isFromSource(InputDevice.SOURCE_GAMEPAD) ||
                event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
                KeyEvent.isGamepadButton(event.getKeyCode()) ||
                (device!=null && (device.getVendorId()==0x2ca3 ||
                    device.getName().toLowerCase(Locale.ROOT).contains("dji")));
            if(gamepad && event.getKeyCode()!=KeyEvent.KEYCODE_BACK &&
                !event.isPrintingKey()) {
                input.androidButton(event.getKeyCode(),event.getScanCode(),event.getAction()==KeyEvent.ACTION_DOWN);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private Button identify, toggle;
    private ScrollView scroll;
    private RemotePanel remote;
    private void showPanel(boolean show) {
        remote.cancelBinding();
        buttons.setVisibility(show ? View.GONE : View.VISIBLE);
        remote.setVisibility(show ? View.VISIBLE : View.GONE);
        scroll.setVisibility(show ? View.GONE : View.VISIBLE);
        toggle.setText(show ? "Данные" : "Пульт");
    }
    private boolean guiding;
    private String saved = "";
    private static final String MAP_KEY = "rm510.axisLabels.v1";

    private void stopGuide() {
        remote.setEnabled(true);
        input.cancel();
        guiding = false;
        identify.setText("Оси");
        prompt.setVisibility(View.GONE);
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView label(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        input.reset();
        approved = getIntent().getBooleanExtra("bench", false) && b == null;
        usbState = 0;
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
        saved = getPreferences(MODE_PRIVATE).getString(MAP_KEY, "");
        remote = new RemotePanel(this, getPreferences(MODE_PRIVATE));
        toggle = new Button(this);
        toggle.setOnClickListener(v -> showPanel(remote.getVisibility()!=View.VISIBLE));
        bar.addView(toggle);
        identify = new Button(this);
        identify.setText("Оси");
        identify.setOnClickListener(v -> {
            if (guiding) { stopGuide(); return; }
            remote.cancelBinding();
            remote.setEnabled(false);
            input.begin();
            guiding = true;
            identify.setText("Отмена");
            prompt.setVisibility(View.VISIBLE);
        });
        bar.addView(identify);
        buttons=new Button(this);
        buttons.setText("Кнопки");
        buttons.setOnClickListener(v -> toggleButtons());
        bar.addView(buttons);
        Button clear = new Button(this);
        clear.setText("Сбросить");
        clear.setOnClickListener(v -> {
            stopGuide();
            remote.cancelBinding();
            input.reset();
            if (testing) selectStep(0);
        });
        bar.addView(clear);
        Button exit = new Button(this);
        exit.setText("Назад");
        exit.setOnClickListener(v -> finish());
        bar.addView(exit);
        panel.addView(bar);
        status = label(15, Color.rgb(255,195,103));
        status.setText("Ожидание USB…");
        panel.addView(status);
        prompt = label(15, Color.rgb(151,204,255));
        prompt.setVisibility(View.GONE);
        panel.addView(prompt);
        steps=new LinearLayout(this);
        steps.setVisibility(View.GONE);
        for(int i=0;i<Rm510Input.ButtonTest.STEPS.length;i++) {
            final int index=i;
            Button stepButton=new Button(this);
            stepButton.setText(Rm510Input.ButtonTest.STEPS[i]);
            stepButton.setTextSize(12);
            stepButton.setAllCaps(false);
            stepButton.setOnClickListener(v -> selectStep(index));
            steps.addView(stepButton,new LinearLayout.LayoutParams(0,dp(40),1));
        }
        panel.addView(steps);
        info = label(14, Color.WHITE);
        info.setTypeface(Typeface.MONOSPACE);
        info.setPadding(0,dp(8),0,dp(8));
        scroll = new ScrollView(this);
        scroll.addView(info);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        panel.addView(remote, new LinearLayout.LayoutParams(-1,0,1));
        showPanel(true);
        addContentView(panel, new ViewGroup.LayoutParams(-1,-1));
    }

    // Called by the SDL event loop. Input is decoded once in onUsbPacket.
    public void report() {
        runOnUiThread(() -> {
            if (isFinishing() || status == null) return;
            Rm510Input.ViewData v = input.read(SystemClock.elapsedRealtime(), usbState);
            status.setTextColor(v.live ? Color.rgb(105,235,181) : Color.rgb(255,195,103));
            status.setText(v.status);
            if(testing) {
                info.setText(input.testReport()+"Выберите этап, затем нажмите кнопку или переведите переключатель.\nПовторный выбор перезапишет строку. Сначала 2 секунды покоя.");
                return;
            }
            if (guiding) {
                String result = input.result();
                if (result != null && v.live) {
                    saved = result;
                    int[] ids = input.completedAxes();
                    android.content.SharedPreferences.Editor e = getPreferences(MODE_PRIVATE).edit();
                    for (int i=0; i<6; i++) e.putInt("axis.v1."+i,ids[i]);
                    e.putString(MAP_KEY, saved).apply();
                    remote.reload();
                    stopGuide();
                } else {
                    prompt.setText(v.live ? input.prompt() : "Ожидание свежих данных USB");
                }
            }
            if (remote.getVisibility()==View.VISIBLE) {
                remote.update(v);
                return;
            }
            String mapping = saved.isEmpty() || guiding ? "" : "Сохранённые оси RM510B\n" + saved;
            info.setText(mapping + v.details);
        });
    }

    @Override protected void onDestroy() {
        approved = false;
        super.onDestroy();
    }
}
