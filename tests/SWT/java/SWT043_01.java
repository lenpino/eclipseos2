/*
 * Copyright (c) 2026 EclipseOS2 Team.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution.
 */

import java.lang.reflect.Field;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.pm.OS;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Shell;

/** Checks coordinate mapping and provides a nested CCombo for the popup test. */
public class SWT043_01 extends SWTTestCase {
    static {
        STEP = "043";
        TEST = "01";
        DESC = "Coordinate mapping and nested CCombo";
    }

    void initComponents() {
        setTitle("Open the combo and select the second item");
        shell.setSize(400, 240);

        Composite outer = new Composite(shell, SWT.NONE);
        outer.setBounds(27, 35, 310, 150);
        final Composite inner = new Composite(outer, SWT.NONE);
        inner.setBounds(31, 22, 240, 95);
        final CCombo combo = new CCombo(inner, SWT.READ_ONLY);
        combo.setBounds(16, 13, 150, combo.computeSize(150, SWT.DEFAULT).y);
        combo.setItems(new String[] {"First item", "Second item",
            "Third item with a long label to check the width of the popup"});
        combo.select(0);

        display.asyncExec(new Runnable() {
            public void run() {
                checkMapping(inner, combo);
                say("Coordinate mapping checks passed.");
                if (System.getProperty("swt.test.autoclose") != null) {
                    display.timerExec(100, new Runnable() {
                        public void run() { checkPopup(combo); }
                    });
                }
            }
        });
    }

    void checkMapping(Composite parent, CCombo combo) {
        Point local = new Point(4, -2);
        // Inner is at (31, 22) inside outer, which is at (27, 35) inside the shell.
        Point parentInShell = new Point(27 + 31, 35 + 22);
        Point shellPoint = new Point(parentInShell.x + local.x, parentInShell.y + local.y);
        Point shellOrigin = shell.toDisplay(new Point(0, 0));
        Point screenPoint = new Point(shellOrigin.x + shellPoint.x, shellOrigin.y + shellPoint.y);
        check(display.map(parent, shell, local).equals(shellPoint), "Nested control to shell");
        check(display.map(shell, parent, shellPoint.x, shellPoint.y).equals(local), "Shell to nested control");
        check(display.map(parent, null, local).equals(screenPoint), "Control to display");
        check(display.map(null, parent, screenPoint).equals(local), "Display to control");
        check(parent.toDisplay(local.x, local.y).equals(screenPoint), "Integer toDisplay");
        check(parent.toControl(screenPoint.x, screenPoint.y).equals(local), "Integer toControl");

        Point identity = display.map(parent, parent, local);
        check(identity != local && identity.equals(local), "Same control returns a new point");
        Rectangle bounds = combo.getBounds();
        Rectangle mapped = display.map(parent, null, bounds);
        Rectangle expected = new Rectangle(shellOrigin.x + parentInShell.x + bounds.x,
            shellOrigin.y + parentInShell.y + bounds.y, bounds.width, bounds.height);
        check(mapped.equals(expected), "CCombo bounds on the display");
        check(display.map(null, parent, mapped.x, mapped.y, mapped.width, mapped.height).equals(bounds),
            "Rectangle round trip");
        Rectangle screenCopy = display.map(null, null, mapped);
        check(screenCopy != mapped && screenCopy.equals(mapped), "Same display returns a new rectangle");

        try {
            display.map(null, null, (Point) null);
            throw new IllegalStateException("Accepted a null point");
        } catch (IllegalArgumentException expectedError) {
            // Expected for null input.
        }
        try {
            display.map(null, null, (Rectangle) null);
            throw new IllegalStateException("Accepted a null rectangle");
        } catch (IllegalArgumentException expectedError) {
            // Expected for null input.
        }
        Composite disposed = new Composite(shell, SWT.NONE);
        disposed.dispose();
        try {
            display.map(disposed, disposed, local);
            throw new IllegalStateException("Accepted a disposed control");
        } catch (IllegalArgumentException expectedError) {
            // Validation must happen even for an identity mapping.
        }
    }

    void checkPopup(final CCombo combo) {
        // CCombo hides its internal controls from getChildren().
        final Shell popup = (Shell) comboField(combo, "popup");
        final List list = (List) comboField(combo, "list");
        Button arrow = (Button) comboField(combo, "arrow");
        check(!popup.getVisible(), "The combo popup frame starts hidden");
        arrow.notifyListeners(SWT.Selection, new Event());
        check(popup.getVisible() && popup.isVisible(), "The arrow opens the combo popup");
        check(list.getSize().x >= list.computeSize(SWT.DEFAULT, SWT.DEFAULT).x,
            "The popup fits the long label added after layout");

        Rectangle area = list.getClientArea();
        int rowHeight = list.getItemHeight();
        int y = list.getSize().y - 1 - area.y - (2 - list.getTopIndex()) * rowHeight - rowHeight / 2;
        int position = OS.MPFROM2SHORT((short) (area.x + 8), (short) y);
        OS.WinSendMsg(list.handle, OS.WM_BUTTON1DOWN, position, 0);
        OS.WinSendMsg(list.handle, OS.WM_BUTTON1UP, position, 0);
        display.timerExec(500, new Runnable() {
            public void run() {
                check(!popup.getVisible(), "Selecting a row closes the popup");
                check(combo.getSelectionIndex() == 2 && combo.getText().equals(combo.getItem(2)),
                    "Clicking the third row commits its selection and text");
                say("Popup width and selection checks passed.");
            }
        });
    }

    Object comboField(CCombo combo, String name) {
        try {
            Field field = CCombo.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(combo);
        } catch (Exception error) {
            throw new IllegalStateException("Cannot inspect CCombo." + name + ": " + error);
        }
    }

    void check(boolean result, String message) {
        if (!result) throw new IllegalStateException(message);
    }

    public static void main(String[] args) {
        go(new SWT043_01());
    }
}
