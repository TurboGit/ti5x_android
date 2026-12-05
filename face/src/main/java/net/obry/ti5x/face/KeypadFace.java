/*
    ti5x calculator face -- keypad drawing

    Copyright 2011-2014 Lawrence D'Oliveiro <ldo@geek-central.gen.nz>.
    Copyright 2015-2026 Pascal Obry <pascal@obry.net>.

    This program is free software: you can redistribute it and/or modify it under
    the terms of the GNU General Public License as published by the Free Software
    Foundation, either version 3 of the License, or (at your option) any later version.

    This program is distributed in the hope that it will be useful, but WITHOUT ANY
    WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
    A PARTICULAR PURPOSE. See the GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program. If not, see <http://www.gnu.org/licenses/>.
*/

package net.obry.ti5x.face;

import static net.obry.ti5x.face.Colors.AltButtonColor;
import static net.obry.ti5x.face.Colors.AltButtonDimColor;
import static net.obry.ti5x.face.Colors.ButtonBrown;
import static net.obry.ti5x.face.Colors.ButtonYellow;
import static net.obry.ti5x.face.Colors.Dark;
import static net.obry.ti5x.face.Colors.White;

public final class KeypadFace {
  /* the 9 x 5 keypad: button definitions, drawing and hit testing. The hosts
     handle the pointer events, the feedback and the engine calls. */

  private KeypadFace() {
  }

  public static final int NrButtonRows = 9;
  public static final int NrButtonCols = 5;

  /* relative bounds of button within grid cell: left, top, right, bottom */
  private static final float[] ButtonRelDisplayMargins = {0.175f, 0.5f, 0.175f, 0.05f};
  /* for the hosts laying out the keypad */
  public static final float ButtonSideMargin = ButtonRelDisplayMargins[0];
  public static final float ButtonBottomMargin = ButtonRelDisplayMargins[3];
  private static final float[] ButtonRelTouchMargins = {0.0f, 0.25f, 0.0f, 0.0f};

  private static final float CornerRoundness = 1.5f;

  public static final class ButtonDef {
    /* defines appearance of a button */
    public final int BaseCode;
    public final String Text, AltText, MergedText;
    public final int TextColor, ButtonColor, AltTextColor, OverlayColor, BGColor;

    ButtonDef
       (
          int BaseCode,
          String Text,
          String AltText,
          String MergedText, /* may be null */
          int TextColor,
          int ButtonColor,
          int AltTextColor
       ) {
      this.BaseCode = BaseCode;
      this.Text = Text;
      this.AltText = AltText;
      this.MergedText = MergedText;
      this.TextColor = TextColor;
      this.ButtonColor = ButtonColor;
      this.AltTextColor = AltTextColor;
      this.OverlayColor = Colors.OverlayBlue;
      this.BGColor = Dark;
    }
  }

  private static final Object[][] Defs =
     {
        /* Text, AltText, MergedText, TextColor, ButtonColor[, AltTextColor] */
        {
           new Object[] {"A", "A´", null, White, ButtonBrown},
           new Object[] {"B", "B´", null, White, ButtonBrown},
           new Object[] {"C", "C´", null, White, ButtonBrown},
           new Object[] {"D", "D´", null, White, ButtonBrown},
           new Object[] {"E", "E´", null, White, ButtonBrown},
        },
        {
           new Object[] {"2nd", "", null, Dark, ButtonYellow},
           new Object[] {"INV", "", null, White, ButtonBrown},
           new Object[] {"lnx", "log", null, White, ButtonBrown},
           new Object[] {"CE", "CP", null, White, ButtonBrown},
           new Object[] {"CLR", "%", null, Dark, ButtonYellow, AltButtonDimColor},
        },
        {
           new Object[] {"LRN", "Pgm", null, White, ButtonBrown},
           new Object[] {"x⇌t", "P→R", null, White, ButtonBrown},
           new Object[] {"x²", "sin", null, White, ButtonBrown},
           new Object[] {"√x", "cos", null, White, ButtonBrown},
           new Object[] {"1/x", "tan", null, White, ButtonBrown},
        },
        {
           new Object[] {"SST", "Ins", null, White, ButtonBrown},
           new Object[] {"STO", "CMs", null, White, ButtonBrown},
           new Object[] {"RCL", "Exc", null, White, ButtonBrown},
           new Object[] {"SUM", "Prd", null, White, ButtonBrown},
           new Object[] {"yˣ", "Ind", null, White, ButtonBrown},
        },
        {
           new Object[] {"BST", "Del", null, White, ButtonBrown},
           new Object[] {"EE", "Eng", null, White, ButtonBrown},
           new Object[] {"(", "Fix", null, White, ButtonBrown},
           new Object[] {")", "Int", null, White, ButtonBrown},
           new Object[] {"÷", "|x|", null, Dark, ButtonYellow},
        },
        {
           new Object[] {"GTO", "Pause", null, White, ButtonBrown},
           new Object[] {"7", "x=t", "Pg*", Dark, White},
           new Object[] {"8", "Nop", "Ex*", Dark, White},
           new Object[] {"9", "Op", "PD*", Dark, White},
           new Object[] {"×", "Deg", null, Dark, ButtonYellow},
        },
        {
           new Object[] {"SBR", "Lbl", null, White, ButtonBrown},
           new Object[] {"4", "x≥t", "ST*", Dark, White},
           new Object[] {"5", "∑+", "RC*", Dark, White},
           new Object[] {"6", "x̅", "SM*", Dark, White},
           new Object[] {"-", "Rad", null, Dark, ButtonYellow},
        },
        {
           new Object[] {"RST", "St flg", null, White, ButtonBrown},
           new Object[] {"1", "If flg", null, Dark, White},
           new Object[] {"2", "D.MS", "GT*", Dark, White},
           new Object[] {"3", "π", "Op*", Dark, White},
           new Object[] {"+", "Grad", null, Dark, ButtonYellow},
        },
        {
           new Object[] {"R/S", "Write", null, White, ButtonBrown},
           new Object[] {"0", "Dsz", "RTN", Dark, White},
           new Object[] {".", "Adv", null, Dark, White},
           new Object[] {"+/-", "Prt", null, Dark, White},
           new Object[] {"=", "List", null, Dark, ButtonYellow},
        },
     };

  public static final ButtonDef[][] ButtonDefs = MakeButtonDefs();

  private static ButtonDef[][] MakeButtonDefs() {
    final ButtonDef[][] Result = new ButtonDef[NrButtonRows][NrButtonCols];
    for (int Row = 0; Row < NrButtonRows; ++Row) {
      for (int Col = 0; Col < NrButtonCols; ++Col) {
        final Object[] D = (Object[]) Defs[Row][Col];
        Result[Row][Col] = new ButtonDef
           (
              (Row + 1) * 10 + Col + 1,
              (String) D[0],
              (String) D[1],
              (String) D[2],
              (Integer) D[3],
              (Integer) D[4],
              D.length > 5 ? (Integer) D[5] : AltButtonColor
           );
      }
    }
    return Result;
  }

  public static int HitTest
     (
        float X,
        float Y,
        float Width,
        float Height
     ) {
    /* returns the key code of the button at X, Y, -1 if none. The top quarter
       of a cell (where the 2nd function is printed) is not part of the button. */
    final float CellWidth = Width / NrButtonCols;
    final float CellHeight = Height / NrButtonRows;
    final int Col = Math.max(0, Math.min((int) Math.floor(X / CellWidth), NrButtonCols - 1));
    final int Row = Math.max(0, Math.min((int) Math.floor(Y / CellHeight), NrButtonRows - 1));
    final float CellLeft = CellWidth * Col;
    final float CellTop = CellHeight * Row;
    final float CellRight = CellWidth * (Col + 1);
    final float CellBottom = CellHeight * (Row + 1);
    final float Left = CellLeft + (CellRight - CellLeft) * ButtonRelTouchMargins[0];
    final float Top = CellTop + (CellBottom - CellTop) * ButtonRelTouchMargins[1];
    final float Right = CellRight + (CellLeft - CellRight) * ButtonRelTouchMargins[2];
    final float Bottom = CellBottom + (CellTop - CellBottom) * ButtonRelTouchMargins[3];
    /* same test as android.graphics.RectF.contains */
    if (Left < Right && Top < Bottom && X >= Left && X < Right && Y >= Top && Y < Bottom) {
      return ButtonDefs[Row][Col].BaseCode;
    }
    return -1;
  }

  private static void DrawCenteredText
     (
        Painter Draw,
        String TheText,
        float x,
        float y,
        Painter.FontKind Font,
        float Size,
        int Color,
        float[] TextBounds /* work area */
     ) {
    /* draws text centred horizontally on x and vertically around y. */
    Draw.TextBounds(TheText, Font, Size, TextBounds);
    Draw.DrawText
       (
          TheText,
          x,
          y - (TextBounds[3] + TextBounds[1]) / 2.0f,
          Font,
          Size,
          Color,
          Painter.Align.CENTER
       );
  }

  public static void Draw
     (
        Painter Draw,
        float Width,
        float Height,
        int SelectedButton, /* key code of the button being pressed, -1 if none */
        boolean OverlayVisible /* show the key codes */
     ) {
    final float CellWidth = Width / NrButtonCols;
    final float CellHeight = Height / NrButtonRows;
    final float[] TextBounds = new float[4];

    for (int Row = 0; Row < NrButtonRows; ++Row) {
      for (int Col = 0; Col < NrButtonCols; ++Col) {
        final ButtonDef ThisButton = ButtonDefs[Row][Col];
        final float CellLeft = CellWidth * Col;
        final float CellTop = CellHeight * Row;
        final float CellRight = CellWidth * (Col + 1);
        final float CellBottom = CellHeight * (Row + 1);
        float ButtonLeft = CellLeft + (CellRight - CellLeft) * ButtonRelDisplayMargins[0];
        float ButtonTop = CellTop + (CellBottom - CellTop) * ButtonRelDisplayMargins[1];
        float ButtonRight = CellRight + (CellLeft - CellRight) * ButtonRelDisplayMargins[2];
        float ButtonBottom = CellBottom + (CellTop - CellBottom) * ButtonRelDisplayMargins[3];

        if (ThisButton.BaseCode == SelectedButton) {
          ButtonLeft += 2.0f;
          ButtonTop += 2.0f;
          ButtonRight += 2.0f;
          ButtonBottom += 2.0f;
        }

        Draw.FillRect(CellLeft, CellTop, CellRight, CellBottom, ThisButton.BGColor);
        final float BaseTextSize = CellHeight * 0.33f;
        // alt text
        DrawCenteredText
           (
              Draw,
              ThisButton.AltText,
              (CellLeft + CellRight) / 2.0f,
              CellTop + (CellBottom - CellTop) * ButtonRelDisplayMargins[1] / 2.0f,
              Painter.FontKind.REGULAR,
              BaseTextSize * 0.75f,
              ThisButton.AltTextColor,
              TextBounds
           );
        {
          final Hsva ButtonColor = new Hsva(ThisButton.ButtonColor);
          /* lighter edge above left */
          Draw.FillRoundRect
             (
                ButtonLeft - 1.0f,
                ButtonTop - 1.0f,
                ButtonRight - 1.0f,
                ButtonBottom - 1.0f,
                CornerRoundness,
                new Hsva
                   (
                      ButtonColor.H,
                      ButtonColor.S,
                      1.0f - (1.0f - ButtonColor.V) * 0.75f, /* lighten */
                      ButtonColor.A
                   ).ToRGB()
             );

          if (ThisButton.BaseCode != SelectedButton) {
            /* shadow below right */
            final Hsva Darken = new Hsva(Dark);
            Draw.FillRoundRect
               (
                  ButtonLeft + 2.0f,
                  ButtonTop + 2.0f,
                  ButtonRight + 2.0f,
                  ButtonBottom + 2.0f,
                  CornerRoundness,
                  new Hsva
                     (
                        Darken.H,
                        Darken.S,
                        Darken.V / 2.0f, /* darken */
                        Darken.A
                     ).ToRGB()
               );
          }
          Draw.FillRoundRect
             (
                ButtonLeft,
                ButtonTop,
                ButtonRight,
                ButtonBottom,
                CornerRoundness,
                ButtonColor.ToRGB()
             );
        }

        if (OverlayVisible) {
          final boolean HasBaseOverlay =
             ThisButton.BaseCode != 21
                &&
                ThisButton.BaseCode != 31
                &&
                ThisButton.BaseCode != 41
                &&
                ThisButton.BaseCode != 51;
          final boolean HasAltOverlay =
             ThisButton.BaseCode != 21
                &&
                ThisButton.BaseCode != 41
                &&
                ThisButton.BaseCode != 51;
          final boolean HasMergedOverlay = ThisButton.MergedText != null;

          if (HasBaseOverlay || HasAltOverlay || HasMergedOverlay) {
            float offs = -0.1f;
            if (Col == 0) offs = 0.015f;
            final float Left = CellLeft + (CellRight - CellLeft) * offs;
            /* not quite authentic position, but what the hey */
            final float OverlaySize = BaseTextSize * 0.6f;

            if (HasBaseOverlay) {
              int BaseCode = ThisButton.BaseCode;
              switch (BaseCode) {
                case 62: /*digit 7*/
                case 63: /*digit 8*/
                case 64: /*digit 9*/
                  BaseCode -= 55;
                  break;
                case 72: /*digit 4*/
                case 73: /*digit 5*/
                case 74: /*digit 6*/
                  BaseCode -= 68;
                  break;
                case 82: /*digit 1*/
                case 83: /*digit 2*/
                case 84: /*digit 3*/
                  BaseCode -= 81;
                  break;
                case 92: /*digit 0*/
                  BaseCode = 0;
                  break;
              }
              Draw.DrawText
                 (
                    TwoDigits(BaseCode),
                    Left,
                    CellBottom + (ButtonTop - ButtonBottom) * 0.2f,
                    Painter.FontKind.REGULAR,
                    OverlaySize,
                    ThisButton.OverlayColor,
                    Painter.Align.LEFT
                 );
            }

            if (HasMergedOverlay) {
              Draw.DrawText
                 (
                    TwoDigits(ThisButton.BaseCode) + "  " + ThisButton.MergedText,
                    Left,
                    CellBottom + (ButtonTop - ButtonBottom) * 0.8f,
                    Painter.FontKind.REGULAR,
                    OverlaySize,
                    ThisButton.OverlayColor,
                    Painter.Align.LEFT
                 );
            }

            if (HasAltOverlay) {
              int oCode = ThisButton.BaseCode / 10 * 10
                 +
                 (ThisButton.BaseCode % 10 + 5) % 10;
              if (oCode == 20) { /* extension % is code 51 */
                oCode = 51;
              }
              Draw.DrawText
                 (
                    TwoDigits(oCode),
                    Left,
                    CellBottom + (ButtonTop - ButtonBottom) * 1.4f,
                    Painter.FontKind.REGULAR,
                    OverlaySize,
                    ThisButton.OverlayColor,
                    Painter.Align.LEFT
                 );
            }
          }
        }
        // label on buttons
        DrawCenteredText
           (
              Draw,
              ThisButton.Text,
              (ButtonLeft + ButtonRight) / 2.0f,
              (ButtonBottom + ButtonTop) / 2.0f,
              Painter.FontKind.BOLD,
              BaseTextSize * 0.9f,
              ThisButton.TextColor,
              TextBounds
           );
      }
    }
  }

  private static String TwoDigits
     (
        int Code
     ) {
    /* as String.format("%02d") without depending on the locale */
    return Code < 10 ? "0" + Code : Integer.toString(Code);
  }
}
