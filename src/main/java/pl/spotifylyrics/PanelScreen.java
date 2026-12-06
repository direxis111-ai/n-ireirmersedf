package pl.spotifylyrics;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Wspólna baza ekranów ustawień: przyciski i "steppery" (- wartość +). */
abstract class PanelScreen extends Screen {
    protected PanelScreen(Text title) {
        super(title);
    }

    protected abstract void refresh();

    protected ButtonWidget btn(int x, int y, int w, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            action.run();
            refresh();
        }).dimensions(x, y, w, 20).build());
    }

    /** Zwraca środkowy przycisk (etykieta; klik = reset). */
    protected ButtonWidget stepper(int x, int y, int w, Runnable minus, Runnable plus, Runnable reset) {
        btn(x, y, 20, minus).setMessage(Text.literal("-"));
        ButtonWidget mid = btn(x + 22, y, w - 44, reset);
        btn(x + w - 20, y, 20, plus).setMessage(Text.literal("+"));
        return mid;
    }

    protected static float clampf(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, Math.round(v * 100f) / 100f));
    }
}
