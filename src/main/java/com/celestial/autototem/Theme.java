package com.celestial.autototem;

public final class Theme {
    public static final int ACCENT = 0xFF00DAFF;
    public static final int BACKDROP = 0xC0060A10;
    public static final int PANEL = 0xFF10151D;
    public static final int ROW = 0xFF19212C;
    public static final int ROW_HOVER = 0xFF222D3B;
    public static final int OFF = 0xFF44505F;
    public static final int TEXT = 0xFFF2F6FA;
    public static final int MUTED = 0xFF8D9AAB;

    private Theme() {
    }

    public static int mix(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = (from >>> shift) & 0xFF;
            int b = (to >>> shift) & 0xFF;
            result |= Math.round(a + (b - a) * t) << shift;
        }
        return result;
    }
}
