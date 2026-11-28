/*
 *  SWT039_01.java
 */

/*
 * Copyright (c) 2002, 2026 EclipseOS2 Team.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.pm.OS;
import org.eclipse.swt.internal.pm.SWP;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.ProgressBar;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;

/**
 *  Resize and Move events: one for each change of size or position, for every kind of
 *  control. PM sends WM_SIZE to some windows and not to others, and the SWT.Resize was
 *  sent from both WM_SIZE and WM_WINDOWPOSCHANGED: the controls that get both sent it twice.
 */
public class SWT039_01 extends SWTTestCase {

	static {
		STEP = "039";
		TEST = "01";
		DESC = "Resize and Move events";
	}

	static final String DIR = System.getProperty("user.dir") + "/tests/SWT/images/eclipse/";

	int checks, failures;

	Shell createTopShell(Display display) {
		return new Shell(display, SWT.SHELL_TRIM | SWT.NO_REDRAW_RESIZE);
	}

	void check(boolean ok, String what) {
		checks++;
		say((ok ? "  ok    " : "  FAIL  ") + what);
		if (!ok) failures++;
	}

	void pump(Control control) {
		OS.WinPostMsg(control.handle, OS.WM_NULL, 0, 0);
		for (int i = 0; i < 30; i++) while (display.readAndDispatch()) {}
		control.update();
		for (int i = 0; i < 30; i++) while (display.readAndDispatch()) {}
	}

	int pel(Control control, int x, int y) {
		Point p = control.toDisplay(new Point(x, y));
		int hps = OS.WinGetScreenPS(OS.HWND_DESKTOP);
		OS.GpiCreateLogColorTable(hps, 0, OS.LCOLF_RGB, 0, 0, null);
		int pel = OS.GpiQueryPel(hps, new int[] {p.x, OS.WinQuerySysValue(OS.HWND_DESKTOP, OS.SV_CYSCREEN) - 1 - p.y}) & 0xFFFFFF;
		OS.WinReleasePS(hps);
		return pel;
	}

	static int rgb(RGB c) {
		return (c.red << 16) | (c.green << 8) | c.blue;
	}

	/* The leftmost and rightmost x of the middle row of the bar that are of the given color */
	int resizes, moves;

	void listen(Control c) {
		c.addListener(SWT.Resize, new Listener() { public void handleEvent(Event e) { resizes++; } });
		c.addListener(SWT.Move, new Listener() { public void handleEvent(Event e) { moves++; } });
	}

	void settle() {
		for (int i = 0; i < 30; i++) while (display.readAndDispatch()) {}
	}

	void checkControl(Control c) {
		String name = c.getClass().getName();
		name = name.substring(name.lastIndexOf('.') + 1);
		listen(c);
		c.setBounds(10, 10, 100, 60);
		settle();
		resizes = moves = 0;
		c.setSize(120, 80);
		settle();
		check(resizes == 1, name + ": a change of size is one Resize (" + resizes + ")");
		check(moves == 0, name + ": and no Move (" + moves + ")");
		resizes = moves = 0;
		c.setLocation(30, 40);
		settle();
		check(moves == 1, name + ": a change of position is one Move (" + moves + ")");
		check(resizes == 0, name + ": and no Resize (" + resizes + ")");
		resizes = moves = 0;
		c.setBounds(50, 60, 140, 90);
		settle();
		check(resizes == 1 && moves == 1, name + ": both at once, one of each (Resize " + resizes + ", Move " + moves + ")");
		resizes = moves = 0;
		c.setSize(140, 90);
		settle();
		check(resizes == 0, name + ": the same size is no Resize (" + resizes + ")");
	}

	Composite createTabPage(TabFolder folder, String name, int height) {
		TabItem item = new TabItem(folder, SWT.NONE);
		item.setText(name);
		Composite page = new Composite(folder, SWT.NONE);
		page.setLayout(new GridLayout());
		Label contents = new Label(page, SWT.NONE);
		contents.setText(name);
		GridData data = new GridData();
		data.widthHint = 240;
		data.heightHint = height;
		contents.setLayoutData(data);
		item.setControl(page);
		return page;
	}

	boolean pageIsOnTop(Composite page) {
		Control contents = page.getChildren()[0];
		int[] point = {5, 5};
		OS.WinMapWindowPoints(contents.handle, OS.HWND_DESKTOP, point, 1);
		return OS.WinWindowFromPoint(OS.HWND_DESKTOP, point, true) == contents.handle;
	}

	void checkTabFolderSizing() {
		Shell dialog = new Shell(shell, SWT.DIALOG_TRIM);
		try {
			dialog.setLayout(new FillLayout());
			TabFolder tabs = new TabFolder(dialog, SWT.NONE);
			Composite first = createTabPage(tabs, "File Search", 75);
			dialog.pack();
			dialog.open();
			settle();
			Point preferred = first.computeSize(SWT.DEFAULT, SWT.DEFAULT);
			Rectangle pageArea = tabs.getClientArea();
			check(pageArea.width >= preferred.x && pageArea.height >= preferred.y,
				"Packing reserves the native tab trim and the full page: " + pageArea);
			check(first.getBounds().equals(pageArea), "The selected page fits the notebook client area");
			check(pageIsOnTop(first), "The initial page content is not covered by the native notebook");

			// Like Eclipse Search, use a layout that reports page size, and create a larger page on demand.
			tabs.setLayout(new Layout() {
				protected Point computeSize(Composite parent, int wHint, int hHint, boolean changed) {
					int width = 0, height = 0;
					Control[] pages = parent.getChildren();
					for (int i = 0; i < pages.length; i++) {
						Point size = pages[i].computeSize(SWT.DEFAULT, SWT.DEFAULT, changed);
						width = Math.max(width, size.x);
						height = Math.max(height, size.y);
					}
					return new Point(wHint == SWT.DEFAULT ? width : wHint, hHint == SWT.DEFAULT ? height : hHint);
				}
				protected void layout(Composite parent, boolean changed) {
					Control[] pages = parent.getChildren();
					Rectangle area = parent.getClientArea();
					for (int i = 0; i < pages.length; i++) pages[i].setBounds(area);
				}
			});
			int initialHeight = dialog.getSize().y;
			Composite second = createTabPage(tabs, "Java Search", 180);
			tabs.setSelection(1);
			dialog.setSize(dialog.computeSize(SWT.DEFAULT, SWT.DEFAULT, true));
			settle();
			preferred = second.computeSize(SWT.DEFAULT, SWT.DEFAULT);
			pageArea = tabs.getClientArea();
			check(dialog.getSize().y > initialHeight && pageArea.height >= preferred.y,
				"The dialog grows to fit a taller page created later: " + pageArea);
			check(second.getBounds().equals(pageArea), "The taller page uses the complete client area");
			check(pageIsOnTop(second), "The taller page content stays in front after growing the dialog");

			int firstPage = OS.WinSendMsg(tabs.handle, OS.BKM_QUERYPAGEID, 0,
				OS.MPFROM2SHORT((short) OS.BKA_FIRST, (short) OS.BKA_MAJOR));
			OS.WinSendMsg(tabs.handle, OS.BKM_TURNTOPAGE, firstPage, 0);
			settle();
			check(pageIsOnTop(first) && !second.getVisible(), "Native tab selection shows the first page again");
		} finally {
			dialog.dispose();
		}
	}

	void checkTabComboPainting() {
		Shell dialog = new Shell(shell, SWT.DIALOG_TRIM);
		try {
			dialog.setLayout(new FillLayout());
			TabFolder tabs = new TabFolder(dialog, SWT.NONE);
			TabItem tab = new TabItem(tabs, SWT.NONE);
			tab.setText("File Search");
			Composite page = new Composite(tabs, SWT.NONE);
			tab.setControl(page);
			Combo search = new Combo(page, SWT.DROP_DOWN);
			Combo patterns = new Combo(page, SWT.DROP_DOWN | SWT.READ_ONLY);
			for (int i = 0; i < 8; i++) {
				search.add("Search " + i);
				patterns.add("Pattern " + i);
			}
			search.setBounds(10, 10, 220, 24);
			patterns.setBounds(10, 40, 220, 24);
			Canvas scope = new Canvas(page, SWT.NONE);
			scope.setBounds(10, 75, 220, 30);
			Color red = display.getSystemColor(SWT.COLOR_RED);
			scope.setBackground(red);
			dialog.setBounds(60, 60, 320, 240);
			dialog.open();
			pump(dialog);
			int expected = rgb(red.getRGB());
			check(pel(scope, 10, 10) == expected, "Closed search combos leave the scope area painted");
			Combo[] combos = {search, patterns};
			for (int i = 0; i < combos.length; i++) {
				Combo combo = combos[i];
				OS.WinSendMsg(combo.handle, OS.CBM_SHOWLIST, 1, 0);
				pump(dialog);
				check(OS.WinSendMsg(combo.handle, OS.CBM_ISLISTSHOWING, 0, 0) != 0 &&
					pel(scope, 10, 10) != expected, "The dropdown still opens over the scope area (" + i + ")");
				OS.WinSendMsg(combo.handle, OS.CBM_SHOWLIST, 0, 0);
				pump(dialog);
				check(pel(scope, 10, 10) == expected, "Closing the dropdown reveals the scope area (" + i + ")");
			}
		} finally {
			dialog.dispose();
		}
	}

	void checkPreferencePageSizing() {
		Shell dialog = new Shell(shell, SWT.DIALOG_TRIM);
		try {
			dialog.setLayout(new FillLayout());
			Composite pages = new Composite(dialog, SWT.NONE);
			Composite first = new Composite(pages, SWT.NONE);
			pages.setLayout(new Layout() {
				protected Point computeSize(Composite parent, int wHint, int hHint, boolean changed) {
					return new Point(wHint == SWT.DEFAULT ? 240 : wHint, hHint == SWT.DEFAULT ? 140 : hHint);
				}
				protected void layout(Composite parent, boolean changed) {
					Rectangle area = parent.getClientArea();
					Control[] children = parent.getChildren();
					for (int i = 0; i < children.length; i++) children[i].setSize(area.width, area.height);
				}
			});
			dialog.setBounds(60, 60, 280, 200);
			dialog.open();
			pump(dialog);
			Composite second = new Composite(pages, SWT.NONE);
			Canvas field = new Canvas(second, SWT.NONE);
			field.setBounds(10, 10, 100, 25);
			Color red = display.getSystemColor(SWT.COLOR_RED);
			field.setBackground(red);
			Point size = dialog.getSize();
			dialog.setSize(size.x + 100, size.y);
			first.setVisible(false);
			pump(dialog);
			final Rectangle area = pages.getClientArea();
			check(first.getBounds().equals(area) && second.getBounds().equals(area),
				"Resizing preference pages with setSize retains their position at the top of the container");
			check(pel(field, 5, 5) == rgb(red.getRGB()), "The new preference page is painted inside the dialog");

			pages.setLayout(new Layout() {
				protected Point computeSize(Composite parent, int wHint, int hHint, boolean changed) {
					return new Point(240, 140);
				}
				protected void layout(Composite parent, boolean changed) {
					Control[] children = parent.getChildren();
					for (int i = 0; i < children.length; i++) {
						children[i].setSize(140, 80);
						children[i].setLocation(12, 18);
					}
					SWP pending = new SWP();
					OS.WinQueryWindowPos(children[0].handle, pending);
					check(pending.cx == area.width, "sizing a sibling leaves the earlier position queued");
				}
			});
			pages.layout();
			check(second.getBounds().equals(new Rectangle(12, 18, 140, 80)),
				"A deferred setLocation keeps the size queued for the same control");
		} finally {
			dialog.dispose();
		}
	}

	void initComponents() {
		sayObjective("Automatic checks");
		shell.setSize(400, 300);
		shell.open();
		settle();
		Control[] controls = {
			new Composite(shell, SWT.NONE),
			new Canvas(shell, SWT.NONE),
			new Button(shell, SWT.PUSH),
			new Label(shell, SWT.NONE),
			new Text(shell, SWT.BORDER),
			new Group(shell, SWT.NONE),
			new Combo(shell, SWT.DROP_DOWN),
			new List(shell, SWT.BORDER),
			new ProgressBar(shell, SWT.HORIZONTAL),
			new TabFolder(shell, SWT.NONE),
			new Tree(shell, SWT.BORDER),
			new Table(shell, SWT.BORDER),
		};
		for (int i = 0; i < controls.length; i++) checkControl(controls[i]);
		checkTabFolderSizing();
		checkTabComboPainting();
		checkPreferencePageSizing();
		/* The shell itself */
		listen(shell);
		settle();
		resizes = moves = 0;
		shell.setSize(420, 320);
		settle();
		check(resizes == 1, "Shell: a change of size is one Resize (" + resizes + ")");
		say("\n" + checks + " checks, " + failures + " failed.\n");
		if (failures > 0) throw new RuntimeException(failures + " checks failed");
		setTitle(null);
	}

	public static void main(String[] args) {
		go(new SWT039_01());
	}
}
