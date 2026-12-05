/*
    Saving/loading of programs, program libraries and calculator state

    Copyright 2015 Pascal Obry <pascal@obry.net>.

    This program is free software: you can redistribute it and/or modify it under
    the terms of the GNU General Public License as published by the Free Software
    Foundation, either version 3 of the License, or (at your option) any later version.

    This program is distributed in the hope that it will be useful, but WITHOUT ANY
    WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
    A PARTICULAR PURPOSE. See the GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program. If not, see <http://www.gnu.org/licenses/>.
*/

package net.obry.ti5x;

import net.obry.ti5x.engine.BuiltinModules;

public class BuiltinLibrary {
  /* a built-in module or program (see BuiltinModules), in res/raw */
  private final BuiltinModules.Entry Entry;

  BuiltinLibrary(BuiltinModules.Entry Entry) {
    this.Entry = Entry;
  }

  static BuiltinLibrary[] Of(BuiltinModules.Entry[] Entries) {
    final BuiltinLibrary[] Result = new BuiltinLibrary[Entries.length];
    for (int i = 0; i < Entries.length; ++i) {
      Result[i] = new BuiltinLibrary(Entries[i]);
    }
    return Result;
  }

  String getName(android.content.Context ctx) {
    return Entry.Name;
  }

  java.io.InputStream getInputStream(android.content.Context ctx) {
    final android.content.res.Resources Res = ctx.getResources();
    return Res.openRawResource(Res.getIdentifier(Entry.FileName, "raw", ctx.getPackageName()));
  }
}
