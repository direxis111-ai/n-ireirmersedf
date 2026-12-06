package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Ustawienia napisów "hologramów" dookoła gracza. */
public class HoloScreen extends PanelScreen {
    private final Screen parent;
    private ButtonWidget onBtn, sizeBtn, minBtn, maxBtn, gapBtn, timeBtn;

    public HoloScreen(Screen parent) {
        super(Text.literal("Napisy w świecie"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int w = 250, x = (this.width - w) / 2, y = 34;

        onBtn = btn(x, y, w, () -> c.floating = !c.floating);
        y += 26;
        sizeBtn = stepper(x, y, w,
                () -> c.holoSize = clampf(c.holoSize - 0.1f, 0.4f, 4f),
                () -> c.holoSize = clampf(c.holoSize + 0.1f, 0.4f, 4f),
                () -> c.holoSize = 1f);
        y += 22;
        minBtn = stepper(x, y, w,
                () -> c.holoMinDist = clampf(c.holoMinDist - 0.5f, 1f, 12f),
                () -> { c.holoMinDist = clampf(c.holoMinDist + 0.5f, 1f, 12f); if (c.holoMaxDist < c.holoMinDist + 0.5f) c.holoMaxDist = c.holoMinDist + 0.5f; },
                () -> c.holoMinDist = 2.5f);
        y += 22;
        maxBtn = stepper(x, y, w,
                () -> c.holoMaxDist = clampf(Math.max(c.holoMinDist + 0.5f, c.holoMaxDist - 0.5f), 1.5f, 20f),
                () -> c.holoMaxDist = clampf(c.holoMaxDist + 0.5f, 1.5f, 20f),
                () -> c.holoMaxDist = Math.max(c.holoMinDist + 0.5f, 5f));
        y += 22;
        gapBtn = stepper(x, y, w,
                () -> c.holoCenterGap = Math.max(0, c.holoCenterGap - 5),
                () -> c.holoCenterGap = Math.min(90, c.holoCenterGap + 5),
                () -> c.holoCenterGap = 35);
        y += 22;
        timeBtn = stepper(x, y, w,
                () -> c.floatingSeconds = clampf(c.floatingSeconds - 1f, 2f, 20f),
                () -> c.floatingSeconds = clampf(c.floatingSeconds + 1f, 2f, 20f),
                () -> c.floatingSeconds = 5f);
        y += 30;
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b -> close()).dimensions(x, y, w, 20).build());
        refresh();
    }

    @Override
    protected void refresh() {
        Config c = Config.get();
        onBtn.setMessage(Text.literal("Napisy w świecie: " + SettingsScreen.onOff(c.floating)));
        sizeBtn.setMessage(Text.literal("Rozmiar napisów: " + Math.round(c.holoSize * 100) + "%"));
        minBtn.setMessage(Text.literal("Min. odległość: " + c.holoMinDist + " m"));
        maxBtn.setMessage(Text.literal("Maks. odległość: " + c.holoMaxDist + " m"));
        gapBtn.setMessage(Text.literal("Wolny środek widoku: ±" + c.holoCenterGap + "°"));
        timeBtn.setMessage(Text.literal("Czas widoczności: " + Math.round(c.floatingSeconds) + " s"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Napisy w świecie (hologramy dookoła Ciebie)", this.width / 2, 14, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Każda nowa linijka pojawia się obok Ciebie, z karaoke, w kolorach motywu.",
                this.width / 2, this.height - 28, 0xFFAAAAAA);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Środek widoku (celownik) zostaje wolny. Klik na środek = reset.",
                this.width / 2, this.height - 16, 0xFFAAAAAA);
        Hud.render(ctx, true);
    }

    @Override
    public void close() {
        Config.save();
        this.client.setScreen(parent);
    }
}
