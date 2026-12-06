package pl.spotifylyrics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ustawienia zapisywane w config/spotifylyrics.json (można edytować ręcznie). */
public class Config {
    public boolean enabled = true;
    public boolean showLyrics = true;
    public boolean karaoke = true;
    public boolean animations = true;
    /** Id czcionki, np. minecraft:default, spotifylyrics:roboto */
    public String font = "minecraft:default";
    public boolean bold = false;
    public String theme = "Niebieski";

    // okienko
    public int x = 8;
    public int y = 8;
    public float scale = 1.0f;
    public int width = 190;
    public float textScale = 1.0f;
    /** Przesunięcie tekstu w ms (dodatnie = tekst wcześniej). */
    public int lyricsOffsetMs = 0;

    // napisy w świecie (hologramy dookoła gracza) - domyślnie wyłączone
    public boolean floating = false;
    public float floatingSeconds = 5f;
    public float holoSize = 1.0f;
    public float holoMinDist = 2.5f;
    public float holoMaxDist = 5.0f;
    /** Pas wolny na środku widoku (stopnie na każdą stronę) - tam napisy się nie pojawiają. */
    public int holoCenterGap = 35;

    // Motyw "Własny" - kolory w formacie #AARRGGBB albo #RRGGBB
    public String customBg = "#E6101820";
    public String customBorder = "#FF00E5A0";
    public String customAccent = "#FF00E5A0";
    public String customText = "#FFFFFFFF";
    public String customDim = "#FF8899AA";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("spotifylyrics.json");
    }

    public static Config get() {
        return instance;
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Config c = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), Config.class);
                if (c != null) instance = c;
            }
        } catch (Exception e) {
            System.err.println("[SpotifyLyrics] Nie można wczytać configu: " + e);
        }
        sanitize();
        save();
    }

    private static void sanitize() {
        Config c = instance;
        if (c.font == null) c.font = "minecraft:default";
        if (c.theme == null) c.theme = "Niebieski";
        c.width = Math.max(120, Math.min(360, c.width == 0 ? 190 : c.width));
        if (c.textScale < 0.5f || c.textScale > 2.5f) c.textScale = 1f;
        if (c.scale < 0.4f || c.scale > 3f) c.scale = 1f;
        if (c.holoSize <= 0f) c.holoSize = 1f;
        if (c.holoMinDist <= 0f) c.holoMinDist = 2.5f;
        if (c.holoMaxDist < c.holoMinDist) c.holoMaxDist = c.holoMinDist + 1f;
        if (c.floatingSeconds < 1f) c.floatingSeconds = 5f;
    }

    public static synchronized void save() {
        try {
            Files.writeString(path(), GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[SpotifyLyrics] Nie można zapisać configu: " + e);
        }
    }
}
