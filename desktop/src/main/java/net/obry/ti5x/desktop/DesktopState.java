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
import java.nio.charset.StandardCharsets;

import net.obry.ti5x.engine.BuiltinModules;
import net.obry.ti5x.engine.Calculator;
import net.obry.ti5x.engine.DataFormatException;
import net.obry.ti5x.engine.Disassembler;
import net.obry.ti5x.engine.ProgramFiles;
import net.obry.ti5x.engine.State;
import net.obry.ti5x.engine.UiState;

final class DesktopState {
  /* saves and restores the calculator state as the Android app does
     (Persistent.java): the loaded library module in module.ti5l, saved only
     when it changes, and the rest of the state in state.ti5s, saved when
     the window closes and on Nop. Both are in the State/ directory. Also
     loads and saves programs and modules for the menus. */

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

  private void AfterLoad() {
    /* as Persistent.Load.PostRun */
    final State Calc = Engine.Calc;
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
  }

  private void Load
     (
        InputStream From, /* closed on return */
        String Name, /* for the error messages */
        boolean Libs,
        boolean CalcState
     )
     throws DataFormatException {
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
    try {
      ProgramFiles.Load(Calc, Ui, From, Libs, CalcState);
    } catch (DataFormatException Failed) {
      throw new DataFormatException(Name + ": " + Failed.getMessage());
    } finally {
      try {
        From.close();
      } catch (IOException Ignored) {
      }
    }
    AfterLoad();
  }

  private boolean LoadFile
     (
        File From,
        boolean Libs,
        boolean CalcState
     ) {
    try {
      Load(new FileInputStream(From), From.getPath(), Libs, CalcState);
      return true;
    } catch (IOException | DataFormatException Failed) {
      System.err.println("ti5x-gui: cannot load " + From + ": " + Failed.getMessage());
      return false;
    }
  }

  static InputStream Builtin
     (
        BuiltinModules.Entry Entry,
        boolean IsLib
     ) {
    /* a built-in module or program from the jar, null if not built in */
    return DesktopState.class.getClassLoader().getResourceAsStream
       (
          "raw/" + Entry.FileName
             + (IsLib ? BuiltinModules.LibraryExt : BuiltinModules.ProgramExt)
       );
  }

  static boolean HasBuiltins() {
    /* false when the jar was built without the modules (no GhostScript) */
    final InputStream In =
       Builtin(BuiltinModules.Libraries[BuiltinModules.MasterLibraryIndex], true);
    if (In == null)
      return false;
    try {
      In.close();
    } catch (IOException Ignored) {
    }
    return true;
  }

  void Restore() {
    /* loads the saved library module, then the rest of the state. At first
       start (no saved module) the Master Library is loaded, as in the app. */
    final File Lib = new File(Dir, SavedLibName);
    final File St = new File(Dir, SavedStateName);
    if (Lib.isFile()) {
      LoadFile(Lib, true, false);
    } else {
      final BuiltinModules.Entry Master =
         BuiltinModules.Libraries[BuiltinModules.MasterLibraryIndex];
      final InputStream In = Builtin(Master, true);
      if (In != null) {
        try {
          Load(In, Master.Name, true, false);
          Save(true);
        } catch (DataFormatException Failed) {
          System.err.println("ti5x-gui: " + Failed.getMessage());
        }
      }
    }
    Loaded = !St.isFile() || LoadFile(St, false, true);
  }

  void LoadModule
     (
        InputStream From, /* closed on return */
        String Name
     )
     throws DataFormatException {
    /* loads a library module, selects its first program and keeps it for the
       next runs */
    Load(From, Name, true, false);
    Engine.Calc.SelectProgram(1, false);
    Save(true);
  }

  boolean LoadLibrary
     (
        File From
     ) {
    /* for --lib */
    try {
      LoadModule(new FileInputStream(From), From.getPath());
      return true;
    } catch (IOException | DataFormatException Failed) {
      System.err.println("ti5x-gui: cannot load " + From + ": " + Failed.getMessage());
      return false;
    }
  }

  void LoadProgram
     (
        InputStream From, /* closed on return */
        String Name
     )
     throws DataFormatException {
    /* loads a user program (bank 0) and selects it */
    Load(From, Name, false, false);
    Engine.Calc.SelectProgram(0, false);
    Save(false);
  }

  void SaveProgram
     (
        File To
     )
     throws IOException {
    /* saves the user program (.ti5p) */
    try (OutputStream Out = new FileOutputStream(To)) {
      ProgramFiles.Save(Engine.Calc, Ui, false, false, Out);
    }
  }

  void ExportProgramText
     (
        File To
     )
     throws IOException {
    /* saves the selected program as source text, as Persistent.ExportProgramText */
    final State Calc = Engine.Calc;
    final byte[] Program = Calc.Bank[Calc.CurBank].Program != null
       ? Calc.Bank[Calc.CurBank].Program
       : Calc.Program;
    try (OutputStream Out = new FileOutputStream(To)) {
      Out.write(Disassembler.disassemble(Program).getBytes(StandardCharsets.UTF_8));
    }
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
