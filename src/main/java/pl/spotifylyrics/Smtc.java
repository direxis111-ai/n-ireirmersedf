package pl.spotifylyrics;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Czyta DOKŁADNĄ pozycję utworu ze Spotify przez systemowy Windows Media Control (SMTC)
 * - bez API Spotify, bez logowania, bez Premium. Używa wbudowanego PowerShella.
 */
public final class Smtc {
    private Smtc() {}

    public static volatile long lastOk = 0;
    private static volatile Process proc;

    private static final String SCRIPT = """
$ErrorActionPreference='Stop'
[Console]::OutputEncoding=[System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask=([System.WindowsRuntimeSystemExtensions].GetMethods()|Where-Object{$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'})[0]
function Await($op,$type){$m=$asTask.MakeGenericMethod($type);$task=$m.Invoke($null,@($op));$task.Wait(-1)|Out-Null;$task.Result}
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
$tab=[char]9
$mgr=Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
while($true){
  try{
    $s=$null
    foreach($x in $mgr.GetSessions()){ if($x.SourceAppUserModelId -like '*Spotify*'){ $s=$x; break } }
    if($s -eq $null){ [Console]::Out.WriteLine('NONE') }
    else{
      $p=Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
      $t=$s.GetTimelineProperties()
      $playing=($s.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing')
      $pos=$t.Position.TotalMilliseconds
      if($playing){ $pos+=([DateTimeOffset]::UtcNow-$t.LastUpdatedTime).TotalMilliseconds }
      $dur=($t.EndTime-$t.StartTime).TotalMilliseconds
      $flag=0; if($playing){$flag=1}
      [Console]::Out.WriteLine(('OK',$p.Title,$p.Artist,[int64]$pos,[int64]$dur,$flag) -join $tab)
    }
  }catch{ [Console]::Out.WriteLine('ERR'+$tab+$_.Exception.Message) }
  [Console]::Out.Flush()
  Start-Sleep -Milliseconds 120
}
""";

    public static void start() {
        if (!WindowTitle.supported()) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Process p = proc;
            if (p != null) p.destroy();
        }));
        Thread t = new Thread(Smtc::run, "SpotifyLyrics-SMTC");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        while (true) {
            try {
                String enc = Base64.getEncoder().encodeToString(SCRIPT.getBytes(StandardCharsets.UTF_16LE));
                ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                        "-ExecutionPolicy", "Bypass", "-EncodedCommand", enc);
                pb.redirectErrorStream(true);
                proc = pb.start();
                BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) handle(line.replace("\uFEFF", ""));
            } catch (Exception ignored) {
            }
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static void handle(String line) {
        if (!line.startsWith("OK\t")) return;
        String[] p = line.split("\t", -1);
        if (p.length < 6) return;
        try {
            long pos = Long.parseLong(p[3].trim());
            long dur = Long.parseLong(p[4].trim());
            boolean playing = p[5].trim().equals("1");
            if (dur > 0) pos = Math.min(pos, dur);
            pos = Math.max(0, pos);
            lastOk = System.currentTimeMillis();
            SpotifyService.onSmtc(p[1], p[2], pos, dur, playing);
        } catch (NumberFormatException ignored) {
        }
    }
}
