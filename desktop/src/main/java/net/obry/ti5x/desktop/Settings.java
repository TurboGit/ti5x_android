/*
    ti5x desktop -- the desktop settings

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

import java.awt.Dimension;
import java.io.File;
import java.util.prefs.Preferences;

final class Settings {
  /* the settings of the desktop GUI (File > Preferences), kept in the user
     preferences (~/.java on GNU/Linux, the registry on Windows) with the
     last directories and the printer window bounds. */

  static final int[] Scales = {100, 125, 150, 175, 200}; /* percent */
  static final String BrowserAuto = "auto";
  static final String BrowserDefault = "default";
  static final String BrowserFirefox = "firefox";

  private final Preferences Prefs;

  Settings
     (
        Preferences Prefs
     ) {
    this.Prefs = Prefs;
  }

  static Settings User() {
    return new Settings(Preferences.userNodeForPackage(Settings.class));
  }

  /* key click: off by default on the desktop */

  boolean ClickSound() {
    return Prefs.getBoolean("click.sound", false);
  }

  void SetClickSound(boolean On) {
    Prefs.putBoolean("click.sound", On);
  }

  /* help browser: auto, default, firefox or a browser command */

  String HelpBrowser() {
    return Prefs.get("help.browser", BrowserAuto);
  }

  void SetHelpBrowser(String Browser) {
    Prefs.put("help.browser", Browser == null || Browser.isBlank() ? BrowserAuto : Browser.trim());
  }

  String HelpBrowserChoice() {
    /* the choice given to HelpViewer: the ti5x.browser Java property wins,
       null for the automatic choice */
    final String Property = System.getProperty("ti5x.browser");
    if (Property != null && !Property.isEmpty())
      return Property;
    final String Browser = HelpBrowser();
    return Browser.equals(BrowserAuto) ? null : Browser;
  }

  /* calculator size, percent of the reference face */

  int FaceScale() {
    final int Scale = Prefs.getInt("face.scale", 100);
    return Scale >= 50 && Scale <= 400 ? Scale : 100;
  }

  void SetFaceScale(int Scale) {
    Prefs.putInt("face.scale", Scale);
  }

  Dimension FaceSize() {
    /* the window content size: the last one, else the scale */
    final int W = Prefs.getInt("window.width", 0), H = Prefs.getInt("window.height", 0);
    if (W > 0 && H > 0)
      return new Dimension(W, H);
    return ScaledSize(FaceScale());
  }

  static Dimension ScaledSize(int Scale) {
    return new Dimension(FacePanel.BaseWidth * Scale / 100, FacePanel.BaseHeight * Scale / 100);
  }

  void SetFaceSize(Dimension Size) {
    Prefs.putInt("window.width", Size.width);
    Prefs.putInt("window.height", Size.height);
  }

  /* data folder: empty for the default */

  String DataDir() {
    return Prefs.get("data.dir", "");
  }

  void SetDataDir(String Dir) {
    Prefs.put("data.dir", Dir == null ? "" : Dir.trim());
  }

  static File DefaultDataDir() {
    /* %APPDATA%\ti5x on Windows, $XDG_DATA_HOME/ti5x (~/.local/share/ti5x) elsewhere */
    final String AppData = System.getenv("APPDATA");
    if (AppData != null && System.getProperty("os.name", "").startsWith("Windows")) {
      return new File(AppData, "ti5x");
    }
    final String XdgData = System.getenv("XDG_DATA_HOME");
    if (XdgData != null && !XdgData.isEmpty()) {
      return new File(XdgData, "ti5x");
    }
    return new File(new File(new File(System.getProperty("user.home"), ".local"), "share"), "ti5x");
  }

  File DataDirFile() {
    final String Dir = DataDir();
    return Dir.isEmpty() ? DefaultDataDir() : new File(Dir);
  }
}
