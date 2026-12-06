package pl.spotifylyrics;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Wykrywa piosenkę z tytułu okna aplikacji Spotify (bez API, bez konta deweloperskiego).
 * Pozycję w utworze liczy lokalnie od momentu wykrycia zmiany piosenki.
 */
public final class SpotifyService {
    private SpotifyService() {}

    public static final class Track {
        public final String id, title, artist;
        public volatile long durationMs;
        public volatile long progressMs;
        public volatile long pollNanos;
        public volatile boolean playing;
        public volatile List<LyricLine> lyrics = List.of();
        /** 0 = ładowanie, 1 = jest tekst, 2 = brak tekstu */
        public volatile int lyricsState = 0;

        Track(String id, String title, String artist) {
            this.id = id;
            this.title = title;
            this.artist = artist;
        }

        public long position() {
            long p = progressMs;
            if (playing) p += (System.nanoTime() - pollNanos) / 1_000_000L;
            if (durationMs > 0) p = Math.min(p, durationMs);
            return Math.max(0, p);
        }
    }

    public static volatile Track track;
    public static volatile String status = "Szukam aplikacji Spotify...";
    private static ExecutorService lyricsExec;

    public static void start() {
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SpotifyLyrics-Poller");
            t.setDaemon(true);
            return t;
        });
        lyricsExec = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "SpotifyLyrics-Lyrics");
            t.setDaemon(true);
            return t;
        });
        Smtc.start();
        exec.scheduleWithFixedDelay(() -> {
            try {
                poll();
            } catch (Throwable e) {
                status = "Błąd: " + e.getMessage();
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    /** Ustawia pozycję bieżącej piosenki na 0 (gdy zaczęła się przed uruchomieniem moda). */
    public static void resync() {
        Track t = track;
        if (t != null) {
            t.progressMs = 0;
            t.pollNanos = System.nanoTime();
        }
    }

    /** Wywoływane z Smtc ~8x na sekundę: dokładna pozycja prosto ze Spotify. */
    public static void onSmtc(String title, String artist, long pos, long dur, boolean playing) {
        if (!Config.get().enabled || title == null || title.isBlank()) return;
        long nowN = System.nanoTime();
        String id = artist + "|" + title;
        Track cur = track;
        if (cur == null || !cur.id.equals(id)) {
            Track n = new Track(id, title, artist);
            n.durationMs = dur;
            n.progressMs = pos;
            n.pollNanos = nowN;
            n.playing = playing;
            track = n;
            fetchLyrics(n);
        } else {
            cur.progressMs = pos;
            cur.pollNanos = nowN;
            cur.playing = playing;
            if (dur > 0) cur.durationMs = dur;
        }
        status = "Połączono ✔ (dokładna synchronizacja)";
    }

    private static void poll() {
        if (!Config.get().enabled) return;
        if (System.currentTimeMillis() - Smtc.lastOk < 2500) return; // SMTC działa - on prowadzi
        if (!WindowTitle.supported()) {
            status = "Ten tryb działa tylko na Windowsie";
            track = null;
            return;
        }
        String title = WindowTitle.find();
        if (title == null) {
            track = null;
            status = "Nie wykryto aplikacji Spotify na komputerze";
            return;
        }
        int sep = title.indexOf(" - ");
        Track cur = track;

        if (sep < 0) { // "Spotify Free" / "Spotify Premium" = pauza lub nic nie gra
            if (cur != null && cur.playing) {
                cur.progressMs = cur.position();
                cur.playing = false;
            }
            status = cur == null ? "Spotify otwarty - nic nie gra" : "Pauza";
            return;
        }

        status = "Wykryto (tytuł okna, przybliżona synchronizacja): " + title;
        if (cur == null || !cur.id.equals(title)) {
            Track n = new Track(title, title.substring(sep + 3).trim(), title.substring(0, sep).trim());
            n.progressMs = 0;
            n.pollNanos = System.nanoTime();
            n.playing = true;
            track = n;
            fetchLyrics(n);
        } else if (!cur.playing) {
            cur.pollNanos = System.nanoTime();
            cur.playing = true;
        }
    }

    private static void fetchLyrics(Track t) {
        lyricsExec.submit(() -> {
            Lyrics.Result r = Lyrics.fetch(t.artist, t.title, t.durationMs);
            if (t.durationMs <= 0) t.durationMs = r.durationMs();
            t.lyrics = r.lines();
            t.lyricsState = r.lines().isEmpty() ? 2 : 1;
        });
    }
}
