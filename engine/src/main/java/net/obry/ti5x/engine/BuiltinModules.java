/*
    ti5x calculator emulator -- the built-in library modules and programs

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

public final class BuiltinModules {
  /* the library modules and programs made from modules/ and programs/ by
     util/make-resources, and shipped with the app (res/raw) and the desktop
     (raw/ in the jar). The file of an entry is FileName + its extension. */

  private BuiltinModules() {
  }

  public static final class Entry {
    public final String FileName; /* without extension, e.g. "ml" */
    public final String Name; /* shown to the user */

    Entry
       (
          String FileName,
          String Name
       ) {
      this.FileName = FileName;
      this.Name = Name;
    }
  }

  public static final String LibraryExt = ".ti5l";
  public static final String ProgramExt = ".ti5p";

  public static final int MasterLibraryIndex = 0; /* loaded at first start */

  public static final Entry[] Libraries =
     {
        new Entry("ml", "Master"),
        new Entry("st", "Applied Statistics"),
        new Entry("re", "Real Estate / Investment"),
        new Entry("sy", "Surveying"),
        new Entry("ng", "Marine Navigation"),
        new Entry("av", "Aviation"),
        new Entry("le", "Leisure"),
        new Entry("sa", "Securities Analysis"),
        new Entry("bd", "Business Decision"),
        new Entry("mu", "Math Utilities"),
        new Entry("ee", "Electrical Engineering"),
        new Entry("rp", "RPN Simulator"),
        new Entry("se", "Structural Engineering"),
        new Entry("fm", "Agriculture"),
        new Entry("ce", "Civil Engineering"),
        new Entry("ct", "Contribution Library"),
     };

  public static final Entry[] Programs =
     {
        new Entry("ee19_input_code", "EE-19 Input Code"),
        new Entry("ee19_construct_nam_code", "EE-19 Construct NAM Code"),
        new Entry("demo_card_store", "Demo Card Store"),
     };
}
