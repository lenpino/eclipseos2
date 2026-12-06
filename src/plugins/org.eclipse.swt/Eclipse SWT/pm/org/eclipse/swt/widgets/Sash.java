package org.eclipse.swt.widgets;

/*
 * OS/2 version.
 * Copyright (c) 2002, 2011 EclipseOS2 Team.
 */

/*
 * Copyright (c) 2000, 2002 IBM Corp.  All rights reserved.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */
 
import org.eclipse.swt.internal.pm.*;
import org.eclipse.swt.*;
import org.eclipse.swt.graphics.*;
import org.eclipse.swt.events.*;

/**
 * Instances of the receiver represent a selectable user interface object
 * that allows the user to drag the sash within the parent control.
 * <dl>
 * <dt><b>Styles:</b></dt>
 * <dd>HORIZONTAL, VERTICAL</dd>
 * <dt><b>Events:</b></dt>
 * <dd>Selection</dd>
 * </dl>
 * <p>
 * Note: Only one of the styles HORIZONTAL and VERTICAL may be specified.
 * </p><p>
 * IMPORTANT: This class is intended to be subclassed <em>only</em>
 * within the SWT implementation.
 * </p>
 */
public class Sash extends Control {
	boolean dragging;
	int startX, startY, lastX, lastY;

/**
 * Constructs a new instance of this class given its parent
 * and a style value describing its behavior and appearance.
 * <p>
 * The style value is either one of the style constants defined in
 * class <code>SWT</code> which is applicable to instances of this
 * class, or must be built by <em>bitwise OR</em>'ing together 
 * (that is, using the <code>int</code> "|" operator) two or more
 * of those <code>SWT</code> style constants. The class description
 * lists the style constants that are applicable to the class.
 * Style bits are also inherited from superclasses.
 * </p>
 *
 * @param parent a composite control which will be the parent of the new instance (cannot be null)
 * @param style the style of control to construct
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the parent is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the parent</li>
 *    <li>ERROR_INVALID_SUBCLASS - if this class is not an allowed subclass</li>
 * </ul>
 *
 * @see SWT#HORIZONTAL
 * @see SWT#VERTICAL
 * @see Widget#checkSubclass
 * @see Widget#getStyle
 */
public Sash (Composite parent, int style) {
	super (parent, checkStyle (style));
}

/**
 * Adds the listener to the collection of listeners who will
 * be notified when the control is selected, by sending
 * it one of the messages defined in the <code>SelectionListener</code>
 * interface.
 * <p>
 * When <code>widgetSelected</code> is called, the x, y, width, and height fields of the event object are valid.
 * If the reciever is being dragged, the event object detail field contains the value <code>SWT.DRAG</code>.
 * <code>widgetDefaultSelected</code> is not called.
 * </p>
 *
 * @param listener the listener which should be notified
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the listener is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see SelectionListener
 * @see #removeSelectionListener
 * @see SelectionEvent
 */
public void addSelectionListener (SelectionListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	TypedListener typedListener = new TypedListener (listener);
	addListener (SWT.Selection,typedListener);
	addListener (SWT.DefaultSelection,typedListener);
}

int callWindowProc (int msg, int mp1, int mp2) {
	if (handle == 0) return 0;
	// Paint the bar before Control dispatches any SWT.Paint listeners.
	if (msg == OS.WM_PAINT) {
		paintSash ();
		return 0;
	}
	return OS.WinDefWindowProc (handle, msg, mp1, mp2);
}

int defaultBackground () {
	return OS.SYSCLR_BUTTONMIDDLE;
}

int findCursor () {
	int cursor = super.findCursor ();
	if (cursor != 0) return cursor;
	int id = (style & SWT.HORIZONTAL) != 0 ? OS.SPTR_SIZENS : OS.SPTR_SIZEWE;
	return OS.WinQuerySysPointer (OS.HWND_DESKTOP, id, false);
}

void paintSash () {
	RECTL rect = new RECTL ();
	if (!OS.WinQueryWindowRect (handle, rect)) return;
	int paintPS = OS.WinBeginPaint (handle, OS.NULLHANDLE, null);
	if (paintPS == 0) return;
	try {
		if (getDisplay ().hPalette == 0) {
			OS.GpiCreateLogColorTable (paintPS, 0, OS.LCOLF_RGB, 0, 0, null);
		}
		drawBackground (paintPS, rect);
		if ((style & SWT.HORIZONTAL) != 0) {
			if (rect.yTop - rect.yBottom < 2) return;
			int bottom = rect.yBottom;
			rect.yBottom = rect.yTop - 1;
			OS.WinFillRect (paintPS, rect, OS.SYSCLR_BUTTONLIGHT);
			rect.yBottom = bottom;
			rect.yTop = bottom + 1;
		} else {
			if (rect.xRight - rect.xLeft < 2) return;
			int right = rect.xRight;
			rect.xRight = rect.xLeft + 1;
			OS.WinFillRect (paintPS, rect, OS.SYSCLR_BUTTONLIGHT);
			rect.xLeft = right - 1;
			rect.xRight = right;
		}
		OS.WinFillRect (paintPS, rect, OS.SYSCLR_BUTTONDARK);
	} finally {
		OS.WinEndPaint (paintPS);
	}
}

MRESULT WM_SIZE (int mp1, int mp2) {
	int width = resizeWidth, height = resizeHeight;
	MRESULT result = super.WM_SIZE (mp1, mp2);
	if (!isDisposed () && (width != resizeWidth || height != resizeHeight)) {
		OS.WinInvalidateRect (handle, null, false);
	}
	return result;
}

static int checkStyle (int style) {
	return checkBits (style, SWT.HORIZONTAL, SWT.VERTICAL, 0, 0, 0, 0);
}

public Point computeSize (int wHint, int hHint, boolean changed) {
	checkWidget ();
	int border = getBorderWidth ();
	int width = border * 2, height = border * 2;
	if ((style & SWT.HORIZONTAL) != 0) {
		width += DEFAULT_WIDTH;  height += 3;
	} else {
		width += 3; height += DEFAULT_HEIGHT;
	}
	if (wHint != SWT.DEFAULT) width = wHint + (border * 2);
	if (hHint != SWT.DEFAULT) height = hHint + (border * 2);
	return new Point (width, height);
}

/* void drawBand (int x, int y, int width, int height) {
	int hwndTrack = parent.handle;
	byte [] bits = {-86, 0, 85, 0, -86, 0, 85, 0, -86, 0, 85, 0, -86, 0, 85, 0};
	int stippleBitmap = OS.CreateBitmap (8, 8, 1, 1, bits);
	int stippleBrush = OS.CreatePatternBrush (stippleBitmap);
	int hDC = OS.GetDCEx (hwndTrack, 0, OS.DCX_CACHE);
	int oldBrush = OS.SelectObject (hDC, stippleBrush);
	OS.PatBlt (hDC, x, y, width, height, OS.PATINVERT);
	OS.SelectObject (hDC, oldBrush);
	OS.ReleaseDC (hwndTrack, hDC);
	OS.DeleteObject (stippleBrush);
	OS.DeleteObject (stippleBitmap);
}
 */
/**
 * Removes the listener from the collection of listeners who will
 * be notified when the control is selected.
 *
 * @param listener the listener which should be notified
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the listener is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see SelectionListener
 * @see #addSelectionListener
 */
public void removeSelectionListener(SelectionListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	if (eventTable == null) return;
	eventTable.unhook (SWT.Selection, listener);
	eventTable.unhook (SWT.DefaultSelection,listener);	
}

PSZ windowClass () {
	return getDisplay ().windowClass;
}

int windowProc () {
	return getDisplay ().windowProc;
}

int windowProc (int msg, int mp1, int mp2) {
	switch (msg) {
		case OS.WM_BUTTON1DOWN: return wmButton1Down (mp1, mp2);
		case OS.WM_MOUSEMOVE: if (dragging) return wmMouseMove (mp1, mp2); break;
		case OS.WM_BUTTON1UP: if (dragging) return wmButton1Up (mp1, mp2); break;
	}
	return super.windowProc (msg, mp1, mp2);
}

/*
 * Pointer position of a mouse message (given in the sash window
 * coordinates) expressed in SWT coordinates of the parent.
 */
int [] pointInParent (int mp1) {
	int [] pt = new int [] {(short) (mp1 & 0xFFFF), (short) (mp1 >> 16)};
	OS.WinMapWindowPoints (handle, parent.handle, pt, 1);
	pt [1] = parent.getClientArea ().height - pt [1];
	return pt;
}

Event dragEvent (int x, int y, Rectangle bounds, int detail) {
	Event event = new Event ();
	event.x = x;  event.y = y;
	event.width = bounds.width;  event.height = bounds.height;
	event.detail = detail;
	return event;
}

int wmButton1Down (int mp1, int mp2) {
	Rectangle bounds = getBounds ();
	int [] pt = pointInParent (mp1);
	startX = pt [0] - bounds.x;  startY = pt [1] - bounds.y;
	lastX = bounds.x;  lastY = bounds.y;

	/* The event must be sent because doit flag is used */
	Event event = dragEvent (lastX, lastY, bounds, SWT.DRAG);
	sendEvent (SWT.Selection, event);
	if (isDisposed ()) return 1;
	if (event.doit) {
		dragging = OS.WinSetCapture (OS.HWND_DESKTOP, handle);
	}
	return 1;
}

int wmMouseMove (int mp1, int mp2) {
	wmPointer (mp1, mp2);
	Rectangle bounds = getBounds ();
	Rectangle area = parent.getClientArea ();
	int [] pt = pointInParent (mp1);
	int newX = lastX, newY = lastY;
	if ((style & SWT.VERTICAL) != 0) {
		newX = Math.max (0, Math.min (pt [0] - startX, area.width - bounds.width));
	} else {
		newY = Math.max (0, Math.min (pt [1] - startY, area.height - bounds.height));
	}
	if (newX == lastX && newY == lastY) return 1;

	Event event = dragEvent (newX, newY, bounds, SWT.DRAG);
	sendEvent (SWT.Selection, event);
	if (isDisposed ()) return 1;

	/* The sash follows the pointer while it is dragged */
	if (event.doit) {
		lastX = event.x;  lastY = event.y;
		setBounds (lastX, lastY, bounds.width, bounds.height);
	}
	return 1;
}

int wmButton1Up (int mp1, int mp2) {
	dragging = false;
	OS.WinSetCapture (OS.HWND_DESKTOP, OS.NULLHANDLE);
	Event event = dragEvent (lastX, lastY, getBounds (), 0);
	sendEvent (SWT.Selection, event);
	return 1;
}

/* LRESULT WM_ERASEBKGND (int wParam, int lParam) {
	LRESULT result = super.WM_ERASEBKGND (wParam, lParam);
	if (result != null) return result;
	drawBackground (wParam);
	return LRESULT.ONE;
}
 */
// LRESULT WM_KEYDOWN (int wParam, int lParam) {
	// LRESULT result = super.WM_KEYDOWN (wParam, lParam);
	// if (result != null) return result;
	// switch (wParam) {
		// case OS.VK_LEFT:
		// case OS.VK_RIGHT:
		// case OS.VK_UP:
		// case OS.VK_DOWN:
			// 
			// /* Calculate the new x or y position */
			// if (OS.GetKeyState (OS.VK_LBUTTON) < 0) return result;
			// int step = OS.GetKeyState (OS.VK_CONTROL) < 0 ? INCREMENT : PAGE_INCREMENT;
			// POINT pt = new POINT ();
			// if ((style & SWT.VERTICAL) != 0) {
				// if (wParam == OS.VK_UP || wParam == OS.VK_DOWN) break;
				// pt.x = wParam == OS.VK_LEFT ? -step : step;
			// } else {
				// if (wParam == OS.VK_LEFT || wParam == OS.VK_RIGHT) break;
				// pt.y = wParam == OS.VK_UP ? -step : step;
			// }
			// int hwndTrack = parent.handle;
			// OS.MapWindowPoints (handle, hwndTrack, pt, 1);
			// RECT rect = new RECT (), clientRect = new RECT ();
			// OS.GetWindowRect (handle, rect);
			// int width = rect.right - rect.left;
			// int height = rect.bottom - rect.top;
			// OS.GetClientRect (hwndTrack, clientRect);
			// int clientWidth = clientRect.right - clientRect.left;
			// int clientHeight = clientRect.bottom - clientRect.top;
			// int newX = lastX, newY = lastY;
			// if ((style & SWT.VERTICAL) != 0) {
				// newX = Math.min (Math.max (0, pt.x - startX), clientWidth - width);
			// } else {
				// newY = Math.min (Math.max (0, pt.y - startY), clientHeight - height);
			// }
			// if (newX == lastX && newY == lastY) return result;
// 
			// /* Update the pointer position */
			// POINT cursorPt = new POINT ();
			// cursorPt.x = pt.x;  cursorPt.y = pt.y;
			// OS.ClientToScreen (parent.handle, cursorPt);
			// if ((style & SWT.VERTICAL) != 0) {
				// cursorPt.y += height / 2;
			// }
			// else {
				// cursorPt.x += width / 2;
			// }
			// OS.SetCursorPos (cursorPt.x, cursorPt.y);
// 
			// /* The event must be sent because doit flag is used */
			// Event event = new Event ();
			// event.x = newX;  event.y = newY;
			// event.width = width;  event.height = height;
			// 
			// /*
			// * It is possible (but unlikely), that application
			// * code could have disposed the widget in the selection
			// * event.  If this happens, end the processing of the
			// * Windows message by returning zero as the result of
			// * the window proc.
			// */
			// sendEvent (SWT.Selection, event);
			// if (isDisposed ()) return LRESULT.ZERO;
			// return result;
	// }
	// return result;
// }
// 
// LRESULT WM_GETDLGCODE (int wParam, int lParam) {
	// return new LRESULT (OS.DLGC_STATIC);
// }
// 
// LRESULT WM_LBUTTONDOWN (int wParam, int lParam) {
	// LRESULT result = super.WM_LBUTTONDOWN (wParam, lParam);
// 
	// /* Compute the banding rectangle */
	// int hwndTrack = parent.handle;
	// POINT pt = new POINT ();
	// pt.x = (short) (lParam & 0xFFFF);
	// pt.y = (short) (lParam >> 16);
	// RECT rect = new RECT ();
	// OS.GetWindowRect (handle, rect);
	// OS.MapWindowPoints (handle, 0, pt, 1);
	// startX = pt.x - rect.left;
	// startY = pt.y - rect.top;
	// OS.MapWindowPoints (0, hwndTrack, rect, 2);
	// lastX = rect.left;  lastY = rect.top;
	// int width = rect.right - rect.left;
	// int height = rect.bottom - rect.top;
// 
	// /* The event must be sent because doit flag is used */
	// Event event = new Event ();
	// event.x = lastX;  event.y = lastY;
	// event.width = width;  event.height = height;
	// event.detail = SWT.DRAG;
	// 
	// /*
	// * It is possible (but unlikely), that application
	// * code could have disposed the widget in the selection
	// * event.  If this happens, end the processing of the
	// * Windows message by returning zero as the result of
	// * the window proc.
	// */
	// sendEvent (SWT.Selection, event);
	// if (isDisposed ()) return LRESULT.ZERO;
	// 
	// /* Draw the banding rectangle */
	// if (event.doit) {
		// dragging = true;
		// menuShell ().bringToTop ();
		// if (OS.IsWinCE) {
			// OS.UpdateWindow (hwndTrack);
		// } else {
			// int flags = OS.RDW_UPDATENOW | OS.RDW_ALLCHILDREN;
			// OS.RedrawWindow (hwndTrack, null, 0, flags);
		// }
		// drawBand (lastX = event.x, lastY = event.y, width, height);
	// }
	// return result;
// }
// 
// LRESULT WM_LBUTTONUP (int wParam, int lParam) {
	// LRESULT result = super.WM_LBUTTONUP (wParam, lParam);
// 
	// /* Compute the banding rectangle */
	// if (!dragging) return result;
	// dragging = false;
	// RECT rect = new RECT ();
	// OS.GetWindowRect (handle, rect);
	// int width = rect.right - rect.left;
	// int height = rect.bottom - rect.top;
	// 
	// /* The event must be sent because doit flag is used */
	// Event event = new Event ();
	// event.x = lastX;  event.y = lastY;
	// event.width = width;  event.height = height;
	// drawBand (lastX, lastY, width, height);
	// sendEvent (SWT.Selection, event);
	// // widget could be disposed at this point
	// return result;
// }
// 
// LRESULT WM_MOUSEMOVE (int wParam, int lParam) {
	// LRESULT result = super.WM_MOUSEMOVE (wParam, lParam);
	// if (result != null) return result;
	// if (!dragging || ((wParam & OS.MK_LBUTTON) == 0)) return result;
// 
	// /* Compute the banding rectangle */
	// POINT pt = new POINT ();
	// pt.x = (short) (lParam & 0xFFFF);
	// pt.y = (short) (lParam >> 16);
	// int hwndTrack = parent.handle;
	// OS.MapWindowPoints (handle, hwndTrack, pt, 1);
	// RECT rect = new RECT (), clientRect = new RECT ();
	// OS.GetWindowRect (handle, rect);
	// int width = rect.right - rect.left;
	// int height = rect.bottom - rect.top;
	// OS.GetClientRect (hwndTrack, clientRect);
	// int clientWidth = clientRect.right - clientRect.left;
	// int clientHeight = clientRect.bottom - clientRect.top;
	// int newX = lastX, newY = lastY;
	// if ((style & SWT.VERTICAL) != 0) {
		// newX = Math.min (Math.max (0, pt.x - startX), clientWidth - width);
	// } else {
		// newY = Math.min (Math.max (0, pt.y - startY), clientHeight - height);
	// }
	// if (newX == lastX && newY == lastY) return result;
	// drawBand (lastX, lastY, width, height);
// 
	// /* The event must be sent because doit flag is used */
	// Event event = new Event ();
	// event.x = newX;  event.y = newY;
	// event.width = width;  event.height = height;
	// event.detail = SWT.DRAG;
	// 
	// /*
	// * It is possible (but unlikely), that application
	// * code could have disposed the widget in the selection
	// * event.  If this happens, end the processing of the
	// * Windows message by returning zero as the result of
	// * the window proc.
	// */
	// sendEvent (SWT.Selection, event);
	// if (isDisposed ()) return LRESULT.ZERO;
// 
	// /* Draw the banding rectangle */
	// if (event.doit) {
		// lastX = event.x; lastY = event.y;
		// if (OS.IsWinCE) {
			// OS.UpdateWindow (hwndTrack);
		// } else {
			// int flags = OS.RDW_UPDATENOW | OS.RDW_ALLCHILDREN;
			// OS.RedrawWindow (hwndTrack, null, 0, flags);
		// }
		// drawBand (lastX, lastY, width, height);
	// }
	// return result;
// }
// 
// LRESULT WM_SETCURSOR (int wParam, int lParam) {
	// LRESULT result = super.WM_SETCURSOR (wParam, lParam);
	// if (result != null) return result;
	// int hitTest = lParam & 0xFFFF;
 	// if (hitTest == OS.HTCLIENT) {
	 	// int hCursor;
	 	// if ((style & SWT.HORIZONTAL) != 0) {
			// hCursor = OS.LoadCursor (0, OS.IDC_SIZENS);
	 	// } else {
			// hCursor = OS.LoadCursor (0, OS.IDC_SIZEWE);
	 	// }
		// OS.SetCursor (hCursor);
		// return LRESULT.ONE;
	// }
	// return result;
// }

}
