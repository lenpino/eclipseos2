package org.eclipse.swt.widgets;

/*
 * OS/2 version.
 * Copyright (c) 2002, 2008 EclipseOS2 Team.
 */

/*
 * Copyright (c) 2000, 2002 IBM Corp.  All rights reserved.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */

import org.eclipse.swt.internal.*;
import org.eclipse.swt.internal.pm.*;
import org.eclipse.swt.*;
import org.eclipse.swt.graphics.*;
import org.eclipse.swt.events.*;

/**
 * Instances of this class provide the appearance and
 * behavior of <code>Shells</code>, but are not top
 * level shells or dialogs. Class <code>Shell</code>
 * shares a significant amount of code with this class,
 * and is a subclass.
 * <p>
 * Instances are always displayed in one of the maximized, 
 * minimized or normal states:
 * <ul>
 * <li>
 * When an instance is marked as <em>maximized</em>, the
 * window manager will typically resize it to fill the
 * entire visible area of the display, and the instance
 * is usually put in a state where it can not be resized 
 * (even if it has style <code>RESIZE</code>) until it is
 * no longer maximized.
 * </li><li>
 * When an instance is in the <em>normal</em> state (neither
 * maximized or minimized), its appearance is controlled by
 * the style constants which were specified when it was created
 * and the restrictions of the window manager (see below).
 * </li><li>
 * When an instance has been marked as <em>minimized</em>,
 * its contents (client area) will usually not be visible,
 * and depending on the window manager, it may be
 * "iconified" (that is, replaced on the desktop by a small
 * simplified representation of itself), relocated to a
 * distinguished area of the screen, or hidden. Combinations
 * of these changes are also possible.
 * </li>
 * </ul>
 * </p>
 * Note: The styles supported by this class must be treated
 * as <em>HINT</em>s, since the window manager for the
 * desktop on which the instance is visible has ultimate
 * control over the appearance and behavior of decorations.
 * For example, some window managers only support resizable
 * windows and will always assume the RESIZE style, even if
 * it is not set.
 * <dl>
 * <dt><b>Styles:</b></dt>
 * <dd>BORDER, CLOSE, MIN, MAX, NO_TRIM, RESIZE, TITLE, ON_TOP, TOOL</dd>
 * <dt><b>Events:</b></dt>
 * <dd>(none)</dd>
 * </dl>
 * Class <code>SWT</code> provides two "convenience constants"
 * for the most commonly required style combinations:
 * <dl>
 * <dt><code>SHELL_TRIM</code></dt>
 * <dd>
 * the result of combining the constants which are required
 * to produce a typical application top level shell: (that 
 * is, <code>CLOSE | TITLE | MIN | MAX | RESIZE</code>)
 * </dd>
 * <dt><code>DIALOG_TRIM</code></dt>
 * <dd>
 * the result of combining the constants which are required
 * to produce a typical application dialog shell: (that 
 * is, <code>TITLE | CLOSE | BORDER</code>)
 * </dd>
 * </dl>
 * <p>
 * IMPORTANT: This class is intended to be subclassed <em>only</em>
 * within the SWT implementation.
 * </p>
 *
 * @see #getMinimized
 * @see #getMaximized
 * @see Shell
 * @see SWT
 */

public class Decorations extends Canvas {
//@@TODO(dmik)    
	Image image;
	/* The icon of the frame made from a bitmap given to setImage(), freed with the window */
	Image icon;
	/* The pointer (PM icon) made from the bitmaps of icon, destroyed with it */
	int hIconPointer;
	Menu menuBar;
	Menu [] menus;
	MenuItem [] items;
	Control savedFocus;
	Button defaultButton, saveDefault;
//@@TODO (dmik): later    
	int swFlags, hAccel, nAccel;
//	int hwndCB, hwndTB, hIcon;
//	
//	/*
//	* The start value for WM_COMMAND id's.
//	* Windows reserves the values 0..100.
//	*/
//@@TODO (lpino): For now we keep this in place
	static final int ID_START = 100;

    int frameHandle;

    static final int FrameProc; 
    static final PSZ FrameClass = PSZ.getAtom (OS.WC_FRAME);
    static {
        CLASSINFO pclsiClassInfo = new CLASSINFO ();
        OS.WinQueryClassInfo (OS.NULLHANDLE, FrameClass, pclsiClassInfo);
        FrameProc = pclsiClassInfo.pfnWindowProc;
    }
    
    /*
     *  Feature in OS/2. When null or zero length string is passed to
     *  WinCreateWindow() when creating WC_FRAME OS/2 uses the title of the
     *  parent process as the window title in the window list. We use the
     *  one-space string to override this behavior.
     */
    static final PSZ EmptyTitle = new PSZ (" ");
    
/**
 * Prevents uninitialized instances from being created outside the package.
 */
Decorations () {
}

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
 * @see SWT#BORDER
 * @see SWT#CLOSE
 * @see SWT#MIN
 * @see SWT#MAX
 * @see SWT#RESIZE
 * @see SWT#TITLE
 * @see SWT#NO_TRIM
 * @see SWT#SHELL_TRIM
 * @see SWT#DIALOG_TRIM
 * @see SWT#ON_TOP
 * @see SWT#TOOL
 * @see Widget#checkSubclass
 * @see Widget#getStyle
 */
public Decorations (Composite parent, int style) {
    super (parent, checkStyle (style));
}


void add (Menu menu) {
	if (menus == null) menus = new Menu [4];
	for (int i=0; i<menus.length; i++) {
		if (menus [i] == null) {
			menus [i] = menu;
			return;
		}
	}
	Menu [] newMenus = new Menu [menus.length + 4];
	newMenus [menus.length] = menu;
	System.arraycopy (menus, 0, newMenus, 0, menus.length);
	menus = newMenus;
}

void add (MenuItem item) {
	if (items == null) items = new MenuItem [12];
	for (int i=0; i<items.length; i++) {
		if (items [i] == null) {
			item.id = i + ID_START;
			items [i] = item;
			return;
		}
	}
	item.id = items.length + ID_START;
	MenuItem [] newItems = new MenuItem [items.length + 12];
	newItems [items.length] = item;
	System.arraycopy (items, 0, newItems, 0, items.length);
	items = newItems;
}

void bringToTop () {
//@@TODO(dmik): how to take SWT.ON_TOP flag into account under OS/2?
//    /*
//    * This code is intentionally commented.  On some platforms,
//    * the ON_TOP style creates a shell that will stay on top
//    * of every other shell on the desktop.  Using SetWindowPos ()
//    * with HWND_TOP caused problems on Windows so this code is
//    * commented out until this functionality is specified and
//    * the problems are fixed.
//    */
////    if ((style & SWT.ON_TOP) != 0) {
////	  int flags = OS.SWP_NOSIZE | OS.SWP_NOMOVE | OS.SWP_NOACTIVATE; 
////        OS.SetWindowPos (handle, OS.HWND_TOP, 0, 0, 0, 0, flags);
////    } else {
//        OS.BringWindowToTop (handle);
////    }
    OS.WinSetWindowPos (frameHandle, OS.HWND_TOP, 0, 0, 0, 0, 
        OS.SWP_ZORDER | OS.SWP_ACTIVATE);
}

static int checkStyle (int style) {
    /* 
     *  FCF_CLOSEBUTTON requires FCF_SYSMENU. But currently SWT.CLOSE =
     *  SWT.MENU, so we don't actually need the following line.
     */
    //if ((style & (SWT.CLOSE)) != 0) style |= SWT.MENU;
    
    /*  
     *  Altough OS/2 allows to create min/max/sysmenu/close
     *  buttons without creating a title, here we disable this behavior
     *  because otherwise it will be left blank by the default frame
     *  window procedure leaves title space -- it doesn't look pretty.
     */
    if ((style & (SWT.MENU | SWT.MIN | SWT.MAX | SWT.CLOSE)) != 0) {
        style |= SWT.TITLE;
    }
    return style;
}

protected void checkSubclass () {
    if (!isValidSubclass ()) error (SWT.ERROR_INVALID_SUBCLASS);
}

Control computeTabGroup () {
	return this;
}

Control computeTabRoot () {
	return this;
}

public Rectangle computeTrim (int x, int y, int width, int height) {
	checkWidget ();
        RECTL rcl = new RECTL ();
        rcl.xLeft = x; rcl.yBottom = y;
        rcl.xRight = x + width; rcl.yTop = y + height;
     
     /* Get the size of the scroll bars */
    if (horizontalBar != null) rcl.yTop += OS.WinQuerySysValue (OS.HWND_DESKTOP, OS.SV_CYHSCROLL);
    if (verticalBar != null) rcl.xRight += OS.WinQuerySysValue (OS.HWND_DESKTOP, OS.SV_CXVSCROLL);
    /* Get the height of the menu bar */
    //@@TEMP(lpino): I'm not sure if we need to calculate the height of the menu using SV_CYMENU'
//	if (hasMenu) {
//		RECTL testRect = new RECTL ();
//		OS.WinSetRect (testRect, 0, 0, rcl.xRight - rcl.xLeft, rcl.yTop - rcl.yBottom);
//		OS.SendMessage (handle, OS.WM_NCCALCSIZE, 0, testRect);
//		while ((testRect.bottom - testRect.top) < height) {
//			rect.top -= OS.WinQuerySysValue (handleFrame, OS.SV_CYMENU) - OS.WinQuerySysValue (handleFrame, OS.SV_CYBORDER);
//			OS.SetRect(testRect, 0, 0, rect.right - rect.left, rect.bottom - rect.top);
//			OS.SendMessage (handle, OS.WM_NCCALCSIZE, 0, testRect);
//		}
//	}
    OS.WinCalcFrameRect (frameHandle, rcl, false);
    return new Rectangle (rcl.xLeft, rcl.yBottom, rcl.xRight - rcl.xLeft, rcl.yTop - rcl.yBottom);
}

void createAcceleratorTable () {
	hAccel = nAccel = 0;
	int maxAccel = 0;
	if (menuBar == null || items == null) {
             return;
	} else {
		maxAccel = items.length;
	}
//	int size = ACCEL.sizeof;
        ACCELTABLE pacctAccelTable = new ACCELTABLE();
        ACCEL[] accelList = new ACCEL[maxAccel];
//	byte [] buffer1 = new byte [size];	
//	byte [] buffer2 = new byte [maxAccel * size];
	if (menuBar != null && items != null) {
		for (int i=0; i<items.length; i++) {
			MenuItem item = items [i];
			if (item != null && item.accelerator != 0) {
				Menu parent = item.parent;
				while (parent != null && parent != menuBar) {
					parent = parent.getParentMenu ();
				}
				if (parent == menuBar) {
                                    	ACCEL accel = new ACCEL ();
					item.fillAccel (accel);
                                        accelList[nAccel] = accel;
//					OS.MoveMemory (buffer1, accel, size);
//					System.arraycopy (buffer1, 0, buffer2, nAccel * size, size);
					nAccel++;
				}
			}
		}
                pacctAccelTable.cAccel = (short)nAccel;
                //@@TEMP(lpino): in the future we should get this value from somewhere(WinQueryCp)
                pacctAccelTable.codepage = (short)437;
                pacctAccelTable.aaccel = new ACCEL[nAccel];
                for(int i= 0;i < nAccel;i++)
                    pacctAccelTable.aaccel[i] = accelList[i];
	}
       if (nAccel != 0) hAccel = OS.WinCreateAccelTable(getDisplay().hab, pacctAccelTable);
        /* A table that the frame does not take is destroyed */
        if(!OS.WinSetAccelTable(getDisplay().hab, hAccel, frameHandle)) OS.WinDestroyAccelTable(hAccel);
//	if (nAccel != 0) hAccel = OS.CreateAcceleratorTable (buffer2, nAccel);
}

void createHandle () {
    /*
     *  Create a frame window.
     *
     *  Note: if the parent and owned differ, the owner must be a WC_FRAME
     *  window (except the sutiation when the parent is HWND_DESKTOP and the
     *  owner is NULLHANDLE). Otherwise, destroyinh the owner will most likely
     *  not destroy the ownee, but SWT relies on this (see
     *  Widget.destroyWidget()). Also, if the owner is not an SWT window,
     *  resources for this ownee window are not freed.
     *
     *  For embedded Shell windows it is solved by handling the WM_DESTROY
     *  message, but the shell's parent (in SWT terminology) still has to be
     *  a WC_FRAME window since its handle is used as an owner (see below).
     */
    int hwndOwner = OS.NULLHANDLE;
    if (parent != null){
        if (parent instanceof Shell){
            hwndOwner = ((Shell) parent).frameHandle;
        }
        else{
            hwndOwner = parent.handle;
        }
    }
    int hwndParent = OS.HWND_DESKTOP;
    /*
     *  Shell constructor presets the handle to OS.HWND_DESKTOP (which is
     *  sensible if it has a parent) to cause secondary Shells to be created.
     */
    if (handle != 0)
        hwndParent = handle;
    else
        if (parent != null)
            if (parent instanceof Shell)
                hwndParent = ((Shell) parent).frameHandle;
            else
                hwndParent = parent.handle;
    frameHandle = OS.WinCreateWindow (
        hwndParent,
        windowFrameClass (),
        null,
        widgetFrameStyle (),
        0, getParentHeight(), 0, 0,
        hwndOwner,
        OS.HWND_TOP,
        0,
        0,
        0
    );
    if (frameHandle == 0) error (SWT.ERROR_NO_HANDLES);
//@@TODO (dmik): debug code, remove when no more necessary 
/* System.out.println (
    "Decorations.createHandle(): WC_FRAME has been created:\n" +
    "    hwnd = " + Integer.toHexString (frameHandle) + "\n" +
    "    hwnd.parent = " + Integer.toHexString (hwndParent) + "\n" +
    "    hwnd.owner = " + Integer.toHexString (hwndOwner) + "\n" +
    "    class = " + windowFrameClass() + "\n" +
    "    style = " + Integer.toHexString (widgetFrameStyle())
);
 */
    FRAMECDATA fcdata = new FRAMECDATA ();
    fcdata.flCreateFlags = widgetFrameFlags ();
    OS.WinCreateFrameControls (frameHandle, fcdata, null);
    OS.WinSendMsg (frameHandle, OS.WM_UPDATEFRAME, fcdata.flCreateFlags, 0);
    /*
     *  Create a client window.
     */
    handle = OS.WinCreateWindow (
        frameHandle,
        windowClass (),
        EmptyTitle,
        widgetStyle (),
        0, 0, 0, 0,
        frameHandle,
        OS.HWND_BOTTOM,
        OS.FID_CLIENT,
        0,
        0
    );
    if (handle == 0) error (SWT.ERROR_NO_HANDLES);
    state |= CANVAS;
//@@TODO (dmik): debug code, remove when no more necessary 
/* System.out.println (
    "Decorations.createHandle(): FID_CLIENT window has been created:\n" +
    "    hwnd = " + Integer.toHexString (handle) + "\n" +
    "    hwnd.parent = hwnd.owner = " + Integer.toHexString (frameHandle) + "\n" +
    "    class = " + windowClass() + "\n" +
    "    style = " + Integer.toHexString (widgetStyle())
);
 *///@@TODO(dmik): do something for MDI windows if needed    
    if (parent == null) return;
    setParent ();
    setSystemMenu ();
}


void destroyAcceleratorTable () {
	if (hAccel != 0 && hAccel != -1) OS.WinDestroyAccelTable (hAccel);
	hAccel = -1;
	scheduleAcceleratorTable ();
}

/*
* The table is made in the event loop, not by the first key: PM loses the key that goes down
* while the table is being made and set in the frame (the accelerator of that key never
* arrives, seen with real keys 2026-11-23), and the menus change many times while a window
* is built, so it is made once, when they are quiet.
*/
boolean accelPending;

void scheduleAcceleratorTable () {
	if (accelPending || handle == 0 || isDisposed ()) return;
	final Display display = getDisplay ();
	if (display == null || display.isDisposed ()) return;
	accelPending = true;
	display.asyncExec (new Runnable () {
		public void run () {
			accelPending = false;
			if (!isDisposed () && handle != 0 && hAccel == -1) createAcceleratorTable ();
		}
	});
}

void destroyWidget () {
    int hwnd = frameHandle;
    releaseHandle ();
    if (hwnd != 0) {
//@@TEMP(dmik): debug code, remove when no more necessary 
//System.out.println (
//    "Decorations.destroyWidget(): WC_FRAME is being derstroyed:\n    hwnd = " +
//    Integer.toHexString (hwnd)
//);
        OS.WinDestroyWindow (hwnd);
    }
}


Menu findMenu (int hMenu) {
	if (menus == null) return null;
	for (int i=0; i<menus.length; i++) {
		Menu menu = menus [i];
                if ((menu != null))
		if ((menu != null) && (hMenu == menu.handle)) return menu;
	}
	return null;
}

MenuItem findMenuItem (int id) {
	if (items == null) return null;
	id = id - ID_START;
	if (0 <= id && id < items.length) return items [id];
	return null;
}

int getBounds (SWP swp) {
    if ((OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MINIMIZED) != 0) {
        int parentHeight = getParentHeight();
        swp.x = OS.WinQueryWindowUShort (frameHandle, OS.QWS_XRESTORE);
        swp.y = OS.WinQueryWindowUShort (frameHandle, OS.QWS_YRESTORE);
        swp.cx = OS.WinQueryWindowUShort (frameHandle, OS.QWS_CXRESTORE);
        swp.cy = OS.WinQueryWindowUShort (frameHandle, OS.QWS_CYRESTORE);
        swp.y = parentHeight - (swp.y + swp.cy);
        return parentHeight;
    } else {
        int parentHeight = getParentHeight();
        OS.WinQueryWindowPos (frameHandle, swp);
        swp.y = parentHeight - (swp.y + swp.cy);
        return parentHeight;
    }
}

public Rectangle getClientArea () {
	checkWidget ();
    int bits = OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE);
    if ((bits & OS.WS_MINIMIZED) != 0) {
        /*  
         *  Feature in OS/2. If the frame is minimized, WM_CALCFRAMERECT does
         *  not calculate the client area size -- it simply leaves the passed
         *  rectangle unchanged. The solution is to temporary clear the
         *  WS_MINIMIZED bit. 
         */
        SWP swp = new SWP ();
        getBounds (swp);
        RECTL rcl = new RECTL ();
        rcl.xLeft = 0; rcl.yBottom = 0;
        rcl.xRight = swp.cx; rcl.yTop = swp.cy;
        OS.WinSetWindowULong (frameHandle, OS.QWL_STYLE, bits & (~OS.WS_MINIMIZED));
        OS.WinSendMsg (frameHandle, OS.WM_CALCFRAMERECT, rcl, OS.TRUE);
        OS.WinSetWindowULong (frameHandle, OS.QWL_STYLE, bits);
        return new Rectangle (0, 0, rcl.xRight - rcl.xLeft, rcl.yTop - rcl.yBottom);
    } else {
//@@TODO (dmik): in the future should take scroll bars into account
        RECTL rcl = new RECTL ();
        OS.WinQueryWindowRect (handle, rcl);
        return new Rectangle (0, 0, rcl.xRight, rcl.yTop);
    }
}

/**
 * Returns the receiver's default button if one had
 * previously been set, otherwise returns null.
 *
 * @return the default button or null
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see #setDefaultButton
 */
public Button getDefaultButton () {
	checkWidget ();
	return defaultButton;
}

//@@TODO(dmik)
///**
// * Returns the receiver's image if it had previously been 
// * set using <code>setImage()</code>. The image is typically
// * displayed by the window manager when the instance is
// * marked as iconified, and may also be displayed somewhere
// * in the trim when the instance is in normal or maximized
// * states.
// * <p>
// * Note: This method will return null if called before
// * <code>setImage()</code> is called. It does not provide
// * access to a window manager provided, "default" image
// * even if one exists.
// * </p>
// * 
// * @return the image
// *
// * @exception SWTException <ul>
// *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
// *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
// * </ul>
// */
public Image getImage () {
	checkWidget ();
	return image;
}

/**
 * Sets the receiver's image to the argument, which may
 * be null. The image is typically displayed by the window
 * manager when the instance is marked as iconified, and
 * may also be displayed somewhere in the trim when the
 * instance is in normal or maximized states.
 * <p>
 * OS/2 note: the image is the icon of the frame (<code>WM_SETICON</code>). A
 * bitmap is made into an icon with its transparency; an icon is used as it is.
 * </p>
 *
 * @param image the new image (or null)
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_INVALID_ARGUMENT - if the image has been disposed</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setImage (Image image) {
	checkWidget ();
	if (image != null && image.isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
	Image oldIcon = icon;
	int oldPointer = hIconPointer;
	icon = null;
	hIconPointer = 0;
	int hIcon = 0;
	if (image != null) {
		if (image.type == SWT.ICON) {
			hIcon = image.handle;
		} else {
			try {
				ImageData data = image.getImageData ();
				icon = new Image (getDisplay (), data, data.getTransparencyMask ());
				hIcon = pointerOf (icon);
			} catch (SWTException e) {
				/* The window keeps the icon it has */
			} catch (SWTError e) {
			}
		}
	}
	if (hIcon == 0 && image != null && image.type == SWT.ICON) hIcon = pointerOf (image);
	this.image = image;
	OS.WinSendMsg (frameHandle, OS.WM_SETICON, hIcon, 0);
	if (oldPointer != 0) OS.WinDestroyPointer (oldPointer);
	if (oldIcon != null) oldIcon.dispose ();
}

/*
* The pointer for WM_SETICON. An icon of the size of the system icon is a pointer already; any
* other (the 16x16 of a window) is a pair of bitmaps that SWT draws by itself (Image.maskHandle),
* and WM_SETICON would get a bitmap handle and show nothing: a pointer is made of them, with
* the same bitmaps as the mini icon that the system menu of the frame shows.
*/
int pointerOf (Image icon) {
	if (icon.maskHandle == 0) return icon.handle;
	POINTERINFO info = new POINTERINFO ();
	info.fPointer = 0;
	info.hbmColor = icon.handle;
	info.hbmPointer = icon.maskHandle;
	info.hbmMiniColor = icon.handle;
	info.hbmMiniPointer = icon.maskHandle;
	int hptr = OS.WinCreatePointerIndirect (OS.HWND_DESKTOP, info);
	if (hptr != 0) hIconPointer = hptr;
	return hptr;
}

/**
 * Returns <code>true</code> if the receiver is currently
 * maximized, and false otherwise. 
 * <p>
 *
 * @return the maximized state
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see #setMaximized
 */
public boolean getMaximized () {
	checkWidget ();
    return (OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MAXIMIZED) != 0;
}

   
/**
 * Returns the receiver's menu bar if one had previously
 * been set, otherwise returns null.
 *
 * @return the menu bar or null
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public Menu getMenuBar () {
	checkWidget ();
	return menuBar;
}

/**
 * Returns <code>true</code> if the receiver is currently
 * minimized, and false otherwise. 
 * <p>
 *
 * @return the minimized state
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see #setMinimized
 */
public boolean getMinimized () {
	checkWidget ();
    return (OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MINIMIZED) != 0;
}

String getNameText () {
	return getText ();
}

int getParentHeight() {
    return parent.getHeight();
}

/**
 * Returns the receiver's text, which is the string that the
 * window manager will typically display as the receiver's
 * <em>title</em>. If the text has not previously been set, 
 * returns an empty string.
 *
 * @return the text
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public String getText () {
    checkWidget ();
    int length = OS.WinQueryWindowTextLength (frameHandle);
    if (length == 0) return "";
    /* Use the character encoding for the default locale */
    PSZ buffer = new PSZ (length);
    OS.WinQueryWindowText (frameHandle, length+1, buffer);
    return buffer.toString ();
}

boolean isTabGroup () {
	return true;
}

boolean isTabItem () {
	return false;
}

Decorations menuShell () {
	return this;
}

//@@TODO(dmik)
//boolean moveMenu (int hMenuSrc, int hMenuDest) {
//	boolean success = true;
//	TCHAR lpNewItem = new TCHAR (0, "", true);
//	int index = 0, cch = 128;
//	int byteCount = cch * TCHAR.sizeof;
//	int hHeap = OS.GetProcessHeap ();
//	int pszText = OS.HeapAlloc (hHeap, OS.HEAP_ZERO_MEMORY, byteCount);
//	MENUITEMINFO lpmii = new MENUITEMINFO ();
//	lpmii.cbSize = MENUITEMINFO.sizeof;
//	lpmii.fMask = OS.MIIM_STATE | OS.MIIM_ID | OS.MIIM_TYPE | OS.MIIM_DATA | OS.MIIM_SUBMENU;
//	lpmii.dwTypeData = pszText;
//	lpmii.cch = cch;
//	while (OS.GetMenuItemInfo (hMenuSrc, 0, true, lpmii)) {
//		int uFlags = OS.MF_BYPOSITION | OS.MF_ENABLED;
//		int uIDNewItem = lpmii.wID;
//		if ((lpmii.fType & OS.MFT_SEPARATOR) != 0) {
//			uFlags |= OS.MFT_SEPARATOR;
//		} else if (lpmii.hSubMenu != 0) {
//			uFlags |= OS.MF_POPUP;
//			uIDNewItem = lpmii.hSubMenu;
//		}
//		success = OS.InsertMenu (hMenuDest, index, uFlags, uIDNewItem, lpNewItem);
//		if (!success) break;
//		/* Set application data and text info */
//		if ((lpmii.fType & OS.MFT_SEPARATOR) != 0) {
//			lpmii.fMask = OS.MIIM_DATA;
//			success = OS.SetMenuItemInfo (hMenuDest, index, true, lpmii);
//			if (!success) break;
//		} else {
//			lpmii.fMask = OS.MIIM_DATA | OS.MIIM_TYPE;
//			success = OS.SetMenuItemInfo (hMenuDest, index, true, lpmii);
//			if (!success) break;
//			if ((lpmii.fState & (OS.MFS_DISABLED | OS.MFS_GRAYED)) != 0) {
//				OS.EnableMenuItem (hMenuDest, index, OS.MF_BYPOSITION | OS.MF_GRAYED);
//			}
//			if ((lpmii.fState & OS.MFS_CHECKED) != 0) {
//				OS.CheckMenuItem (hMenuDest, index, OS.MF_BYPOSITION | OS.MF_CHECKED);
//			}
//		}
//		OS.RemoveMenu (hMenuSrc, 0, OS.MF_BYPOSITION);
//		index++;
//		lpmii.fMask = OS.MIIM_STATE | OS.MIIM_ID | OS.MIIM_TYPE | OS.MIIM_DATA | OS.MIIM_SUBMENU;
//		/*
//		* Bug in WinCE.  Calling GetItemInfo on an item of type MFT_SEPARATOR with the mask MIIM_TYPE
//		* modifies the value of the field dwTypeData.  The workaround is to reset the field.
//		*/
//		lpmii.dwTypeData = pszText;
//		lpmii.cch = cch;
//	}
//	if (pszText != 0) OS.HeapFree (hHeap, 0, pszText);
//	return success;
//}

void redrawTrimmings () {
    if (!OS.WinIsWindowVisible (frameHandle)) return;
    RECTL rcl = new RECTL ();
    OS.WinQueryWindowRect (frameHandle, rcl);
    int width = rcl.xRight;
    int height = rcl.yTop;
    SWP swp = new SWP ();
    OS.WinQueryWindowPos (handle, swp);
    /*rcl.xLeft = 0; rcl.yBottom = 0;*/
    rcl.xRight = swp.x; /*rcl.yTop = height;*/
    OS.WinInvalidateRect (frameHandle, rcl, true);
    /*rcl.xLeft = 0; rcl.yBottom = 0;*/
    rcl.xRight = width; rcl.yTop = swp.y;
    OS.WinInvalidateRect (frameHandle, rcl, true);
    /*rcl.xLeft = 0;*/ rcl.yBottom = swp.y + swp.cy;
    /*rcl.xRight = width;*/ rcl.yTop = height;
    OS.WinInvalidateRect (frameHandle, rcl, true);
    rcl.xLeft = swp.x + swp.cx; rcl.yBottom = 0;
    /*rcl.xRight = width; rcl.yTop = height;*/
    OS.WinInvalidateRect (frameHandle, rcl, true);
}

public void redraw () {
    checkWidget ();
    redrawTrimmings ();
    super.redraw ();
}

public void redraw (int x, int y, int width, int height, boolean all) {
    checkWidget ();
    if (width <= 0 || height <= 0) return;
    redrawTrimmings ();
    super.redraw (x, y, width, height, all);
    
}

void releaseHandle () {
    super.releaseHandle();
    frameHandle = 0;
}

void releaseWidget () {   
	if (menuBar != null) {
		menuBar.releaseWidget ();
		menuBar.releaseHandle ();
	}
	menuBar = null;
	if (menus != null) {
		for (int i=0; i<menus.length; i++) {
			Menu menu = menus [i];
			if (menu != null && !menu.isDisposed ()) {
				menu.dispose ();
			}
		}
	}
	menus = null;

    super.releaseWidget ();
    if (hIconPointer != 0) OS.WinDestroyPointer (hIconPointer);
    hIconPointer = 0;
    if (icon != null) icon.dispose ();
    icon = null;
    
//@@TODO (dmik): later    
//	if (hIcon != 0) OS.DestroyIcon (hIcon);
//	hIcon = 0;
//	items = null;
//	image = null;
//	savedFocus = null;
//	defaultButton = saveDefault = null;
//	if (hAccel != 0 && hAccel != -1) OS.DestroyAcceleratorTable (hAccel);
//	hAccel = -1;
//	hwndCB = 0;
}

void remove (Menu menu) {
	if (menus == null) return;
	for (int i=0; i<menus.length; i++) {
		if (menus [i] == menu) {
			menus [i] = null;
			return;
		}
	}
}

void remove (MenuItem item) {
	if (items == null) return;
	items [item.id - ID_START] = null;
	item.id = -1;
}

boolean restoreFocus () {
	if (savedFocus != null && savedFocus.isDisposed ()) savedFocus = null;
	if (savedFocus != null && savedFocus.forceFocus ()) return true;
	if (defaultButton != null && !defaultButton.isDisposed ()) {
		if (defaultButton.setFocus ()) return true;
	}
	return false;
}

void saveFocus () {
	Control control = getDisplay ().getFocusControl ();
	if (control != null) setSavedFocus (control);
}

void setBounds (int x, int y, int width, int height, int flags) {
    //@@TODO(dmik): should we take the maximized state into account?    
    if ((OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MINIMIZED) != 0) {
        SWP swp = new SWP();
        int parentHeight = getBounds (swp);
        if ((flags & OS.SWP_MOVE) != 0) {
            swp.x = x;
            swp.y = y; 
        }
        if ((flags & OS.SWP_SIZE) != 0) {
            swp.cx = width;
            swp.cy = height;
            flags |= OS.SWP_MOVE;
            OS.WinSetWindowUShort (frameHandle, OS.QWS_CXRESTORE, (short)swp.cx);
            OS.WinSetWindowUShort (frameHandle, OS.QWS_CYRESTORE, (short)swp.cy);
        }
        if ((flags & OS.SWP_MOVE) != 0 ) {
            swp.y = parentHeight - (swp.y + swp.cy);
            OS.WinSetWindowUShort (frameHandle, OS.QWS_XRESTORE, (short)swp.x);
            OS.WinSetWindowUShort (frameHandle, OS.QWS_YRESTORE, (short)swp.y);
        }
        return;
    } else {
        SWP swp = new SWP();
        int parentHeight = getBounds (swp);
        if ((flags & OS.SWP_MOVE) != 0) {
            swp.x = x;
            swp.y = y; 
        }
        if ((flags & OS.SWP_SIZE) != 0) {
            swp.cx = width;
            swp.cy = height;
            flags |= OS.SWP_MOVE;
        }
        swp.y = parentHeight - (swp.y + swp.cy);
        OS.WinSetWindowPos (frameHandle, 0, swp.x, swp.y, swp.cx, swp.cy, flags);        
    }
}

/**
 * If the argument is not null, sets the receiver's default
 * button to the argument, and if the argument is null, sets
 * the receiver's default button to the first button which
 * was set as the receiver's default button (called the 
 * <em>saved default button</em>). If no default button had
 * previously been set, or the saved default button was
 * disposed, the receiver's default button will be set to
 * null. 
 *
 * @param the new default button
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_INVALID_ARGUMENT - if the button has been disposed</li> 
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setDefaultButton (Button button) {
	checkWidget ();
	setDefaultButton (button, true);
}

void setDefaultButton (Button button, boolean save) {
	if (button == null) {
		if (defaultButton == saveDefault) return;
	} else {
		if (button.isDisposed()) error(SWT.ERROR_INVALID_ARGUMENT);
		if ((button.style & SWT.PUSH) == 0) return;
		if (button == defaultButton) return;
	}
	if (defaultButton != null) {
		if (!defaultButton.isDisposed ()) defaultButton.setDefault (false);
	}
	if ((defaultButton = button) == null) defaultButton = saveDefault;
	if (defaultButton != null) {
		if (!defaultButton.isDisposed ()) defaultButton.setDefault (true);
	}
	if (save || saveDefault == null) saveDefault = defaultButton;
	if (saveDefault != null && saveDefault.isDisposed ()) saveDefault = null;
}

void setDefaultFont () {
}

//@@TODO (dmik): guess remove (note: force focus forwards message to client)
//public boolean setFocus () {
//	checkWidget ();
//	if (this instanceof Shell) return super.setFocus ();
//	/*
//	* Bug in Windows.  Setting the focus to a child of the
//	* receiver interferes with moving and resizing of the
//	* parent shell.  The fix (for now) is to always set the
//	* focus to the shell.
//	*/
//	int hwndFocus = OS.SetFocus (getShell ().handle);
//	return hwndFocus == OS.GetFocus ();
//}

//@@TODO(dmik)
///**
// * Sets the receiver's image to the argument, which may
// * be null. The image is typically displayed by the window
// * manager when the instance is marked as iconified, and
// * may also be displayed somewhere in the trim when the
// * instance is in normal or maximized states.
// * 
// * @param image the new image (or null)
// *
// * @exception IllegalArgumentException <ul>
// *    <li>ERROR_INVALID_ARGUMENT - if the image has been disposed</li> 
// * </ul>
// * @exception SWTException <ul>
// *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
// *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
// * </ul>
// */
//public void setImage (Image image) {
//	checkWidget ();
//	if (image != null && image.isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
//	/*
//	* Feature in WinCE.  WM_SETICON and WM_GETICON set the icon
//	* for the window class, not the window instance.  This means
//	* that it is possible to set an icon into a window and then
//	* later free the icon, thus freeing the icon for every window.
//	* The fix is to avoid the API.
//	* 
//	* On WinCE PPC, icons in windows are not displayed anyways.
//	*/
//	if (OS.IsWinCE) {
//		this.image = image;
//		return;
//	}
//	int hImage = 0;
//	if (image != null) {
//		if (hIcon != 0) OS.DestroyIcon (hIcon);
//		hIcon = 0;
//		switch (image.type) {
//			case SWT.BITMAP:
//				/* Copy the bitmap in case it's a DIB */
//				int hBitmap = image.handle;
//				BITMAP bm = new BITMAP ();
//				OS.GetObject (hBitmap, BITMAP.sizeof, bm);
//				byte [] lpvBits = new byte [(bm.bmWidth + 15) / 16 * 2 * bm.bmHeight];
//				int hMask = OS.CreateBitmap (bm.bmWidth, bm.bmHeight, 1, 1, lpvBits);
//				int hDC = OS.GetDC (handle);
//				int hdcMem = OS.CreateCompatibleDC (hDC);
//				int hColor = OS.CreateCompatibleBitmap (hDC, bm.bmWidth, bm.bmHeight);
//				OS.SelectObject (hdcMem, hColor);
//				int hdcBmp = OS.CreateCompatibleDC (hDC);
//				OS.SelectObject (hdcBmp, hBitmap);
//				OS.BitBlt (hdcMem, 0, 0, bm.bmWidth, bm.bmHeight, hdcBmp, 0, 0, OS.SRCCOPY);
//				ICONINFO info = new ICONINFO ();
//				info.fIcon = true;
//				info.hbmMask = hMask;
//				info.hbmColor = hColor;
//				hImage = hIcon = OS.CreateIconIndirect (info);
//				OS.DeleteObject (hMask);
//				OS.DeleteObject(hColor);
//				OS.DeleteDC (hdcBmp);
//				OS.DeleteDC (hdcMem);
//				OS.ReleaseDC (handle, hDC);
//				break;
//			case SWT.ICON:
//				hImage = image.handle;
//				break;
//			default:
//				return;
//		}
//	}
//	this.image = image;
//	OS.SendMessage (handle, OS.WM_SETICON, OS.ICON_BIG, hImage);
//	
//	/*
//	* Bug in Windows.  When WM_SETICON is used to remove an
//	* icon from the window trimmings for a window with the
//	* extended style bits WS_EX_DLGMODALFRAME, the window
//	* trimmings do not redraw to hide the previous icon.
//	* The fix is to force a redraw.
//	*/
//	if (!OS.IsWinCE) {
//		if (hIcon == 0 && (style & SWT.BORDER) != 0) {
//			int flags = OS.RDW_FRAME | OS.RDW_INVALIDATE;
//			OS.RedrawWindow (handle, null, 0, flags);
//		}
//	}
//}

/**
 * Sets the maximized state of the receiver.
 * If the argument is <code>true</code> causes the receiver
 * to switch to the maximized state, and if the argument is
 * <code>false</code> and the receiver was previously maximized,
 * causes the receiver to switch back to either the minimized
 * or normal states.
 * <p>
 * Note: The result of intermixing calls to<code>setMaximized(true)</code>
 * and <code>setMinimized(true)</code> will vary by platform. Typically,
 * the behavior will match the platform user's expectations, but not
 * always. This should be avoided if possible.
 * </p>
 *
 * @param the new maximized state
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see #setMinimized
 */
public void setMaximized (boolean maximized) {
	checkWidget ();
    if (maximized ==
        ((OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MAXIMIZED) != 0))
        return;
	int flags = maximized ? OS.SWP_MAXIMIZE | OS.SWP_ACTIVATE : OS.SWP_RESTORE;
    OS.WinSetWindowPos (frameHandle, 0, 0, 0, 0, 0, flags);
}

/**
 * Sets the receiver's menu bar to the argument, which
 * may be null.
 *
 * @param menu the new menu bar
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_INVALID_ARGUMENT - if the menu has been disposed</li> 
 *    <li>ERROR_INVALID_PARENT - if the menu is not in the same widget tree</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setMenuBar (Menu menu) {
	checkWidget ();
	if (menuBar == menu) return;
	if (menu != null) {
		if (menu.isDisposed()) error(SWT.ERROR_INVALID_ARGUMENT);
		if ((menu.style & SWT.BAR) == 0) error (SWT.ERROR_MENU_NOT_BAR);
		if (menu.parent != this) error (SWT.ERROR_INVALID_PARENT);
	}	
        menuBar = menu;
        int hMenu = 0;
        if (menuBar != null) 
            hMenu = menuBar.handle;
        OS.WinSendMsg (frameHandle, OS.WM_UPDATEFRAME, OS.FCF_MENU, 0);
	destroyAcceleratorTable ();
}

/**
 * Sets the minimized stated of the receiver.
 * If the argument is <code>true</code> causes the receiver
 * to switch to the minimized state, and if the argument is
 * <code>false</code> and the receiver was previously minimized,
 * causes the receiver to switch back to either the maximized
 * or normal states.
 * <p>
 * Note: The result of intermixing calls to<code>setMaximized(true)</code>
 * and <code>setMinimized(true)</code> will vary by platform. Typically,
 * the behavior will match the platform user's expectations, but not
 * always. This should be avoided if possible.
 * </p>
 *
 * @param the new maximized state
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see #setMaximized
 */
public void setMinimized (boolean minimized) {
	checkWidget ();
    if (minimized == 
        ((OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE) & OS.WS_MINIMIZED) != 0))
        return;
	int flags = minimized ? OS.SWP_MINIMIZE : OS.SWP_RESTORE;
    OS.WinSetWindowPos (frameHandle, 0, 0, 0, 0, 0, flags);
}

void setParent () {
	Display display = getDisplay ();
	int hwndParent = parent.handle;
	display.lockActiveWindow = true;
	OS.WinSetParent (handle, hwndParent, false);
	if (!OS.WinIsWindowVisible (hwndParent)) {
		OS.WinShowWindow (handle, true);
	}
	display.lockActiveWindow = false;
}

public void setRedraw (boolean redraw) {
    checkWidget ();
    if (redraw) {
        if (--drawCount == 0) {
            OS.WinEnableWindowUpdate (frameHandle, true);
            OS.WinInvalidateRect (frameHandle, null, true);
        }
    } else {
        if (drawCount++ == 0) {
            OS.WinEnableWindowUpdate (frameHandle, false);
        }
    }
}

void setSavedFocus (Control control) {
	if (this == control) {
		savedFocus = null;
		return;
	}
	if (this != control.menuShell ()) return;
	savedFocus = control;
}

//@@TODO (lpino): Understand and complete
void setSystemMenu () {
    int hMenu = OS.WinWindowFromID(frameHandle, OS.FID_SYSMENU);
    if (hMenu == 0) return;
    int oldCount = OS.WinSendMsg(hMenu, OS.MM_QUERYITEMCOUNT, 0, 0);
    int itemID = OS.WinSendMsg(hMenu, OS.MM_ITEMIDFROMPOSITION, 0, 0);
    MENUITEM info = new MENUITEM();
    OS.WinSendMsg (hMenu, OS.MM_QUERYITEM,  OS.MPFROM2SHORT ((short)itemID, (short)OS.TRUE), info);
    int hSubMenu = info.hwndSubMenu;
	if ((style & SWT.RESIZE) == 0) {
            OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_SIZE, (short)OS.FALSE), 0);
	}
	if ((style & SWT.MIN) == 0) {
		OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_MINIMIZE , (short)OS.FALSE), 0);
	}
	if ((style & SWT.MAX) == 0) {
		OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_MAXIMIZE  , (short)OS.FALSE), 0);
	}
	if ((style & (SWT.MIN | SWT.MAX)) == 0) {
		OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_RESTORE  , (short)OS.FALSE), 0);
	}
	if ((style & SWT.CLOSE) == 0) {
		OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_CLOSE  , (short)OS.FALSE), 0);
	}

    int newCount = OS.WinSendMsg (hSubMenu, OS.MM_QUERYITEMCOUNT,  0, 0);
//    if ((style & SWT.CLOSE) == 0 || newCount != oldCount) {	
//		OS.WinSendMsg(hSubMenu, OS.MM_REMOVEITEM, OS.MPFROM2SHORT((short)OS.SC_TASKMANAGER  , (short)OS.FALSE), 0);
//		MENUITEMINFO info = new MENUITEMINFO ();
//		info.cbSize = MENUITEMINFO.sizeof;
//		info.fMask = OS.MIIM_ID;
//		int index = 0;
//		while (index < newCount) {
//			if (OS.GetMenuItemInfo (hMenu, index, true, info)) {
//				if (info.wID == OS.SC_CLOSE) break;
//			}
//			index++;
//		}
//		if (index != newCount) {
//			OS.DeleteMenu (hMenu, index - 1, OS.MF_BYPOSITION);
//			if ((style & SWT.CLOSE) == 0) {
//				OS.DeleteMenu (hMenu, OS.SC_CLOSE, OS.MF_BYCOMMAND);
//			}
//		}
//	}
}

/**
 * Returns the visibility flag of the frame controlled by setVisible.
 * The client window can retain its visible flag while the frame is hidden.
 */
public boolean getVisible () {
    checkWidget ();
    int bits = OS.WinQueryWindowULong (frameHandle, OS.QWL_STYLE);
    return (bits & OS.WS_VISIBLE) != 0;
}

/**
 * Sets the receiver's text, which is the string that the
 * window manager will typically display as the receiver's
 * <em>title</em>, to the argument, which may not be null. 
 *
 * @param text the new text
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the listener is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setText (String string) {
    checkWidget ();
    if (string == null) error (SWT.ERROR_NULL_ARGUMENT);
    /* Use the character encoding for the default locale */
    PSZ title = string.length() > 0 ? new PSZ (string) : EmptyTitle;
    OS.WinSetWindowText (frameHandle, title);
}

public void setVisible (boolean visible) {
    checkWidget ();
    if (OS.WinIsWindowVisible (frameHandle) == visible) return;
    if (visible) {
        /*
        * It is possible (but unlikely), that application
        * code could have disposed the widget in the show
        * event.  If this happens, just return.
        */
        sendEvent (SWT.Show);
        if (isDisposed ()) return;
//			OS.DrawMenuBar (handle);
//			OS.ShowWindow (handle, swFlags);
    }

    OS.WinShowWindow (frameHandle, visible);

    /*
    * As Windows (ShowWindow followed by UpdateWindow): the window is
    * painted now, not when the event loop gets to it. A dialog that is
    * opened and then left while the thread works (Saving workspace) shows
    * what is behind it for the parts that were not painted.
    */
    if (visible) OS.WinUpdateWindow (frameHandle);

    if (!visible) {
        /*
        * It is possible (but unlikely), that application
        * code could have disposed the widget in the show
        * event.  If this happens, just return.
        */
        sendEvent (SWT.Hide);
        if (isDisposed ()) return;
    }

//@@TODO (dmik): think do we need special handlng like below? 
//	checkWidget ();
//	if (visible == OS.IsWindowVisible (handle)) return;
//	if (visible) {
//		/*
//		* It is possible (but unlikely), that application
//		* code could have disposed the widget in the show
//		* event.  If this happens, just return.
//		*/
//		sendEvent (SWT.Show);
//		if (isDisposed ()) return;
//		if (OS.IsHPC) OS.CommandBar_DrawMenuBar (hwndCB, 0);
//		if (OS.IsWinCE) {
//			OS.ShowWindow (handle, OS.SW_SHOW);
//		} else {
//			OS.DrawMenuBar (handle);
//			OS.ShowWindow (handle, swFlags);
//		}
//		OS.UpdateWindow (handle);
//	} else {
//		if (!OS.IsWinCE) {
//			if (OS.IsIconic (handle)) {
//				swFlags = OS.SW_SHOWMINNOACTIVE;
//			} else {
//				if (OS.IsZoomed (handle)) {
//					swFlags = OS.SW_SHOWMAXIMIZED;
//				} else {
//					if (handle == OS.GetActiveWindow ()) {
//						swFlags = OS.SW_RESTORE;
//					} else {
//						swFlags = OS.SW_SHOWNOACTIVATE;
//					}
//				}
//			}
//		}
//		OS.ShowWindow (handle, OS.SW_HIDE);
//		sendEvent (SWT.Hide);
//	}
}

boolean translateAccelerator (QMSG qmsg) {
	if (!isEnabled () || !isActive ()) return false;
	if (menuBar != null && !menuBar.isEnabled ()) return false;
	if (hAccel == -1) createAcceleratorTable ();
	if (hAccel == 0) return false;
	int hab = getDisplay ().hab;
	if (OS.WinTranslateAccel (hab, handle, hAccel, qmsg)) return true;
	if ((qmsg.mp1 & (OS.KC_CTRL | OS.KC_ALT)) == 0 || (qmsg.mp1 & OS.KC_KEYUP) != 0) return false;
	// PM compares character accelerators by case, while SWT uses the
	// same letter for the shortcut with Ctrl or Alt held down.
	int key = qmsg.mp2 & 0xFFFF;
	int alternate;
	if ('a' <= key && key <= 'z') {
		alternate = key - 'a' + 'A';
	} else if ('A' <= key && key <= 'Z') {
		alternate = key - 'A' + 'a';
	} else {
		return false;
	}
	int original = qmsg.mp2;
	qmsg.mp2 = (original & 0xFFFF0000) | alternate;
	if (OS.WinTranslateAccel (hab, handle, hAccel, qmsg)) return true;
	qmsg.mp2 = original;
	return false;
    
}

boolean traverseItem (boolean next) {
	return false;
}

boolean traverseReturn () {
	if (defaultButton == null || defaultButton.isDisposed ()) return false;
	if (!defaultButton.isVisible () || !defaultButton.isEnabled ()) return false;
	defaultButton.click ();
	return true;
}

int windowProc (int msg, int mp1, int mp2) {
    switch (msg) {
        case OS.WM_USER:
        case OS.WM_USER+1:
            if (hAccel == -1) createAcceleratorTable ();
            return msg == OS.WM_USER ? nAccel : hAccel;
    }
    return super.windowProc (msg, mp1, mp2);
}

//@@TODO (dmik): later
//int widgetExtStyle () {
//	int bits = 0;
//	if ((style & SWT.NO_TRIM) != 0) return bits;
//	if (OS.IsPPC) {
//		if ((style & SWT.CLOSE) != 0) bits |= OS.WS_EX_CAPTIONOKBTN;
//	}
//	if ((style & SWT.TOOL) != 0) bits |= OS.WS_EX_TOOLWINDOW;
//	if ((style & SWT.RESIZE) != 0) return bits;
//	if ((style & SWT.BORDER) != 0) bits |= OS.WS_EX_DLGMODALFRAME;
//	return bits;
//}

int widgetFrameFlags () {
    /*
     *  frame styles for OS/2:
     *  FCF_TITLEBAR - can be alone
     *  FCF_SYSMENU - can be alone
     *  FCF_SYSMENU | FCF_MINBUTTON - assumes FCF_CLOSEBUTTON
     *  FCF_SYSMENU | FCF_MAXBUTTON - assumes FCF_CLOSEBUTTON
     *  FCF_CLOSEBUTTON -- cannot be used alone, only with FCF_SYSMENU
     */
    int bits = 0;
    /* Set the title bits */
    if ((style & SWT.NO_TRIM) != 0) return bits;
    if ((style & SWT.TITLE) != 0) bits |= OS.FCF_TITLEBAR;
    
    /* Set the min and max button bits */
    if ((style & SWT.MIN) != 0) bits |= OS.FCF_MINBUTTON;
    if ((style & SWT.MAX) != 0) bits |= OS.FCF_MAXBUTTON;

    /* Set the system menu and close box bits */
    if ((style & SWT.CLOSE) != 0) bits |= OS.FCF_SYSMENU | OS.FCF_CLOSEBUTTON;

    return bits;
}

int widgetFrameStyle () {
    int bits = super.widgetStyle ();
    bits &= ~(OS.WS_VISIBLE | OS.WS_TABSTOP);

    /* Set the no-trim bits */
    bits &= ~OS.FS_BORDER;
    if ((style & SWT.NO_TRIM) != 0) return bits;

    /* Set the resize, dialog border or border bits */
    if ((style & SWT.RESIZE) != 0) {
        bits |= OS.FS_SIZEBORDER;	
    } else {
        if ((style & SWT.BORDER) == 0) bits |= OS.FS_BORDER;
        else bits |= OS.FS_DLGBORDER;
    }

    /*
     * Disable the default annoying secondary window behavior and set the
     * clipping of children to avoid the titlebar flicker when the frame
     * is resized. Also disable the byte alignment when moving.
     */
    return bits | OS.FS_NOMOVEWITHOWNER | /*OS.WS_CLIPCHILDREN |*/ OS.FS_NOBYTEALIGN;
    /*
     *  OS_WS_CLIPCHILDREN above is intentionally commented since it is now
     *  always set to 1 in Composite.widgetStyle().
     */
}

PSZ windowFrameClass () {
    return FrameClass;
}

int windowFrameProc () {
    return FrameProc;
}

int windowFrameProc (int msg, int mp1, int mp2) {
    MRESULT result = null;
    switch (msg) {
        case OS.WM_ACTIVATE: result = FRAME_WM_ACTIVATE (mp1, mp2); break;
//	case OS.WM_CLOSE: result = FRAME_WM_CLOSE (mp1, mp2); break;
        case OS.WM_ADJUSTWINDOWPOS: result = FRAME_WM_ADJUSTWINDOWPOS (mp1, mp2); break;
        case OS.WM_REALIZEPALETTE: result = FRAME_WM_REALIZEPALETTE (mp1, mp2); break;
        case OS.WM_WINDOWPOSCHANGED: result = FRAME_WM_WINDOWPOSCHANGED (mp1, mp2); break;
        case OS.WM_CHAR: result = FRAME_WM_CHAR (mp1, mp2); break;
//	case OS.WM_ERASEBACKGROUND: result = FRAME_WM_ERASEBACKGROUND (mp1, mp2); break;
 	case OS.WM_INITMENU: result = FRAME_WM_INITMENU (mp1, mp2); break;
   }
    
    if (result != null) return result.value;
    return callWindowFrameProc (msg, mp1, mp2);
}

int callWindowFrameProc (int msg, int mp1, int mp2) {
    if (frameHandle == 0) return 0;
    return OS.WinCallWindowProc (FrameProc, frameHandle, msg, mp1, mp2);
}

void subclass () {
    super.subclass ();
    int oldProc = windowFrameProc ();
    int newProc = getDisplay ().windowFrameProc;
    if (oldProc == newProc) return;
    OS.WinSetWindowPtr (frameHandle, OS.QWP_PFNWP, newProc);
}

void unsubclass () {
    int newProc = windowFrameProc ();
    int oldProc = getDisplay ().windowFrameProc;
    if (oldProc == newProc) return;
    OS.WinSetWindowPtr (frameHandle, OS.QWP_PFNWP, newProc);
    super.unsubclass();
}

void register () {
    super.register ();
    WidgetTable.put (frameHandle, this);
}

void deregister () {
    WidgetTable.remove (frameHandle);
    super.deregister ();
}

MRESULT FRAME_WM_ACTIVATE (int mp1, int mp2) {
	int result = callWindowFrameProc (OS.WM_ACTIVATE, mp1, mp2);
	if ((OS.SHORT1FROMMP (mp1)) == 0) {
		/*
		* It is possible (but unlikely), that application
		* code could have disposed the widget in the deactivate
		* event.  If this happens, end the processing of the
		* Windows message by returning zero as the result of
		* the window proc.
		*/
		Shell shell = getShell ();
		shell.setActiveControl (null);
		if (isDisposed ()) return MRESULT.ZERO;
		sendEvent (SWT.Deactivate);
		if (isDisposed ()) return MRESULT.ZERO;
		saveFocus ();
	} else {
		/*
		* It is possible (but unlikely), that application
		* code could have disposed the widget in the activate
		* event.  If this happens, end the processing of the
		* Windows message by returning zero as the result of
		* the window proc.
		*/
		sendEvent (SWT.Activate);
		if (isDisposed ()) return MRESULT.ZERO;
		if(restoreFocus ()) return MRESULT.ZERO;;
	}
	return null;
}

MRESULT FRAME_WM_ADJUSTWINDOWPOS (int mp1, int mp2) {
    SWP swp = new SWP ();
    OS.objcpy (swp, mp1);
    if ((swp.fl & OS.SWP_MINIMIZE) != 0) {
		sendEvent (SWT.Iconify);
		// widget could be disposed at this point
	} else if ((swp.fl & OS.SWP_RESTORE) != 0 && getMinimized ()) {
        sendEvent (SWT.Deiconify);
        // widget could be disposed at this point
    }
	return null;
}

MRESULT FRAME_WM_CHAR (int mp1, int mp2) {
//@@TODO (dmik): debug, remove    
boolean keyUp = (OS.SHORT1FROMMP (mp1) & OS.KC_KEYUP) != 0;
//System.out.println("FRAME_WM_CHAR ("+this+"): keyup="+keyUp);
    /*
     *  Wedon't pass WM_CHAR to the WC_FRAME window procedure to disable
     *  the handling of TAB, arrows etc. by the system, otherwise it leads to
     *  loosing the focus because our frame window doesn't act like a standard
     *  OS/2 dialog window.
     */
    return MRESULT.ZERO;
}

MRESULT FRAME_WM_REALIZEPALETTE (int mp1, int mp2) {
    return null;
}

MRESULT FRAME_WM_WINDOWPOSCHANGED (int mp1, int mp2) {
    /*
     *  Feature in OS/2. WC_FRAME always receives this message with the
     *  SWP_NOADJUST flag is set, so send it SWT.Move event anyway (as opposed to
     *  Control.WM_WINDOWPOSCHANGED() logic). We cannot do this in responce to
     *  WM_MOVE because it is sent by OS/2 in the context of the original
     *  (bottom-based) coordinate space where, for example, resizing the bottom
     *  edge of the window also means it is being moved, but it is not the case
     *  in the context of top-based coordinate space. WM_SIZE is never sent
     *  from here since it is useless (the client window handles WM_SIZE and does
     *  the necessary work such as doing layout).
     */
    int result = callWindowFrameProc (OS.WM_WINDOWPOSCHANGED, mp1, mp2);
    SWP swpNew = new SWP ();
    OS.objcpy (swpNew, mp1);
    SWP swpOld = new SWP ();
    OS.objcpy (swpOld, (mp1 + SWP.sizeof));
    if ((swpNew.x != swpOld.x) || (swpNew.y + swpNew.cy != swpOld.y + swpOld.cy)) {
        sendEvent (SWT.Move);
        // widget could be disposed at this point
    }
    return new MRESULT (result);
}

MRESULT WM_CLOSE (int mp1, int mp2) {
    MRESULT result = super.WM_CLOSE (mp1, mp2);
    if (result != null) return result;
    Event event = new Event ();
    sendEvent (SWT.Close, event);
    // the widget could be disposed at this point
    if (event.doit && !isDisposed ()) dispose ();
    return MRESULT.ZERO;
}

// // MRESULT WM_ERASEBACKGROUND (int mp1, int mp2) {
// // //@@TODO (lpino): Remove debug
    // // System.out.println("Decorations::WM_ERASEBACKGROUND -> HANDLE = " + Integer.toHexString(handle));
    // // if ((state & CANVAS) != 0) {
        // // return super.WM_ERASEBACKGROUND (mp1, mp2);
    // // }
    // // RECTL rcl = new RECTL();
    // // OS.objcpy (rcl, mp2);
    // // drawBackground (mp1, rcl);
    // // return MRESULT.FALSE;
// // }
// // 
 MRESULT FRAME_WM_INITMENU (int mp1, int mp2) {
	 return MRESULT.FALSE;
}
MRESULT WM_SETFOCUS (int mp1, int mp2) {
//	System.out.println("Decorations::WM_SETFOCUS -> HANDLE = " + Integer.toHexString(handle));
    MRESULT result  = super.WM_SETFOCUS (mp1, mp2);
    boolean gotFocus = OS.SHORT1FROMMP (mp2) > 0;
    if (gotFocus) {
        restoreFocus();
    } else {
        saveFocus ();
    }
	return result;
}

//@@TODO (dmik): later
//LRESULT WM_NCACTIVATE (int wParam, int lParam) {
//	LRESULT result  = super.WM_NCACTIVATE (wParam, lParam);
//	if (result != null) return result;
//	if (wParam == 0) {
//		Display display = getDisplay ();
//		if (display.lockActiveWindow) return LRESULT.ZERO;
//	}
//	return result;
//}

}
