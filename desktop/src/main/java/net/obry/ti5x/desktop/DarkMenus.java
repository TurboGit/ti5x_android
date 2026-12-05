/*
    ti5x desktop -- dark menus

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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.plaf.basic.BasicCheckBoxMenuItemUI;
import javax.swing.plaf.basic.BasicMenuBarUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicMenuUI;
import javax.swing.plaf.basic.BasicPopupMenuSeparatorUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;

import net.obry.ti5x.face.Colors;

final class DarkMenus {
  /* the menus with the colours of the app's menus: the menu bar as its
     action bar (the calculator background), the drop-down menus as its
     overflow menu (#2c2c2c, white labels, grey when disabled). The system
     look (GTK) ignores the colours of the menus, so they get the basic Swing
     look, with their own check and arrow icons (the GTK icons only paint
     with the GTK look). The dialogs keep the system look. */

  private DarkMenus() {
  }

  static final Color Bar = new Color(Colors.Dark); /* as the app action bar (#121212) */
  static final Color Back = new Color(0x2c2c2c); /* the app overflow menu */
  static final Color Selected = new Color(0x404040);
  static final Color Text = Color.WHITE;
  static final Color Disabled = new Color(0x949494);
  static final Color Line = new Color(0x4a4a4a);

  private static final class Check implements Icon {
    /* the check mark of a check box item */
    public void paintIcon(Component C, Graphics G, int X, int Y) {
      if (!((AbstractButton) C).isSelected())
        return;
      final Graphics2D G2 = (Graphics2D) G.create();
      G2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      G2.setColor(C.isEnabled() ? Text : Disabled);
      G2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      final Path2D.Float P = new Path2D.Float();
      P.moveTo(X + 2, Y + 7);
      P.lineTo(X + 5, Y + 10);
      P.lineTo(X + 11, Y + 3);
      G2.draw(P);
      G2.dispose();
    }

    public int getIconWidth() {
      return 14;
    }

    public int getIconHeight() {
      return 14;
    }
  }

  private static final class Arrow implements Icon {
    /* the arrow of a submenu */
    public void paintIcon(Component C, Graphics G, int X, int Y) {
      final Graphics2D G2 = (Graphics2D) G.create();
      G2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      G2.setColor(C.isEnabled() ? Text : Disabled);
      final Path2D.Float P = new Path2D.Float();
      P.moveTo(X + 3, Y + 2);
      P.lineTo(X + 8, Y + 6);
      P.lineTo(X + 3, Y + 10);
      P.closePath();
      G2.fill(P);
      G2.dispose();
    }

    public int getIconWidth() {
      return 10;
    }

    public int getIconHeight() {
      return 12;
    }
  }

  private static final class CheckUI extends BasicCheckBoxMenuItemUI {
    @Override
    protected void installDefaults() {
      super.installDefaults();
      selectionBackground = Selected;
      selectionForeground = Text;
      disabledForeground = Disabled;
      acceleratorForeground = Disabled;
      acceleratorSelectionForeground = Text;
      checkIcon = new Check();
      arrowIcon = null;
    }
  }

  private static final class SubmenuUI extends BasicMenuUI {
    private final boolean TopLevel;

    SubmenuUI(boolean TopLevel) {
      this.TopLevel = TopLevel;
    }

    @Override
    protected void installDefaults() {
      super.installDefaults();
      /* an open menu title joins its drop-down menu */
      selectionBackground = TopLevel ? Back : Selected;
      selectionForeground = Text;
      disabledForeground = Disabled;
      checkIcon = null;
      arrowIcon = TopLevel ? null : new Arrow();
    }
  }

  private static void Item
     (
        JMenuItem It
     ) {
    if (It instanceof JMenu) {
      Menu((JMenu) It, false);
      return;
    }
    if (It instanceof JCheckBoxMenuItem) {
      It.setUI(new CheckUI());
    } else {
      It.setUI(new BasicMenuItemUI() {
        @Override
        protected void installDefaults() {
          super.installDefaults();
          selectionBackground = Selected;
          selectionForeground = Text;
          disabledForeground = Disabled;
          acceleratorForeground = Disabled;
          acceleratorSelectionForeground = Text;
          checkIcon = null;
          arrowIcon = null;
        }
      });
    }
    It.setBackground(Back);
    It.setForeground(Text);
    It.setOpaque(true);
    It.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 10));
  }

  static void Popup
     (
        JPopupMenu P
     ) {
    /* a drop-down or right-click menu and its items */
    P.setUI(new BasicPopupMenuUI());
    P.setBackground(Back);
    P.setBorder(BorderFactory.createLineBorder(Line));
    for (Component C : P.getComponents()) {
      if (C instanceof JMenuItem) {
        Item((JMenuItem) C);
      } else if (C instanceof JPopupMenu.Separator) {
        final JPopupMenu.Separator S = (JPopupMenu.Separator) C;
        S.setUI(new BasicPopupMenuSeparatorUI());
        S.setForeground(Line);
        S.setBackground(Back);
      }
    }
  }

  private static void Menu
     (
        JMenu M,
        boolean TopLevel
     ) {
    M.setUI(new SubmenuUI(TopLevel));
    M.setBackground(TopLevel ? Bar : Back);
    M.setForeground(Text);
    M.setOpaque(true);
    M.setBorder(TopLevel
       ? BorderFactory.createEmptyBorder(3, 8, 3, 8)
       : BorderFactory.createEmptyBorder(4, 6, 4, 6));
    Popup(M.getPopupMenu());
  }

  static void MenuBar
     (
        JMenuBar B,
        JComponent Status /* the status at the right, null if none */
     ) {
    B.setUI(new BasicMenuBarUI());
    B.setBackground(Bar);
    B.setOpaque(true);
    B.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
    for (int i = 0; i < B.getMenuCount(); ++i) {
      if (B.getMenu(i) != null) {
        Menu(B.getMenu(i), true);
      }
    }
    if (Status != null) {
      Status.setForeground(Text);
    }
  }
}
