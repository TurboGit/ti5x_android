/*
    ti5x calculator emulator -- label card markup (util/rendercard items)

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CardMarkup {
  /* The special items of util/rendercard in a label of a user card, written
     as in its XML: symbols as empty tags (<sqrt/>, <alpha/>), formats around
     text (<sub>2</sub>, <bar>x</bar>, <button>SBR</button>) and drawn items
     (<ArrowR/>, <noverr/>). The card editors keep a label as this markup,
     the renderer draws its runs, and CardDef saves it as is in the card
     source, so util/rendercard reads the same card. */

  private CardMarkup() {
  }

  /* the symbols, drawn with their Unicode character (the Symbol font
     characters of util/rendercard) */
  public static final Map<String, String> Symbols;

  static {
    final Map<String, String> S = new LinkedHashMap<>();
    S.put("alpha", "α");
    S.put("beta", "β");
    S.put("gamma", "γ");
    S.put("epsilon", "ε");
    S.put("zeta", "ζ");
    S.put("eta", "η");
    S.put("theta", "θ");
    S.put("iota", "ι");
    S.put("kappa", "κ");
    S.put("lambda", "λ");
    S.put("mu", "μ");
    S.put("nu", "ν");
    S.put("xi", "ξ");
    S.put("khi", "ξ"); /* as in util/rendercard */
    S.put("omicron", "ο");
    S.put("pi", "π");
    S.put("rho", "ρ");
    S.put("sigma", "σ");
    S.put("tau", "τ");
    S.put("phi", "φ");
    S.put("chi", "χ");
    S.put("psi", "ψ");
    S.put("omega", "ω");
    S.put("Gamma", "Γ");
    S.put("Delta", "Δ");
    S.put("Zeta", "Ζ");
    S.put("Pi", "Π");
    S.put("Sigma", "Σ");
    S.put("Tau", "Τ");
    S.put("Phi", "Φ");
    S.put("Omega", "Ω");
    S.put("sqrt", "√");
    S.put("integral", "∫");
    S.put("mul", "×");
    S.put("div", "÷");
    S.put("angle", "∠");
    S.put("infinity", "∞");
    S.put("uarrow", "↑");
    S.put("darrow", "↓");
    S.put("empty", "∅");
    S.put("intersect", "∩");
    S.put("and", "&");
    Symbols = Collections.unmodifiableMap(S);
  }

  /* the formats around text: subscript, superscript, superscript before the
     next character, overbar (lower case, upper case), button box */
  public static final List<String> Formats =
     Collections.unmodifiableList(java.util.Arrays.asList("sub", "sup", "supb", "bar", "Bar", "button"));

  /* the items drawn with lines */
  public static final List<String> Drawn =
     Collections.unmodifiableList(java.util.Arrays.asList("ArrowR", "ArrowL", "ArrowLR", "ArrowD", "noverr"));

  public static boolean IsEmptyTag
     (
        String Name
     ) {
    return Symbols.containsKey(Name) || Drawn.contains(Name);
  }

  public static boolean IsKnown
     (
        String Name
     ) {
    return IsEmptyTag(Name) || Formats.contains(Name);
  }

  public static final class Run {
    public enum Kind {TEXT, SYMBOL, FORMAT, DRAWN}

    public final Kind Type;
    public final String Tag; /* the tag name, null for text */
    public final String Text; /* the text, the symbol character, or the formatted text */

    Run
       (
          Kind Type,
          String Tag,
          String Text
       ) {
      this.Type = Type;
      this.Tag = Tag;
      this.Text = Text;
    }

    @Override
    public boolean equals(Object O) {
      if (!(O instanceof Run))
        return false;
      final Run R = (Run) O;
      return Type == R.Type && java.util.Objects.equals(Tag, R.Tag) && Text.equals(R.Text);
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hash(Type, Tag, Text);
    }

    @Override
    public String toString() {
      return Type + (Tag != null ? "<" + Tag + ">" : "") + "\"" + Text + "\"";
    }
  }

  private static void AddText
     (
        List<Run> Runs,
        StringBuilder Text
     ) {
    if (Text.length() > 0) {
      Runs.add(new Run(Run.Kind.TEXT, null, Text.toString()));
      Text.setLength(0);
    }
  }

  public static List<Run> Parse
     (
        String Label
     ) {
    /* the runs of a label. Lenient: anything that is not a known tag stays
       text, so "a<b" is the text "a<b" */
    final List<Run> Runs = new ArrayList<>();
    final StringBuilder Text = new StringBuilder();
    int i = 0;
    while (i < Label.length()) {
      final char c = Label.charAt(i);
      if (c == '<') {
        final int End = Label.indexOf('>', i);
        if (End > i) {
          final String Inside = Label.substring(i + 1, End);
          if (Inside.endsWith("/") && IsEmptyTag(Inside.substring(0, Inside.length() - 1).trim())) {
            final String Name = Inside.substring(0, Inside.length() - 1).trim();
            AddText(Runs, Text);
            Runs.add
               (
                  Symbols.containsKey(Name)
                     ? new Run(Run.Kind.SYMBOL, Name, Symbols.get(Name))
                     : new Run(Run.Kind.DRAWN, Name, "")
               );
            i = End + 1;
            continue;
          }
          if (Formats.contains(Inside)) {
            final String Close = "</" + Inside + ">";
            final int CloseAt = Label.indexOf(Close, End + 1);
            if (CloseAt >= 0) {
              AddText(Runs, Text);
              Runs.add(new Run(Run.Kind.FORMAT, Inside, Label.substring(End + 1, CloseAt)));
              i = CloseAt + Close.length();
              continue;
            }
          }
        }
      }
      Text.append(c);
      ++i;
    }
    AddText(Runs, Text);
    return Runs;
  }

  private static String Escape
     (
        String Text
     ) {
    return Text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  public static String ToXml
     (
        String Label
     ) {
    /* the label content in the card source: text escaped, tags kept */
    final StringBuilder Out = new StringBuilder();
    for (Run R : Parse(Label)) {
      switch (R.Type) {
        case TEXT:
          Out.append(Escape(R.Text));
          break;
        case SYMBOL:
        case DRAWN:
          Out.append('<').append(R.Tag).append("/>");
          break;
        case FORMAT:
          /* symbols inside a format are kept as tags */
          Out.append('<').append(R.Tag).append('>').append(ToXml(R.Text))
             .append("</").append(R.Tag).append('>');
          break;
      }
    }
    return Out.toString();
  }

  public static String Plain
     (
        String Label
     ) {
    /* the label as plain text: symbols as their character, formats as their
       text, drawn arrows as arrow characters */
    final StringBuilder Out = new StringBuilder();
    for (Run R : Parse(Label)) {
      if (R.Type == Run.Kind.DRAWN) {
        Out.append(PaletteLabel(R.Tag));
      } else if (R.Type == Run.Kind.FORMAT) {
        Out.append(Plain(R.Text)); /* a symbol inside a format */
      } else {
        Out.append(R.Text);
      }
    }
    return Out.toString();
  }

  /* the Insert palette of the card editors */

  public static final class Item {
    public final String Label; /* shown on the palette button */
    public final String Tag; /* the tag name */
    public final boolean Wraps; /* a format around the selected text */

    Item
       (
          String Label,
          String Tag,
          boolean Wraps
       ) {
      this.Label = Label;
      this.Tag = Tag;
      this.Wraps = Wraps;
    }

    public String Markup
       (
          String Selected /* the selected text, "" if none */
       ) {
      return Wraps ? "<" + Tag + ">" + Selected + "</" + Tag + ">" : "<" + Tag + "/>";
    }

    public int CaretOffset
       (
          String Selected
       ) {
      /* where the caret goes in the inserted markup: inside an empty format,
         else after it */
      return Wraps && Selected.isEmpty() ? Tag.length() + 2 : Markup(Selected).length();
    }
  }

  static String PaletteLabel
     (
        String Tag
     ) {
    switch (Tag) {
      case "sub":
        return "x₂";
      case "sup":
        return "x²";
      case "supb":
        return "²x";
      case "bar":
        return "x̄";
      case "Bar":
        return "X̄";
      case "button":
        return "[x]";
      case "ArrowR":
        return "→";
      case "ArrowL":
        return "←";
      case "ArrowLR":
        return "⇄";
      case "ArrowD":
        return "⇕";
      case "noverr":
        return "ⁿᵣ";
      default:
        return Symbols.containsKey(Tag) ? Symbols.get(Tag) : Tag;
    }
  }

  public static final List<Item> Palette;

  static {
    final List<Item> P = new ArrayList<>();
    for (String F : Formats) {
      P.add(new Item(PaletteLabel(F), F, true));
    }
    for (String D : Drawn) {
      P.add(new Item(PaletteLabel(D), D, false));
    }
    for (String S : Symbols.keySet()) {
      if (!S.equals("khi")) { /* the same character as xi */
        P.add(new Item(Symbols.get(S), S, false));
      }
    }
    Palette = Collections.unmodifiableList(P);
  }
}
