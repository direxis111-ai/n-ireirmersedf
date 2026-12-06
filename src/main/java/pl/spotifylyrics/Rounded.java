package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Zaokrąglone prostokąty rysowane w rozdzielczości ekranu (a nie w "dużych pikselach" GUI),
 * dzięki czemu rogi są gładkie, nawet przy dużym promieniu.
 */
public final class Rounded {
    private Rounded() {}

    /** Ile "drobnych pikseli" przypada na jednostkę GUI w aktualnej skali. */
    private static int k() {
        double gs = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int k = (int) Math.round(gs * Config.get().scale);
        return Math.max(1, Math.min(8, k));
    }

    private static int ins(int y, int R) {
        double dy = R - y - 0.5;
        return (int) Math.round(R - Math.sqrt(Math.max(0, (double) R * R - dy * dy)));
    }

    public static void fill(DrawContext c, int x, int y, int w, int h, int r, int color) {
        int K = k();
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        m.scale(1f / K, 1f / K, 1f);
        int W = w * K, H = h * K, R = Math.min(r * K, Math.min(W, H) / 2);
        for (int i = 0; i < R; i++) {
            int o = ins(i, R);
            c.fill(o, i, W - o, i + 1, color);
            c.fill(o, H - 1 - i, W - o, H - i, color);
        }
        c.fill(0, R, W, H - R, color);
        m.pop();
    }

    public static void box(DrawContext c, int x, int y, int w, int h, int r, int bg, int border) {
        int K = k();
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        m.scale(1f / K, 1f / K, 1f);
        int W = w * K, H = h * K, R = Math.min(r * K, Math.min(W, H) / 2);
        int T = K;
        int Ri = Math.max(0, R - T);
        for (int i = 0; i < R; i++) {
            int o = ins(i, R);
            int[] rows = {i, H - 1 - i};
            if (i < T) {
                for (int ry : rows) c.fill(o, ry, W - o, ry + 1, border);
            } else {
                int yi = i - T;
                int oi = T + (yi < Ri ? ins(yi, Ri) : 0);
                if (oi < o + 1) oi = o + 1;
                for (int ry : rows) {
                    c.fill(o, ry, oi, ry + 1, border);
                    c.fill(W - oi, ry, W - o, ry + 1, border);
                    c.fill(oi, ry, W - oi, ry + 1, bg);
                }
            }
        }
        c.fill(0, R, T, H - R, border);
        c.fill(W - T, R, W, H - R, border);
        c.fill(T, R, W - T, H - R, bg);
        m.pop();
    }
}
