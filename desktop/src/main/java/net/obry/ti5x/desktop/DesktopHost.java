/*
    ti5x desktop -- files, error reports and card bank files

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

import java.awt.Component;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import javax.swing.JOptionPane;

import net.obry.ti5x.engine.BankStore;
import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.Constants;
import net.obry.ti5x.engine.ErrorSink;
import net.obry.ti5x.engine.FileStore;
import net.obry.ti5x.engine.ProgramFiles;

final class DesktopHost implements FileStore, ErrorSink, BankStore {
  /* files are kept under the user data directory with the same layout as
     the app: Data/ for Op 96/97 data files, Banks/ for card bank files. */

  final File BaseDir;
  private Calculator Engine; /* set once the engine exists */
  private Component Parent; /* for the dialogs */

  DesktopHost() {
    this.BaseDir = DefaultDir();
  }

  private static File DefaultDir() {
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

  void SetEngine
     (
        Calculator Engine,
        Component Parent
     ) {
    this.Engine = Engine;
    this.Parent = Parent;
  }

  private File FileOf
     (
        String Dir,
        String FileName
     ) {
    /* a file chosen in a dialog (Export Data) has an absolute path */
    final File Chosen = new File(FileName);
    return Chosen.isAbsolute() ? Chosen : new File(new File(BaseDir, Dir), FileName);
  }

  private void ShowError
     (
        String Title,
        String Detail
     ) {
    JOptionPane.showMessageDialog(Parent, Detail, Title, JOptionPane.ERROR_MESSAGE);
  }

  /* FileStore */

  @Override
  public InputStream getInputStream(String Dir, String FileName) {
    return getInputStreamForPath(FileOf(Dir, FileName).getPath());
  }

  @Override
  public InputStream getInputStreamForPath(String Path) {
    try {
      final File F = new File(Path);
      return F.isFile() ? new FileInputStream(F) : null;
    } catch (IOException Failed) {
      return null;
    }
  }

  @Override
  public OutputStream getOutputStream(String Dir, String FileName, boolean Append) {
    final File F = FileOf(Dir, FileName);
    F.getParentFile().mkdirs();
    try {
      return new FileOutputStream(F, Append);
    } catch (IOException Failed) {
      return null;
    }
  }

  @Override
  public boolean deleteFile(String Dir, String FileName) {
    return FileOf(Dir, FileName).delete();
  }

  @Override
  public String GetAppDataExportFile(String FileName) {
    return FileOf(Constants.DataDir, FileName).getPath();
  }

  /* ErrorSink */

  @Override
  public void ImportError(String Detail) {
    ShowError("Import error", Detail);
  }

  @Override
  public void ExportError(String Detail) {
    ShowError("Export error", Detail);
  }

  /* BankStore */

  @Override
  public void LoadBankFile(int BankNr, int CardId, String FileName) {
    final InputStream In = getInputStream(Constants.BankDir, FileName);
    if (In == null) {
      Engine.Calc.SetErrorState(true);
      return;
    }
    try (InputStream Bank = In) {
      ProgramFiles.LoadBank(Engine.Calc, Bank, BankNr, CardId);
    } catch (IOException Failed) {
      ShowError("Bank file error", Failed.toString());
    }
  }

  @Override
  public void SaveBankFile(int BankNr, int CardId, String FileName) {
    final OutputStream Out = getOutputStream(Constants.BankDir, FileName, false);
    if (Out == null) {
      ShowError("Bank file error", "Cannot create " + FileOf(Constants.BankDir, FileName));
      return;
    }
    ProgramFiles.SaveBank(Engine.Calc, Out, BankNr, CardId);
  }
}
