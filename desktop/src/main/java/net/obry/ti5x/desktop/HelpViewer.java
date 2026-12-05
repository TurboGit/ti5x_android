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
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

final class HelpViewer {
  /* shows the help pages (HTML with CSS and embedded images, made for the
     app's WebView) in a real browser, in a separate window beside the
     calculator when possible:
       1. a Chromium-family browser as an application window (--app), placed
          right of the calculator window, as wide and high as it (as the
          printer window); when the printer window is shown (it is right of
          the calculator), left of the calculator, or right of the printer
          if there is no room on the left;
       2. Firefox in a new window (placed by the window manager);
       3. the default browser (a tab).
     The ti5x.browser Java property forces the choice: "default", "firefox"
     (or any Firefox command) or a Chromium-family command. The pages are
     written to the Help/ directory of the data directory.

     Chromium and Firefox run with their own profile (Help/browser-*), so
     that the browser process lives as long as the help window: while it
     is open, the next help pages are shown in it. The window shows
     viewer.html, which shows the page named by current.js in a frame and
     reloads current.js twice a second; showing a page rewrites
     current.js. */

  static final String HelpDir = "Help";
  static final String ViewerPage = "viewer.html";
  static final String CurrentScript = "current.js";

  private static final String ViewerHtml =
       "<!DOCTYPE html>\n"
     + "<html><head><meta charset=\"utf-8\"><title>ti5x help</title>\n"
     + "<style>html, body { margin: 0; height: 100%; overflow: hidden }\n"
     + "iframe { border: 0; width: 100%; height: 100% }</style>\n"
     + "</head><body><iframe id=\"page\"></iframe>\n"
     + "<script>\n"
     + "/* shows the page of current.js, reloaded twice a second */\n"
     + "var Shown = -1;\n"
     + "function ti5xShow(Page, Serial) {\n"
     + "  if (Serial != Shown) {\n"
     + "    Shown = Serial;\n"
     + "    document.getElementById(\"page\").src = Page + \"?\" + Serial;\n"
     + "  }\n"
     + "}\n"
     + "function Poll() {\n"
     + "  var Script = document.createElement(\"script\");\n"
     + "  Script.src = \"" + "current.js" + "?\" + Date.now();\n"
     + "  Script.onload = Script.onerror = function () { Script.remove(); };\n"
     + "  document.head.appendChild(Script);\n"
     + "}\n"
     + "Poll();\n"
     + "setInterval(Poll, 500);\n"
     + "</script></body></html>\n";

  /* Firefox profile: no first-run or default browser pages */
  private static final String FirefoxPrefs =
       "user_pref(\"browser.aboutwelcome.enabled\", false);\n"
     + "user_pref(\"browser.shell.checkDefaultBrowser\", false);\n"
     + "user_pref(\"browser.startup.homepage_override.mstone\", \"ignore\");\n"
     + "user_pref(\"startup.homepage_welcome_url\", \"\");\n"
     + "user_pref(\"datareporting.policy.dataSubmissionEnabled\", false);\n"
     + "user_pref(\"toolkit.telemetry.reportingpolicy.firstRun\", false);\n";

  interface Launcher {
    /* starts the command: tells whether it still runs, null if it could not
       be started */
    BooleanSupplier Start(List<String> Command);

    /* opens the page in the default browser, false if not possible */
    boolean Browse(URI Page);
  }

  static final Launcher Native = new Launcher() {
    @Override
    public BooleanSupplier Start(List<String> Command) {
      try {
        return new ProcessBuilder(Command)
           .redirectOutput(ProcessBuilder.Redirect.DISCARD)
           .redirectError(ProcessBuilder.Redirect.DISCARD)
           .start()::isAlive;
      } catch (IOException Failed) {
        return null;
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
  private final Supplier<Rectangle> Printer; /* the printer window bounds, null if hidden */
  private final Launcher Launch;
  private final Function<String, String> Find; /* a program on the PATH, null if none */
  private final Supplier<String> Forced; /* the browser choice, null for the automatic one */
  private BooleanSupplier Viewer; /* the help window, null if none started */

  HelpViewer
     (
        File BaseDir,
        Supplier<Rectangle> Beside,
        Launcher Launch,
        Function<String, String> Find, /* null for the PATH search */
        Supplier<String> Forced
     ) {
    this(BaseDir, Beside, () -> null, Launch, Find, Forced);
  }

  HelpViewer
     (
        File BaseDir,
        Supplier<Rectangle> Beside,
        Supplier<Rectangle> Printer, /* null when the printer window is hidden */
        Launcher Launch,
        Function<String, String> Find, /* null for the PATH search */
        Supplier<String> Forced
     ) {
    this.BaseDir = BaseDir;
    this.Beside = Beside;
    this.Printer = Printer;
    this.Launch = Launch;
    this.Find = Find != null ? Find : HelpViewer::OnPath;
    this.Forced = Forced;
  }

  HelpViewer
     (
        File BaseDir,
        Supplier<Rectangle> Beside,
        Supplier<Rectangle> Printer /* null when the printer window is hidden */
     ) {
    /* the choice of File > Preferences (or the ti5x.browser property), read
       each time so a change applies at once */
    this(BaseDir, Beside, Printer, Native, null, () -> Settings.User().HelpBrowserChoice());
  }

  int Left() {
    /* x of the help window: right of the calculator, or when the printer
       window is there, left of the calculator, else right of the printer */
    final Rectangle Calc = Beside.get();
    final Rectangle Paper = Printer.get();
    if (Paper == null)
      return Calc.x + Calc.width + 8;
    if (Calc.x - Calc.width - 8 >= 0)
      return Calc.x - Calc.width - 8;
    return Paper.x + Paper.width + 8;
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
    final File Help = new File(BaseDir, HelpDir);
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
                  "--user-data-dir=" + new File(Help, "browser-chromium"),
                  "--no-first-run",
                  "--no-default-browser-check",
                  "--app=" + Page,
                  "--window-position=" + Left() + "," + Calc.y,
                  "--window-size=" + Calc.width + "," + Calc.height
               )
         );
    }
    for (String Program : Firefox) {
      Result.add
         (
            Arrays.asList
               (
                  Program, "--no-remote", "--profile", new File(Help, "browser-firefox").getPath(),
                  "--new-window", Page.toString()
               )
         );
    }
    return Result;
  }

  boolean Open
     (
        File Page
     ) {
    /* false if no browser could be started */
    final File Help = Page.getParentFile();
    try {
      /* the serial makes the viewer show the page again when it was
         rewritten with the same name */
      Files.write
         (
            new File(Help, CurrentScript).toPath(),
            String.format
               (
                  java.util.Locale.US, "ti5xShow(\"%s\", %d);\n",
                  Page.getName(), System.currentTimeMillis()
               ).getBytes(java.nio.charset.StandardCharsets.UTF_8)
         );
      if (Viewer != null && Viewer.getAsBoolean())
        return true; /* the help window is open: it shows the page */
      final File ViewerFile = new File(Help, ViewerPage);
      Files.write(ViewerFile.toPath(), ViewerHtml.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      final File FirefoxProfile = new File(Help, "browser-firefox");
      if (!new File(FirefoxProfile, "user.js").exists()) {
        FirefoxProfile.mkdirs();
        Files.write
           (
              new File(FirefoxProfile, "user.js").toPath(),
              FirefoxPrefs.getBytes(java.nio.charset.StandardCharsets.UTF_8)
           );
      }
      for (List<String> Command : Commands(ViewerFile.toURI())) {
        Viewer = Launch.Start(Command);
        if (Viewer != null)
          return true;
      }
    } catch (IOException Failed) {
      /* go on with the default browser */
    }
    Viewer = null;
    return Launch.Browse(Page.toURI());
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
