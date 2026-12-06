package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * "Hologramy": linijki tekstu zakotwiczone w świecie dookoła gracza, z karaoke,
 * w kolorach motywu. Znikają po kilku sekundach.
 */
public final class Floating {
    private Floating() {}

    private record Item(String text, double x, double y, double z, long born, String tid, long start, long span) {}

    private static final List<Item> items = new ArrayList<>();
    private static String lastTid = "";
    private static int lastIdx = -2;

    public static void tick(String tid, int idx, String text, long start, long span, Config cfg) {
        if (!tid.equals(lastTid)) {
            lastTid = tid;
            lastIdx = idx;
            return;
        }
        if (idx == lastIdx) return;
        lastIdx = idx;
        if (text == null || text.isBlank()) return;
        spawn(text, tid, start, span, cfg);
    }

    private static void spawn(String text, String tid, long start, long span, Config cfg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        float yaw = cam.getYaw();
        ThreadLocalRandom r = ThreadLocalRandom.current();

        double minD = Math.max(0.5, cfg.holoMinDist);
        double maxD = Math.max(minD + 0.5, cfg.holoMaxDist);
        double gap = Math.max(0, Math.min(150, cfg.holoCenterGap));
        double lim = Math.max(gap + 15, 120);

        double bx = cp.x, by = cp.y, bz = cp.z;
        for (int attempt = 0; attempt < 12; attempt++) {
            double off = gap + r.nextDouble() * (lim - gap);
            if (r.nextBoolean()) off = -off;
            double ang = Math.toRadians(yaw + off);
            double d = minD + r.nextDouble() * (maxD - minD);
            double x = cp.x - Math.sin(ang) * d;
            double z = cp.z + Math.cos(ang) * d;
            double y = cp.y - 0.6 + r.nextDouble() * 1.8;
            bx = x; by = y; bz = z;
            boolean ok = true;
            for (Item it : items) {
                double dx = it.x - x, dy = it.y - y, dz = it.z - z;
                if (dx * dx + dy * dy + dz * dz < 1.2) { ok = false; break; }
            }
            if (ok) break;
        }
        items.add(new Item(text, bx, by, bz, System.nanoTime(), tid, start, span));
        while (items.size() > 8) items.remove(0);
    }

    private static Text karaokeText(String s, double n, int base, int sung, Style st) {
        MutableText out = Text.empty();
        int len = s.length();
        int whole = (int) Math.floor(Math.max(0, Math.min(len, n)));
        if (whole > 0) out.append(Text.literal(s.substring(0, whole)).setStyle(st.withColor(sung & 0xFFFFFF)));
        int next = whole;
        if (whole < len && n > whole) {
            int c = Hud.lerp(base, sung, (float) (n - whole));
            out.append(Text.literal(s.substring(whole, whole + 1)).setStyle(st.withColor(c & 0xFFFFFF)));
            next = whole + 1;
        }
        if (next < len) out.append(Text.literal(s.substring(next)).setStyle(st.withColor(base & 0xFFFFFF)));
        return out;
    }

    public static void render(DrawContext ctx, Config cfg, TextRenderer tr, Style st, Theme th) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || items.isEmpty()) return;
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();
        Vec3d fwd = Vec3d.fromPolar(cam.getPitch(), cam.getYaw());
        Vec3d right = fwd.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(fwd);
        double tanH = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        double aspect = (double) mc.getWindow().getFramebufferWidth() / Math.max(1, mc.getWindow().getFramebufferHeight());

        long now = System.nanoTime();
        float life = Math.max(1f, cfg.floatingSeconds);
        Iterator<Item> it = items.iterator();
        while (it.hasNext()) {
            Item i = it.next();
            float age = (now - i.born) / 1_000_000_000f;
            if (age >= life) { it.remove(); continue; }
            float a = Math.min(1f, age / 0.3f) * Math.min(1f, (life - age) / 1.0f);
            if (a < 0.05f) continue;

            Vec3d rel = new Vec3d(i.x - cp.x, i.y - cp.y + 0.12 * age, i.z - cp.z);
            double zc = rel.dotProduct(fwd);
            if (zc < 0.3) continue;
            double xc = rel.dotProduct(right);
            double yc = rel.dotProduct(up);
            double sx = (xc / (zc * tanH * aspect) * 0.5 + 0.5) * sw;
            double sy = (0.5 - yc / (zc * tanH) * 0.5) * sh;
            double s = (0.30 * cfg.holoSize) * sh / (zc * tanH * 2.0) / 9.0;
            s = Math.max(0.4, Math.min(6.0, s));
            if (sx < -300 || sx > sw + 300 || sy < -100 || sy > sh + 100) continue;

            double n;
            if (i.tid.equals(Hud.lastTid)) {
                n = Math.max(0.0, Math.min(1.0, (Hud.lastP - i.start) / (double) Math.max(1, i.span))) * i.text.length();
            } else {
                n = i.text.length();
            }
            Text t = karaokeText(i.text, n, th.text(), th.accent(), st);
            int w = tr.getWidth(t);

            MatrixStack m = ctx.getMatrices();
            m.push();
            m.translate((float) sx, (float) sy, 0f);
            m.scale((float) s, (float) s, 1f);
            ctx.drawText(tr, t, -w / 2, -4, ((int) (a * 255) << 24) | 0xFFFFFF, true);
            m.pop();
        }
    }
}
