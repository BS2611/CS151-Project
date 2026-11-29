package cs151.view;

import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Gives the window its logo on Windows (task bar button, Alt+Tab, window switcher).
 *
 * <p>The window has no native title bar of its own, and for such a window JavaFX does not pass
 * {@code Stage.getIcons()} on to Windows, so the task bar showed a blank icon. This class sends the bundled
 * {@code app-icon.ico} to the native window with {@code WM_SETICON}, and gives the process its own application id so
 * the task bar shows the window icon instead of the icon of {@code java.exe}. On other systems it does nothing
 * (there {@code Stage.getIcons()} is enough).
 */
public final class WinIcon {

    private static final String ICON_RESOURCE = "/cs151/view/icons/app-icon.ico";

    private static final int WM_SETICON = 0x0080;
    private static final long ICON_SMALL = 0;
    private static final long ICON_BIG = 1;
    private static final int IMAGE_ICON = 1;
    private static final int LR_LOADFROMFILE = 0x0010;
    private static final int SM_CXICON = 11;
    private static final int SM_CXSMICON = 49;

    private WinIcon() {
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    /**
     * Gives the process an application id of its own. Call it before the first window is shown, so the task bar
     * groups and draws the window with its own icon.
     */
    public static void setAppId(String id) {
        if (!isWindows()) {
            return;
        }
        try {
            Arena arena = Arena.global();
            SymbolLookup shell32 = SymbolLookup.libraryLookup("shell32", arena);
            MethodHandle setId = Linker.nativeLinker().downcallHandle(
                    shell32.find("SetCurrentProcessExplicitAppUserModelID").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));
            MemorySegment text = arena.allocateFrom(id, StandardCharsets.UTF_16LE);
            int ignored = (int) setId.invoke(text.address());
        } catch (Throwable ignored) {
            // the icon is only cosmetic: without an id the task bar may group the window with Java
        }
    }

    /**
     * Sends the logo to the (already shown) window.
     *
     * @return true when Windows accepted the icon
     */
    public static boolean apply(Stage stage) {
        if (!isWindows() || stage == null || stage.getTitle() == null) {
            return false;
        }
        Path file = null;
        try {
            file = Files.createTempFile("my-goal-tracker-icon", ".ico");
            try (InputStream in = WinIcon.class.getResourceAsStream(ICON_RESOURCE)) {
                if (in == null) {
                    return false;
                }
                Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
            }

            Linker linker = Linker.nativeLinker();
            Arena arena = Arena.global();
            SymbolLookup user32 = SymbolLookup.libraryLookup("user32", arena);
            ValueLayout.OfLong j = ValueLayout.JAVA_LONG;
            ValueLayout.OfInt i = ValueLayout.JAVA_INT;

            MethodHandle findWindowEx = linker.downcallHandle(user32.find("FindWindowExW").orElseThrow(),
                    FunctionDescriptor.of(j, j, j, j, j));
            MethodHandle threadAndProcess = linker.downcallHandle(user32.find("GetWindowThreadProcessId").orElseThrow(),
                    FunctionDescriptor.of(i, j, j));
            MethodHandle loadImage = linker.downcallHandle(user32.find("LoadImageW").orElseThrow(),
                    FunctionDescriptor.of(j, j, j, i, i, i, i));
            MethodHandle sendMessage = linker.downcallHandle(user32.find("SendMessageW").orElseThrow(),
                    FunctionDescriptor.of(j, j, i, j, j));
            MethodHandle metrics = linker.downcallHandle(user32.find("GetSystemMetrics").orElseThrow(),
                    FunctionDescriptor.of(i, i));

            // the window of this process with the stage's title (several copies of the app may be open)
            MemorySegment title = arena.allocateFrom(stage.getTitle(), StandardCharsets.UTF_16LE);
            MemorySegment pid = arena.allocate(4, 4);
            long ownPid = ProcessHandle.current().pid();
            long hwnd = 0;
            long candidate = 0;
            while ((candidate = (long) findWindowEx.invoke(0L, candidate, 0L, title.address())) != 0) {
                int thread = (int) threadAndProcess.invoke(candidate, pid.address());
                if (pid.get(ValueLayout.JAVA_INT, 0) == ownPid) {
                    hwnd = candidate;
                    break;
                }
            }
            if (hwnd == 0) {
                return false;
            }

            MemorySegment path = arena.allocateFrom(file.toString(), StandardCharsets.UTF_16LE);
            int big = (int) metrics.invoke(SM_CXICON);
            int small = (int) metrics.invoke(SM_CXSMICON);
            long bigIcon = (long) loadImage.invoke(0L, path.address(), IMAGE_ICON, big, big, LR_LOADFROMFILE);
            long smallIcon = (long) loadImage.invoke(0L, path.address(), IMAGE_ICON, small, small, LR_LOADFROMFILE);
            if (bigIcon != 0) {
                long previous = (long) sendMessage.invoke(hwnd, WM_SETICON, ICON_BIG, bigIcon);
            }
            if (smallIcon != 0) {
                long previous = (long) sendMessage.invoke(hwnd, WM_SETICON, ICON_SMALL, smallIcon);
            }
            return bigIcon != 0 || smallIcon != 0;
        } catch (Throwable error) {
            return false;
        } finally {
            if (file != null) {
                file.toFile().deleteOnExit();
            }
        }
    }
}
