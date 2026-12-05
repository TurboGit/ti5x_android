/*
    ti5x desktop -- last directories of the file dialogs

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

import java.io.File;
import java.util.prefs.Preferences;

import net.obry.ti5x.engine.Constants;

final class LastDirs {
  /* each kind of file dialog opens in the directory last used for that kind,
     also after a restart (kept in the user preferences: ~/.java on GNU/Linux,
     the registry on Windows). */

  enum Kind {
    PROGRAMS("dir.programs", Constants.ProgramsDir), /* load/save program, export text */
    MODULES("dir.modules", Constants.ProgramsDir), /* load module */
    DATA("dir.data", Constants.DataDir), /* import/export data */
    CARDS("dir.cards", DesktopState.CardDir); /* label card images */

    final String Key;
    final String DefaultDir; /* under the data directory */

    Kind(String Key, String DefaultDir) {
      this.Key = Key;
      this.DefaultDir = DefaultDir;
    }
  }

  private final Preferences Prefs;
  private final File BaseDir;

  LastDirs
     (
        Preferences Prefs, /* Preferences.userNodeForPackage(LastDirs.class) */
        File BaseDir /* the data directory */
     ) {
    this.Prefs = Prefs;
    this.BaseDir = BaseDir;
  }

  File Get
     (
        Kind K
     ) {
    /* the directory to open, the default one if the last one is gone */
    final String Last = Prefs.get(K.Key, null);
    if (Last != null && new File(Last).isDirectory()) {
      return new File(Last);
    }
    final File Default = new File(BaseDir, K.DefaultDir);
    Default.mkdirs();
    return Default;
  }

  void Set
     (
        Kind K,
        File Chosen /* a file or a directory */
     ) {
    final File Dir = Chosen.isDirectory() ? Chosen : Chosen.getParentFile();
    if (Dir != null) {
      Prefs.put(K.Key, Dir.getAbsolutePath());
    }
  }
}
