package com.example.myapplication;

import java.util.Locale;

// One producer (SDL's USB reader), one observer (bench UI).
final class Rm510Input {
    // Diagnostic labels only. Signed one-based indices encode axis and direction.
    static final class Guide {
        static final String[] instructions = {
            "Левый стик вправо", "Левый стик вверх", "Правый стик вправо",
            "Правый стик вверх", "Левое колесо вправо", "Правое колесо вправо"
        };
        private final int[] draft = new int[6];
        private int step, candidate;
        private long since = -1, last = -1;
        private boolean ready, returning;
        private String hint = "Отпустите стики и колёса";

        void interrupt() {
            candidate = 0;
            since = last = -1;
            ready = returning = false;
            hint = "Верните всё в центр";
        }

        void sample(int[] raw, long now) {
            if (step == 6) return;
            if (last >= 0 && now - last > 200) interrupt();
            last = now;
            int moving = 0, selected = 0;
            for (int i=0; i<6; i++) {
                int d = raw[i]-1024;
                if (Math.abs(d)>60) moving++;
                if (Math.abs(d)>=400) selected = d>0 ? i+1 : -i-1;
            }
            if (!ready || returning) {
                if (moving != 0) { since = -1; return; }
                if (since < 0) since = now;
                if (now-since < 250) return;
                if (returning) draft[step++] = candidate;
                returning = false;
                ready = true;
                since = -1;
                candidate = 0;
                hint = "Удерживайте до подсказки";
                return;
            }
            if (moving > 1) {
                interrupt();
                hint = "Движение по нескольким осям. Верните всё в центр";
                return;
            }
            if (selected == 0) { since = -1; candidate = 0; return; }
            for (int used : draft) if (Math.abs(used)==Math.abs(selected)) {
                interrupt();
                hint = "Эта ось уже определена. Верните всё в центр";
                return;
            }
            if (candidate != selected) { candidate = selected; since = now; }
            if (now-since >= 250) {
                returning = true;
                since = -1;
                hint = "Отпустите и верните в центр";
            }
        }

        String prompt() {
            if (step==6) return "Все оси определены";
            return (step+1)+"/6   "+instructions[step]+"\n"+hint;
        }

        String mapping() {
            if (step!=6) return null;
            StringBuilder result = new StringBuilder();
            for (int i=0; i<6; i++) {
                int v=draft[i];
                result.append(instructions[i]).append("  →  A").append(Math.abs(v)-1)
                    .append(v>0 ? " (+)" : " (−)").append('\n');
            }
            return result.toString();
        }
    }

    private Guide guide;
    synchronized void begin() { guide = new Guide(); }
    synchronized void cancel() { guide = null; }
    synchronized int[] completedAxes() {
        return guide != null && guide.step==6 ? guide.draft.clone() : null;
    }
    synchronized String result() { return guide == null ? null : guide.mapping(); }
    synchronized String prompt() { return guide == null ? "" : guide.prompt(); }

    // Sample every USB packet, including pulses shorter than one display refresh.
    static final class ButtonTest {
        static final String[] STEPS = {"Покой", "C1", "C2", "H", "Pause", "C", "N", "S"};
        private static final class Row {
            int count, initial, changed, last, other, head, headChanged;
            boolean started;
            String android = "—";
        }
        private final Row[] rows = new Row[STEPS.length];
        private int index = -1;

        void clear() {
            java.util.Arrays.fill(rows,null);
            index = -1;
        }
        void select(int i, int mask, boolean fresh) {
            if (i<0 || i>=rows.length) { index=-1; return; }
            index=i;
            Row r=rows[i]=new Row();
            r.started=fresh;
            r.initial=mask;
        }
        void packet(byte[] p) {
            if(index<0) return;
            Row r=rows[index];
            if(p.length!=18 || p[0]!=2 || p[1]!=14) { r.other++; return; }
            int mask=word(p,16);
            if(!r.started) { r.initial=mask; r.started=true; }
            if(r.count==0) r.head=word(p,2);
            r.headChanged |= r.head ^ word(p,2);
            r.changed |= r.initial ^ mask;
            r.last=mask;
            r.count++;
        }
        void key(int code, int scan, boolean down) {
            if(index<0) return;
            Row r=rows[index];
            String id=code+"/"+scan;
            if(down) r.android=id+" ↓";
            else r.android=id+(r.android.equals(id+" ↓") ? " ↓↑" : " ↑");
        }
        String report() {
            StringBuilder b=new StringBuilder("Тест     Кадры   Δ B    Итог   Δ 2–3   Прочие   Android key/scan\n");
            for(int i=0;i<rows.length;i++) {
                Row r=rows[i];
                b.append(index==i ? "› " : "  ");
                b.append(String.format(Locale.ROOT,"%-6s",STEPS[i]));
                if(r==null) b.append("  ·");
                else {
                    if(r.count==0) b.append("     0     —      —       —  ");
                    else b.append(String.format(Locale.ROOT,"%6d   %04X   %04X    %04X",r.count,r.changed,r.last,r.headChanged));
                    b.append(String.format(Locale.ROOT,"   %6d   %s",r.other,r.android));
                }
                b.append('\n');
            }
            return b.toString();
        }
    }
    private final ButtonTest test = new ButtonTest();
    synchronized void selectTest(int i,long now,int usb) {
        test.select(i,pressed,usb==1 && valid>0 && now-received<1000);
    }
    synchronized void androidButton(int code,int scan,boolean down) { test.key(code,scan,down); }
    synchronized String testReport() { return test.report(); }

    private int packets, valid, pressed, seen, size;
    private long received;
    private final int[] raw = new int[6], low = new int[6], high = new int[6];
    private byte[] last = new byte[0];
    private boolean freshRange = true;

    private static int word(byte[] p, int i) {
        return (p[i] & 255) | ((p[i+1] & 255) << 8);
    }

    synchronized void accept(byte[] p, long now) {
        test.packet(p);
        packets++;
        size = p.length;
        last = java.util.Arrays.copyOf(p, Math.min(18, size));
        if (size != 18 || p[0] != 2 || p[1] != 14) return;
        valid++;
        received = now;
        for (int i=0; i<6; i++) {
            raw[i] = word(p, 4+2*i);
            low[i] = freshRange ? raw[i] : Math.min(low[i], raw[i]);
            high[i] = freshRange ? raw[i] : Math.max(high[i], raw[i]);
        }
        if (guide != null) guide.sample(raw, now);
        freshRange = false;
        pressed = word(p,16);
        seen |= pressed;
    }

    synchronized void reset() {
        test.clear();
        guide = null;
        packets = valid = seen = pressed = size = 0;
        last = new byte[0];
        freshRange = true;
    }

    static String names(int mask) {
        StringBuilder text = new StringBuilder();
        for (int i=0; i<16; i++) if ((mask & (1<<i)) != 0) text.append("B").append(i).append(' ');
        return mask == 0 ? "—" : text.toString().trim();
    }

    synchronized ViewData read(long now, int usb) {
        boolean live = usb == 1 && valid > 0 && now - received < 1000;
        String state = usb == -1 ? "USB занят" : usb == -2 ? "Ошибка USB" :
            packets == 0 ? "Ожидание USB" : valid == 0 ? "Формат неизвестен" :
            live ? "Прямое чтение" : "Нет свежих отчётов";
        StringBuilder b = new StringBuilder("HEX ");
        for (byte x : last) b.append(String.format(Locale.ROOT,"%02X ", x & 255));
        b.append("\nОсь    Сейчас     Мин    Макс     Δ\n");
        for (int i=0; i<6; i++) {
            b.append(String.format(Locale.ROOT,"A%d   %8s %7s %7s %5s%n", i,
                live ? raw[i] : "—", freshRange ? "—" : low[i], freshRange ? "—" : high[i],
                freshRange ? "—" : high[i]-low[i]));
        }
        b.append("Нажаты     ").append(live ? names(pressed) : "—");
        b.append("\nЗамечены   ").append(names(seen));
        return new ViewData(live, state+"  •  USB "+packets+"  •  "+size+" Б  •  RM510 "+valid, b.toString(), raw, pressed, seen);
    }

    static final class ViewData {
        final boolean live;
        final String status, details;
        final int[] raw;
        final int pressed, seen;
        float deflection(int id) {
            if (!live || id==0 || id < -6 || id>6) return 0f;
            float d = (raw[Math.abs(id)-1]-1024)/660f;
            return Math.max(-1f,Math.min(1f, id<0 ? -d : d));
        }
        ViewData(boolean live, String status, String details, int[] raw, int pressed, int seen) {
            this.raw=raw.clone();
            this.pressed=live ? pressed : 0;
            this.seen=seen;
            this.live = live;
            this.status = status;
            this.details = details;
        }
    }
}
