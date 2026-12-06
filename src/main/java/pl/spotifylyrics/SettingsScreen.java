package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class SettingsScreen extends PanelScreen {
    private final Screen parent;
    private ButtonWidget modBtn, lyrBtn, karaokeBtn, animBtn, fontBtn, boldBtn, holoBtn,
            scaleBtn, widthBtn, textBtn, offsetBtn;
    private final List<ButtonWidget> themeBtns = new ArrayList<>();
    private boolean dragging;
    private double grabX, grabY;
    private int colX;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Spotify Lyrics HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config cfg = Config.get();
        int w = 276, hw = (w - 4) / 2;
        colX = this.width - w - 12;
        int x = colX;

        addDrawableChild(ButtonWidget.builder(Text.literal("Piosenka zaczęła się od nowa (resync)"), b -> SpotifyService.resync())
                .dimensions(x, 14, w, 20).build());

        modBtn = btn(x, 38, hw, () -> cfg.enabled = !cfg.enabled);
        lyrBtn = btn(x + hw + 4, 38, hw, () -> cfg.showLyrics = !cfg.showLyrics);
        karaokeBtn = btn(x, 60, hw, () -> cfg.karaoke = !cfg.karaoke);
        animBtn = btn(x + hw + 4, 60, hw, () -> cfg.animations = !cfg.animations);
        fontBtn = btn(x, 82, hw, () -> cfg.font = Hud.FONTS[(Hud.fontIndex(cfg) + 1) % Hud.FONTS.length][0]);
        boldBtn = btn(x + hw + 4, 82, hw, () -> cfg.bold = !cfg.bold);

        holoBtn = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            Config.save();
            this.client.setScreen(new HoloScreen(this));
        }).dimensions(x, 104, w, 20).build());

        themeBtns.clear();
        List<Theme> themes = Theme.all();
        int tbw = (w - 6) / 3;
        for (int i = 0; i < themes.size(); i++) {
            Theme th = themes.get(i);
            themeBtns.add(btn(x + (i % 3) * (tbw + 3), 139 + (i / 3) * 22, tbw, () -> cfg.theme = th.name()));
        }

        int rowY = 139 + ((themes.size() + 2) / 3) * 22 + 4;

        scaleBtn = stepper(x, rowY, hw,
                () -> cfg.scale = clampf(cfg.scale - 0.1f, 0.5f, 2.0f),
                () -> cfg.scale = clampf(cfg.scale + 0.1f, 0.5f, 2.0f),
                () -> cfg.scale = 1.0f);
        widthBtn = stepper(x + hw + 4, rowY, hw,
                () -> cfg.width = Math.max(120, cfg.width - 10),
                () -> cfg.width = Math.min(360, cfg.width + 10),
                () -> cfg.width = 190);

        rowY += 22;
        textBtn = stepper(x, rowY, hw,
                () -> cfg.textScale = clampf(cfg.textScale - 0.1f, 0.6f, 1.8f),
                () -> cfg.textScale = clampf(cfg.textScale + 0.1f, 0.6f, 1.8f),
                () -> cfg.textScale = 1.0f);
        offsetBtn = stepper(x + hw + 4, rowY, hw,
                () -> cfg.lyricsOffsetMs = Math.max(-10000, cfg.lyricsOffsetMs - 100),
                () -> cfg.lyricsOffsetMs = Math.min(10000, cfg.lyricsOffsetMs + 100),
                () -> cfg.lyricsOffsetMs = 0);

        rowY += 26;
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(x, rowY, w, 20).build());

        refresh();
    }

    static String onOff(boolean b) {
        return b ? "WŁ" : "WYŁ";
    }

    @Override
    protected void refresh() {
        Config cfg = Config.get();
        modBtn.setMessage(Text.literal("Mod: " + onOff(cfg.enabled)));
        lyrBtn.setMessage(Text.literal("Tekst: " + onOff(cfg.showLyrics)));
        karaokeBtn.setMessage(Text.literal("Karaoke: " + onOff(cfg.karaoke)));
        animBtn.setMessage(Text.literal("Animacje: " + onOff(cfg.animations)));
        fontBtn.setMessage(Text.literal("Czcionka: " + Hud.FONTS[Hud.fontIndex(cfg)][1]));
        boldBtn.setMessage(Text.literal("Pogrubienie: " + onOff(cfg.bold)));
        holoBtn.setMessage(Text.literal("Napisy w świecie (" + onOff(cfg.floating) + ")  >"));
        scaleBtn.setMessage(Text.literal("Okno: " + Math.round(cfg.scale * 100) + "%"));
        widthBtn.setMessage(Text.literal("Szerokość: " + cfg.width));
        textBtn.setMessage(Text.literal("Tekst: " + Math.round(cfg.textScale * 100) + "%"));
        offsetBtn.setMessage(Text.literal("Synchro: " + cfg.lyricsOffsetMs + " ms"));
        List<Theme> themes = Theme.all();
        for (int i = 0; i < themeBtns.size() && i < themes.size(); i++) {
            Theme th = themes.get(i);
            String label = (th.name().equals(cfg.theme) ? "▶ " : "") + th.name();
            themeBtns.get(i).setMessage(Text.literal(label).styled(s -> s.withColor(th.accent() & 0xFFFFFF)));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(this.textRenderer, "Motyw:", colX, 128, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "Przeciągnij okienko myszką, żeby zmienić jego pozycję",
                12, this.height - 28, 0xFFAAAAAA);
        ctx.drawTextWithShadow(this.textRenderer, SpotifyService.status, 12, this.height - 16, 0xFFFFFFFF);
        Hud.render(ctx, true);
    }

    private boolean overHud(double mx, double my) {
        Config c = Config.get();
        return mx >= c.x && mx <= c.x + Hud.boxW(c) && my >= c.y && my <= c.y + Hud.boxH(c);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overHud(mouseX, mouseY)) {
            dragging = true;
            grabX = mouseX - Config.get().x;
            grabY = mouseY - Config.get().y;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            Config c = Config.get();
            c.x = (int) Math.max(0, Math.min(this.width - Hud.boxW(c), mouseX - grabX));
            c.y = (int) Math.max(0, Math.min(this.height - Hud.boxH(c), mouseY - grabY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        Config.save();
        this.client.setScreen(parent);
    }
}
