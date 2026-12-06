/*
 *  SWT009_13.java
 */

/*
 * Copyright (c) 2002, 2010 EclipseOS2 Team.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.events.PaintListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.internal.pm.OS;
import org.eclipse.swt.internal.pm.PSZ;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Sash;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 *  Validates the Sash widget backed by SWT's Presentation Manager window class.
 *
 *  The first part is automatic: any failed check throws an exception, so
 *  the testcase is reported as FAILED. The second part is interactive:
 *  drag both sashes and verify that the adjacent Text controls resize.
 *
 *  To close the window automatically (for unattended runs) pass the system
 *  property swt.test.autoclose=<milliseconds> to the JVM.
 */
public class SWT009_13 extends SWTTestCase {

	static {
		STEP = "013";
		TEST = "09";
		DESC = "Sash (Presentation Manager)";
	}

	Text left, right, bottom;
	Sash vsash, hsash;
	int checks;
	double ratio = 0.5;	/* left pane share of the client width */
	double ratioH = 0.5;	/* top-right pane share of the client height */

	Shell createTopShell(Display display) {
		return new Shell(display, SWT.SHELL_TRIM | SWT.NO_REDRAW_RESIZE);
	}

	void check(boolean ok, String what) {
		checks++;
		say((ok ? "  ok    " : "  FAIL  ") + what);
		if (!ok) throw new RuntimeException("Check failed: " + what);
	}

	String windowClassName(int hwnd) {
		PSZ buf = new PSZ(64);
		int len = OS.WinQueryClassName(hwnd, 64, buf);
		check(len > 0, "PM reports a window class");
		String name = String.valueOf(buf);
		int nul = name.indexOf('\0');
		return nul < 0 ? name : name.substring(0, nul);
	}

	void checkSash(Sash sash, int orientation, String name, String swtClass) {
		saySubObjective(name + " Sash");
		check(sash.handle != 0, "native window created (handle != 0)");
		check((sash.getStyle() & orientation) != 0, "style has the requested orientation");
		check(windowClassName(sash.handle).equals(swtClass),
				"Sash uses the same PM window class as Composite");

		Point size = sash.computeSize(SWT.DEFAULT, SWT.DEFAULT, false);
		check(size.x > 0 && size.y > 0, "computeSize is positive: " + size);
		if (orientation == SWT.HORIZONTAL)
			check(size.x > size.y, "horizontal sash is wider than tall");
		else
			check(size.y > size.x, "vertical sash is taller than wide");

		sash.setBounds(10, 20, 120, 40);
		Rectangle r = sash.getBounds();
		check(r.x == 10 && r.y == 20 && r.width == 120 && r.height == 40,
				"setBounds/getBounds round trip: " + r);
	}

	void checkSashes() {
		Shell probe = new Shell(display, SWT.SHELL_TRIM);
		probe.setSize(300, 200);
		try {
			Composite composite = new Composite(probe, SWT.NONE);
			String swtClass = windowClassName(composite.handle);
			checkSash(new Sash(probe, SWT.HORIZONTAL), SWT.HORIZONTAL, "Horizontal", swtClass);
			checkSash(new Sash(probe, SWT.VERTICAL), SWT.VERTICAL, "Vertical", swtClass);

			saySubObjective("Dispose");
			Sash s = new Sash(probe, SWT.VERTICAL);
			s.dispose();
			check(s.isDisposed(), "sash reports disposed");
		} finally {
			probe.dispose();
		}
	}

	void checkPaint() {
		saySubObjective("SWT.Paint after resizing");
		Shell probe = new Shell(display, SWT.SHELL_TRIM);
		probe.setSize(300, 200);
		try {
			final int[] paints = new int[1];
			Sash sash = new Sash(probe, SWT.VERTICAL);
			sash.setBounds(100, 10, 4, 100);
			sash.addPaintListener(new PaintListener() {
				public void paintControl(PaintEvent e) {
					if (e.width > 0 && e.height > 0) paints[0]++;
				}
			});
			probe.open();
			sash.update();
			int before = paints[0];
			sash.setSize(5, 80);
			sash.update();
			check(paints[0] > before, "resizing the bar sends SWT.Paint");
		} finally {
			probe.dispose();
		}
	}

	void initComponents() {
		sayObjective("Automatic checks");
		checkSashes();
		checkPaint();
		say("\n" + checks + " checks passed.\n");

		sayObjective("Interactive: drag both sashes, the neighbour texts must resize");
		shell.setLayout(null);
		left = new Text(shell, SWT.BORDER | SWT.MULTI);
		left.setText("left");
		right = new Text(shell, SWT.BORDER | SWT.MULTI);
		right.setText("top right");
		bottom = new Text(shell, SWT.BORDER | SWT.MULTI);
		bottom.setText("bottom right");
		vsash = new Sash(shell, SWT.VERTICAL);
		hsash = new Sash(shell, SWT.HORIZONTAL);
		vsash.addSelectionListener(new SelectionAdapter() {
			public void widgetSelected(SelectionEvent e) {
				say("Selection: x=" + e.x + " y=" + e.y
						+ " w=" + e.width + " h=" + e.height
						+ (e.detail == SWT.DRAG ? " (drag)" : ""));
				if (e.detail == SWT.DRAG) return;
				Rectangle area = shell.getClientArea();
				int x = Math.max(20, Math.min(e.x, area.width - 20));
				ratio = (double) x / area.width;
				layoutPanes();
			}
		});
		hsash.addSelectionListener(new SelectionAdapter() {
			public void widgetSelected(SelectionEvent e) {
				say("Selection (horizontal): x=" + e.x + " y=" + e.y
						+ " w=" + e.width + " h=" + e.height
						+ (e.detail == SWT.DRAG ? " (drag)" : ""));
				if (e.detail == SWT.DRAG) return;
				Rectangle area = shell.getClientArea();
				int y = Math.max(20, Math.min(e.y, area.height - 20));
				ratioH = (double) y / area.height;
				layoutPanes();
			}
		});
		shell.addListener(SWT.Resize, new org.eclipse.swt.widgets.Listener() {
			public void handleEvent(org.eclipse.swt.widgets.Event e) {
				layoutPanes();
			}
		});
		shell.setSize(450, 300);
		layoutPanes();
		setTitle(null);

		final String auto = System.getProperty("swt.test.autoclose");
		if (auto != null) {
			display.timerExec(Integer.parseInt(auto), new Runnable() {
				public void run() { shell.dispose(); }
			});
		}
	}

	void layoutPanes() {
		Rectangle area = shell.getClientArea();
		int x = (int) (area.width * ratio);
		vsash.setBounds(x, 0, 4, area.height);
		left.setBounds(0, 0, x, area.height);
		int x2 = x + 4, w = area.width - x2;
		int y = (int) (area.height * ratioH);
		hsash.setBounds(x2, y, w, 4);
		right.setBounds(x2, 0, w, y);
		bottom.setBounds(x2, y + 4, w, area.height - y - 4);
	}

	void setTitle(String title) {
		super.setTitle(title);
	}

	public static void main(String[] args) {
		go(new SWT009_13());
	}

}
