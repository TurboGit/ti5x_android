/*
    ti5x calculator emulator -- built-in modules list test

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

package net.obry.ti5x.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.util.Arrays;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class BuiltinModulesTest {
  /* the list must match the sources util/make-resources builds from */

  private static final File Root = new File("..");

  private static TreeSet<String> Dirs
     (
        String Under,
        boolean CodeOnly /* modules/<code>-<name>: keep the code */
     ) {
    final TreeSet<String> Result = new TreeSet<>();
    for (File D : new File(Root, Under).listFiles(File::isDirectory)) {
      Result.add(CodeOnly ? D.getName().split("-")[0] : D.getName());
    }
    return Result;
  }

  private static TreeSet<String> FileNames
     (
        BuiltinModules.Entry[] Entries
     ) {
    final TreeSet<String> Result = new TreeSet<>();
    Arrays.stream(Entries).forEach(E -> Result.add(E.FileName));
    return Result;
  }

  @Test
  void LibrariesMatchModulesDir() {
    assertEquals(Dirs("modules", true), FileNames(BuiltinModules.Libraries));
    assertEquals("ml", BuiltinModules.Libraries[BuiltinModules.MasterLibraryIndex].FileName);
  }

  @Test
  void ProgramsMatchProgramsDir() {
    assertEquals(Dirs("programs", false), FileNames(BuiltinModules.Programs));
  }
}
