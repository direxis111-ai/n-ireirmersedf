package pl.spotifylyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pobiera zsynchronizowane teksty (format LRC) z darmowego API lrclib.net. */
public final class Lyrics {
    private Lyrics() {}

    public record Result(List<LyricLine> lines, long durationMs) {}

    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)\\]");

    public static Result fetch(String artist, String title, long durMs) {
        try {
            String a = Http.enc(artist.split("[,;]")[0].trim());
            String t = Http.enc(title);
            int dur = (int) Math.round(durMs / 1000.0);

            String url = "https://lrclib.net/api/get?artist_name=" + a + "&track_name=" + t
                    + (dur > 0 ? "&duration=" + dur : "");
            Http.Response r = Http.get(url, null);
            if (r.code() == 200) {
                Result res = fromObj(JsonParser.parseString(r.body()).getAsJsonObject());
                if (res != null) return res;
            }

            r = Http.get("https://lrclib.net/api/search?track_name=" + t + "&artist_name=" + a, null);
            if (r.code() == 200) {
                Result res = bestSynced(JsonParser.parseString(r.body()).getAsJsonArray(), durMs);
                if (res != null) return res;
            }

            r = Http.get("https://lrclib.net/api/search?q=" + Http.enc(artist + " " + title), null);
            if (r.code() == 200) {
                Result res = bestSynced(JsonParser.parseString(r.body()).getAsJsonArray(), durMs);
                if (res != null) return res;
            }
        } catch (Exception e) {
            System.err.println("[SpotifyLyrics] Błąd pobierania tekstu: " + e);
        }
        return new Result(List.of(), 0);
    }

    private static Result bestSynced(JsonArray arr, long durMs) {
        Result first = null, best = null;
        long bestDiff = Long.MAX_VALUE;
        for (JsonElement e : arr) {
            Result r = fromObj(e.getAsJsonObject());
            if (r == null) continue;
            if (first == null) first = r;
            if (durMs > 0 && r.durationMs() > 0) {
                long d = Math.abs(r.durationMs() - durMs);
                if (d < bestDiff) { bestDiff = d; best = r; }
            }
        }
        if (best != null && bestDiff <= 6000) return best;
        return first;
    }

    private static Result fromObj(JsonObject o) {
        if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) return null;
        List<LyricLine> l = parse(o.get("syncedLyrics").getAsString());
        if (l.isEmpty()) return null;
        long dur = o.has("duration") && !o.get("duration").isJsonNull()
                ? (long) (o.get("duration").getAsDouble() * 1000) : 0;
        return new Result(l, dur);
    }

    public static List<LyricLine> parse(String lrc) {
        List<LyricLine> out = new ArrayList<>();
        for (String line : lrc.split("\\R")) {
            Matcher m = TS.matcher(line);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long min = Long.parseLong(m.group(1));
                double sec = Double.parseDouble(m.group(2).replace(':', '.'));
                times.add(min * 60000L + (long) (sec * 1000));
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = line.substring(end).replaceAll("<\\d+:\\d+(\\.\\d+)?>", "").trim();
            for (long t : times) out.add(new LyricLine(t, text));
        }
        out.sort(Comparator.comparingLong(LyricLine::timeMs));
        return out;
    }
}
