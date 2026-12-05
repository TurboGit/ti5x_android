/*
    ti5x desktop -- help pages in a browser window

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

import java.awt.Desktop;
import java.awt.Rectangle;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

final class HelpViewer {
  /* shows the help pages (HTML with CSS and embedded images, made for the
     app's WebView) in a real browser, in a separate window beside the
     calculator when possible:
       1. a Chromium-family browser as an application window (--app), placed
          right of the calculator window;
       2. Firefox in a new window (placed by the window manager);
       3. the default browser (a tab).
     The ti5x.browser Java property forces the choice: "default", "firefox"
     (or any Firefox command) or a Chromium-family command. The pages are
     written to the Help/ directory of the data directory. */

  static final String HelpDir = "Help";
  static final int Width = 640; /* pixels, the help window beside the calculator */

  interface Launcher {
    /* starts the command, false if it could not be started */
    boolean Start(List<String> Command);

    /* opens the page in the default browser, false if not possible */
    boolean Browse(URI Page);
  }

  static final Launcher Native = new Launcher() {
    @Override
    public boolean Start(List<String> Command) {
      try {
        new ProcessBuilder(Command)
           .redirectOutput(ProcessBuilder.Redirect.DISCARD)
           .redirectError(ProcessBuilder.Redirect.DISCARD)
           .start();
        return true;
      } catch (IOException Failed) {
        return false;
      }
    }

    @Override
    public boolean Browse(URI Page) {
      try {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
          Desktop.getDesktop().browse(Page);
          return true;
        }
      } catch (IOException | RuntimeException Failed) {
        /* not possible */
      }
      return false;
    }
  };

  private static final List<String> ChromiumNames =
     Arrays.asList("chromium", "chromium-browser", "google-chrome", "google-chrome-stable",
        "microsoft-edge", "microsoft-edge-stable", "brave-browser");
  private static final List<String> WindowsEdge =
     Arrays.asList
        (
           "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
           "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe"
        );

  private final File BaseDir;
  private final Supplier<Rectangle> Beside; /* the calculator window bounds */
  private final Launcher Launch;
  private final Function<String, String> Find; /* a program on the PATH, null if none */
  private final Supplier<String> Forced; /* the browser choice, null for the automatic one */

  HelpViewer
     (
        File BaseDir,
        Supplier<Rectangle> Beside,
        Launcher Launch,
        Function<String, String> Find, /* null for the PATH search */
        Supplier<String> Forced
     ) {
    this.BaseDir = BaseDir;
    this.Beside = Beside;
    this.Launch = Launch;
    this.Find = Find != null ? Find : HelpViewer::OnPath;
    this.Forced = Forced;
  }

  HelpViewer
     (
        File BaseDir,
        Supplier<Rectangle> Beside
     ) {
    /* the choice of File > Preferences (or the ti5x.browser property), read
       each time so a change applies at once */
    this(BaseDir, Beside, Native, null, () -> Settings.User().HelpBrowserChoice());
  }

  static String OnPath
     (
        String Name
     ) {
    /* the full path of the program Name, or Name itself if it is a path to
       an executable; null if not found */
    final File Direct = new File(Name);
    if (Direct.isAbsolute())
      return Direct.canExecute() ? Direct.getPath() : null;
    final String Path = System.getenv("PATH");
    if (Path == null)
      return null;
    for (String Dir : Path.split(File.pathSeparator)) {
      for (String Ext : new String[] {"", ".exe"}) {
        final File F = new File(Dir, Name + Ext);
        if (F.isFile() && F.canExecute())
          return F.getPath();
      }
    }
    return null;
  }

  /* the pages */

  File Write
     (
        String Name, /* e.g. "module.html" */
        byte[] Html
     )
     throws IOException {
    final File Dir = new File(BaseDir, HelpDir);
    Dir.mkdirs();
    final File Page = new File(Dir, Name);
    Files.write(Page.toPath(), Html);
    return Page;
  }

  static byte[] GeneralHelp() throws IOException {
    /* the ti5x help of the app (assets/help/index.html), bundled as help/ */
    try (InputStream In = HelpViewer.class.getClassLoader().getResourceAsStream("help/index.html")) {
      if (In == null)
        throw new IOException("the help is not in this build");
      return In.readAllBytes();
    }
  }

  /* opening */

  List<List<String>> Commands
     (
        URI Page
     ) {
    /* the commands to try, in order (the default browser comes after) */
    final List<List<String>> Result = new ArrayList<>();
    final Rectangle Calc = Beside.get();
    final List<String> Chromium = new ArrayList<>();
    final List<String> Firefox = new ArrayList<>();
    final String Forced = this.Forced.get();
    if (Forced != null && !Forced.isEmpty()) {
      if (Forced.equals("default"))
        return Result;
      final String Program = Find.apply(Forced);
      if (Program != null) {
        (new File(Forced).getName().toLowerCase(java.util.Locale.US).contains("firefox") ? Firefox : Chromium)
           .add(Program);
      }
    } else {
      for (String Name : ChromiumNames) {
        final String Program = Find.apply(Name);
        if (Program != null)
          Chromium.add(Program);
      }
      for (String Program : WindowsEdge) {
        if (new File(Program).isFile())
          Chromium.add(Program);
      }
      final String Program = Find.apply("firefox");
      if (Program != null)
        Firefox.add(Program);
    }
    for (String Program : Chromium) {
      Result.add
         (
            Arrays.asList
               (
                  Program,
                  "--app=" + Page,
                  "--window-position=" + (Calc.x + Calc.width + 8) + "," + Calc.y,
                  "--window-size=" + Width + "," + Calc.height
               )
         );
    }
    for (String Program : Firefox) {
      Result.add(Arrays.asList(Program, "--new-window", Page.toString()));
    }
    return Result;
  }

  boolean Open
     (
        File Page
     ) {
    /* false if no browser could be started */
    final URI Uri = Page.toURI();
    for (List<String> Command : Commands(Uri)) {
      if (Launch.Start(Command))
        return true;
    }
    return Launch.Browse(Uri);
  }

  boolean Show
     (
        String Name,
        byte[] Html
     )
     throws IOException {
    return Open(Write(Name, Html));
  }
}
