/*
    ti5x desktop -- dark window frame

    Copyright 2026 Pascal Obry <pascal@obry.net>.

    This program is free software: you can redistribute it and/or modify it under
    the terms of the GNU General Public License as published by the Free Software
    Foundation, either version 3 of the License, or (at your option) any later version.

    This program is distributed in the hope that it will be useful, but WITHOUT ANY
    WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
    A PARTICULAR PURPOSE. See the GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program. If not, see <http://www.gnu.org/licenses/>.
*/

package net.obry.ti5x.desktop;

import java.awt.Frame;
import java.awt.Window;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class DarkFrame {
  /* the window title bar is drawn by the system, not by Java. On GNU/Linux
     (X11, or XWayland under a Wayland desktop) the window manager of GNOME
     draws it dark when the window has the _GTK_THEME_VARIANT=dark property:
     set here with the xprop tool when it is installed. The window is found
     by the pid of this process and its title, so another ti5x is not
     touched. Nothing happens on other systems or when anything fails. */

  private DarkFrame() {
  }

  static void Apply
     (
        Window W
     ) {
    if (!System.getProperty("os.name", "").startsWith("Linux") || System.getenv("DISPLAY") == null)
      return;
    final String Xprop = HelpViewer.OnPath("xprop");
    if (Xprop == null || !(W instanceof Frame))
      return;
    final String Title = ((Frame) W).getTitle();
    final long Pid = ProcessHandle.current().pid();
    final Thread Worker = new Thread(() -> {
      /* the window is listed by the window manager a little after it is shown */
      for (int Try = 0; Try < 20; ++Try) {
        try {
          Thread.sleep(250);
          final String Id = FindWindow(Xprop, Pid, Title);
          if (Id != null) {
            Run(Xprop, "-id", Id, "-f", "_GTK_THEME_VARIANT", "8u", "-set", "_GTK_THEME_VARIANT", "dark");
            return;
          }
        } catch (InterruptedException Stop) {
          return;
        } catch (IOException Failed) {
          return; /* silent */
        }
      }
    }, "ti5x-dark-frame");
    Worker.setDaemon(true);
    Worker.start();
  }

  private static String FindWindow
     (
        String Xprop,
        long Pid,
        String Title
     )
     throws IOException, InterruptedException {
    for (String Id : ClientIds(Run(Xprop, "-root", "_NET_CLIENT_LIST"))) {
      final String Props = Run(Xprop, "-id", Id, "_NET_WM_PID", "WM_NAME");
      if (WindowPid(Props) == Pid && Title.equals(WindowName(Props)))
        return Id;
    }
    return null;
  }

  private static String Run
     (
        String... Command
     )
     throws IOException, InterruptedException {
    final Process P = new ProcessBuilder(Command).redirectErrorStream(true).start();
    final String Output;
    try (InputStream In = P.getInputStream()) {
      Output = new String(In.readAllBytes(), StandardCharsets.UTF_8);
    }
    if (!P.waitFor(5, TimeUnit.SECONDS)) {
      P.destroy();
    }
    return Output;
  }

  /* the xprop outputs, e.g.
       _NET_CLIENT_LIST(WINDOW): window id # 0x1a00003, 0x2200006
       _NET_WM_PID(CARDINAL) = 12345
       WM_NAME(STRING) = "ti5x" */

  static List<String> ClientIds
     (
        String Output
     ) {
    final List<String> Result = new ArrayList<>();
    final Matcher M = Pattern.compile("0x[0-9a-fA-F]+").matcher(Output.contains("#") ? Output.substring(Output.indexOf('#')) : "");
    while (M.find()) {
      Result.add(M.group());
    }
    return Result;
  }

  static long WindowPid
     (
        String Output
     ) {
    final Matcher M = Pattern.compile("_NET_WM_PID\\(CARDINAL\\) = (\\d+)").matcher(Output);
    return M.find() ? Long.parseLong(M.group(1)) : -1;
  }

  static String WindowName
     (
        String Output
     ) {
    final Matcher M = Pattern.compile("WM_NAME\\([A-Z_0-9]+\\) = \"(.*)\"").matcher(Output);
    return M.find() ? M.group(1) : null;
  }
}
