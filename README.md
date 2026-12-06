# Spotify Lyrics HUD v2 (Fabric 1.21.4) - bez API Spotify

Pokazuje aktualną piosenkę i **zsynchronizowany tekst z karaoke** w gładko zaokrąglonym okienku
oraz opcjonalnie jako "hologramy" dookoła gracza. Bez konta deweloperskiego, Client ID i Premium.
**Tylko Windows + aplikacja Spotify (nie przeglądarka).**

## Synchronizacja
Mod czyta dokładną pozycję utworu przez systemowy Windows Media Control (wbudowany PowerShell),
więc tekst trzyma się Spotify także po przewinięciu, pauzie i powtórce utworu.
Gdyby to się nie udało, mod przełącza się na tytuł okna Spotify (mniej dokładnie - wtedy pomaga klawisz J).

## Budowanie
GitHub: *Actions* -> workflow `build` -> pobierz jar z artefaktów. Lokalnie: Java 21 + Gradle 8.11, `gradle build`.
Do `mods/`: ten jeden jar + Fabric API dla 1.21.4.

## Użycie
- **K** - ustawienia: motyw, czcionka (Roboto, Open Sans, Montserrat, Poppins, Fira, Carlito, DM Sans, Liberation, Unifont),
  rozmiar okna, szerokość, rozmiar tekstu, synchro, karaoke, animacje. Okienko przesuwasz myszką.
- **J** - piosenka zaczęła się od nowa (tylko tryb awaryjny).
- **Napisy w świecie** (domyślnie WYŁ): rozmiar, odległość min/max, wolny środek widoku, czas widoczności.

Config: `config/spotifylyrics.json` (m.in. kolory motywu "Własny"). Teksty: https://lrclib.net
