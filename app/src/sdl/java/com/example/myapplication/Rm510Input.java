package com.example.myapplication;

import java.util.Locale;

// One producer (SDL's USB reader), one observer (bench UI).
final class Rm510Input {
    private int packets, valid, pressed, seen, size;
    private long received;
    private final int[] raw = new int[6], low = new int[6], high = new int[6];
    private byte[] last = new byte[0];
    private boolean freshRange = true;

    private static int word(byte[] p, int i) {
        return (p[i] & 255) | ((p[i+1] & 255) << 8);
    }

    synchronized void accept(byte[] p, long now) {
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
        freshRange = false;
        pressed = word(p,16);
        seen |= pressed;
    }

    synchronized void reset() {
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
        return new ViewData(live, state+"  •  USB "+packets+"  •  "+size+" Б  •  RM510 "+valid, b.toString());
    }

    static final class ViewData {
        final boolean live;
        final String status, details;
        ViewData(boolean live, String status, String details) {
            this.live = live;
            this.status = status;
            this.details = details;
        }
    }
}
