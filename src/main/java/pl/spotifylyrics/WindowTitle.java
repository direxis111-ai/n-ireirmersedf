package pl.spotifylyrics;

import com.sun.jna.Platform;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;

import java.util.ArrayList;
import java.util.List;

/** Odczytuje tytuł okna aplikacji Spotify (Windows). Gdy gra: "Wykonawca - Tytuł". */
public final class WindowTitle {
    private WindowTitle() {}

    public static boolean supported() {
        return Platform.isWindows();
    }

    /** Zwraca tytuł okna Spotify albo null, gdy aplikacja nie jest uruchomiona. */
    public static String find() {
        if (!supported()) return null;
        List<String> titles = new ArrayList<>();
        try {
            User32.INSTANCE.EnumWindows((WinDef.HWND hwnd, com.sun.jna.Pointer data) -> {
                char[] buf = new char[512];
                int len = User32.INSTANCE.GetWindowText(hwnd, buf, 512);
                if (len <= 0) return true;
                String title = new String(buf, 0, len);
                if (!title.contains(" - ") && !title.startsWith("Spotify")) return true;
                if (isSpotify(hwnd)) titles.add(title);
                return true;
            }, null);
        } catch (Throwable t) {
            return null;
        }
        for (String t : titles) if (t.contains(" - ")) return t;
        return titles.isEmpty() ? null : titles.get(0);
    }

    private static boolean isSpotify(WinDef.HWND hwnd) {
        IntByReference pid = new IntByReference();
        User32.INSTANCE.GetWindowThreadProcessId(hwnd, pid);
        WinNT.HANDLE h = Kernel32.INSTANCE.OpenProcess(0x1000, false, pid.getValue()); // QUERY_LIMITED_INFORMATION
        if (h == null) return false;
        try {
            char[] path = new char[1024];
            IntByReference size = new IntByReference(1024);
            if (!Kernel32.INSTANCE.QueryFullProcessImageName(h, 0, path, size)) return false;
            return new String(path, 0, size.getValue()).toLowerCase().endsWith("spotify.exe");
        } finally {
            Kernel32.INSTANCE.CloseHandle(h);
        }
    }
}
