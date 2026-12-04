/*
    ti5x desktop -- saved calculator state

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
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DataFormatException;
import net.obry.ti5x.engine.ProgramFiles;
import net.obry.ti5x.engine.State;
import net.obry.ti5x.engine.UiState;

final class DesktopState {
  /* saves and restores the calculator state as the Android app does
     (Persistent.java): the loaded library module in module.ti5l, saved only
     when it changes, and the rest of the state in state.ti5s, saved when
     the window closes and on Nop. Both are in the State/ directory. */

  static final String StateDir = "State";
  static final String SavedStateName = "state.ti5s";
  static final String SavedLibName = "module.ti5l";

  private final Calculator Engine;
  private final UiState Ui;
  private final File Dir;
  private boolean Loaded = false; /* do not overwrite a state that failed to load */

  DesktopState
     (
        Calculator Engine,
        UiState Ui,
        File BaseDir
     ) {
    this.Engine = Engine;
    this.Ui = Ui;
    this.Dir = new File(BaseDir, StateDir);
  }

  private boolean Load
     (
        File From,
        boolean Libs,
        boolean CalcState
     ) {
    /* as Persistent.Load */
    final State Calc = Engine.Calc;
    if (CalcState) {
      Engine.Keys.Reset();
      Calc.Reset(Libs);
    } else if (Libs) {
      Calc.ResetLibs();
    } else {
      Calc.ResetLabels();
    }
    try (InputStream In = new FileInputStream(From)) {
      ProgramFiles.Load(Calc, Ui, In, Libs, CalcState);
    } catch (IOException | DataFormatException Failed) {
      System.err.println("ti5x-gui: cannot load " + From + ": " + Failed.getMessage());
      return false;
    }
    if (Calc.Bank[Calc.CurBank] == null)
      Calc.CurBank = 1;
    Calc.SelectProgram(Calc.CurBank, false);
    if (Calc.CurState == State.ResultState) {
      Calc.SetX(Calc.X, false);
    }
    if (State.inError) {
      Calc.SetX(Calc.X, false);
      Calc.SetErrorState(false);
    }
    Calc.SetProgMode(Calc.ProgMode);
    return true;
  }

  void Restore() {
    /* loads the saved library module, then the rest of the state */
    final File Lib = new File(Dir, SavedLibName);
    final File St = new File(Dir, SavedStateName);
    if (Lib.isFile()) {
      Load(Lib, true, false);
    }
    Loaded = !St.isFile() || Load(St, false, true);
  }

  boolean LoadLibrary
     (
        File From
     ) {
    /* loads a library module and keeps it for the next runs */
    if (!Load(From, true, false))
      return false;
    Save(true);
    return true;
  }

  void Save
     (
        boolean SaveLib /* true to save loaded library, false to save rest of state */
     ) {
    if (!SaveLib && !Loaded)
      return;
    Dir.mkdirs();
    final File To = new File(Dir, SaveLib ? SavedLibName : SavedStateName);
    final File Temp = new File(Dir, To.getName() + ".tmp");
    try (OutputStream Out = new FileOutputStream(Temp)) {
      ProgramFiles.Save(Engine.Calc, Ui, SaveLib, !SaveLib, Out);
    } catch (IOException Failed) {
      System.err.println("ti5x-gui: cannot save " + To + ": " + Failed.getMessage());
      return;
    }
    /* replace the previous state only once the new one is complete */
    if (!Temp.renameTo(To)) {
      To.delete();
      if (!Temp.renameTo(To)) {
        System.err.println("ti5x-gui: cannot save " + To);
      }
    }
  }
}
