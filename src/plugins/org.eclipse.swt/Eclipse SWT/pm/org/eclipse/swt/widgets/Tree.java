package org.eclipse.swt.widgets;

/*
 * OS/2 version.
 * Copyright (c) 2002, 2026 EclipseOS2 Team.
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
 * Instances of this class provide a selectable user interface object
 * that displays a hierarchy of items and issue notificiation when an
 * item in the hierarchy is selected.
 * <p>
 * The item children that may be added to instances of this class
 * must be of type <code>TreeItem</code>.
 * </p><p>
 * Note that although this class is a subclass of <code>Composite</code>,
 * it does not make sense to add <code>Control</code> children to it,
 * or set a layout on it.
 * </p><p>
 * <dl>
 * <dt><b>Styles:</b></dt>
 * <dd>SINGLE, MULTI, CHECK</dd>
 * <dt><b>Events:</b></dt>
 * <dd>Selection, DefaultSelection, Collapse, Expand</dd>
 * </dl>
 * <p>
 * Note: Only one of the styles SINGLE and MULTI may be specified.
 * </p><p>
 * IMPORTANT: This class is <em>not</em> intended to be subclassed.
 * </p>
 * <p>
 * OS/2 note: this is the container control of PM in its tree view. The items
 * are records of the container, which lives in native memory: they are handled
 * through their addresses (see <code>peek()</code> and <code>poke()</code>),
 * and the texts are allocated apart because the container keeps pointers to
 * them. In its tree view the container always has one selected record and
 * no more, so the selection is kept by the tree, which draws the texts of the
 * records (owner draw): the record of the container is the cursor. With the
 * keyboard the cursor moves and selects one item (Shift and Ctrl do not extend
 * the selection). The check boxes of SWT.CHECK are drawn by the tree before
 * the text, after the image. See difference 013 in the project notes.
 * </p>
 */
public class Tree extends Composite {
	ItemSlots items;
	/* Programmatic changes must not send the events of the user's ones */
	boolean ignoreSelect, ignoreExpand;
	/*
	* The selection is kept by the tree, in the items, and drawn by it: the tree view of the
	* container always has one selected record, which cannot be deselected, and selects one at
	* a time (difference 013). The record that the container selects is only the cursor (the
	* focused item of Windows); its notifications for it are told apart from those of the
	* keyboard by remembering the record that the mouse went down on.
	*/
	int cursorHandle;
	/* Where a range that is selected with Shift starts */
	TreeItem anchor;
	/*
	* SWT.CHECK: the text of a record starts with spaces, so that the container leaves room for
	* the check box and a gap; the tree draws the box there and the text after it. The width of
	* a space of the font of the container is not known to the tree (a GC measures another font):
	* a space of the default font is about 2 pixels (2026-11-13), and there are enough for spaces
	* of a pixel and a half; the room left is at the end of the text.
	*/
	static final String CHECK_PREFIX = "            ";
	/* A click on a check box is going on: the container gets none of its messages (see windowProc()) */
	boolean checkClick;
	static final int CHECK_GAP = 4;
	int cnrInfoPtr;
	int textOffsetWithoutImage;

	static final int TreeProc;
	static final PSZ TreeClass =  PSZ.getAtom (OS.WC_CONTAINER);
	static {
		CLASSINFO pclsiClassInfo = new CLASSINFO ();
		OS.WinQueryClassInfo (OS.NULLHANDLE, TreeClass, pclsiClassInfo);
		TreeProc = pclsiClassInfo.pfnWindowProc;
	}

	/*
	* Offsets in a RECORDCORE of the container. The extra bytes asked for
	* with CM_ALLOCRECORD follow it: they hold the id of the TreeItem.
	*/
	static final int REC_FLAGS = 4;
	static final int REC_PSZICON = 20;
	static final int REC_HBMBITMAP = 32;
	static final int REC_PSZTEXT = 44;
	static final int REC_PSZNAME = 48;
	static final int REC_PSZTREE = 52;
	static final int REC_SIZE = 56;

	static final int DEFAULT_WIDTH = 64;
	static final int DEFAULT_HEIGHT = 64;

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
 * </ul>
 *
 * @see SWT#SINGLE
 * @see SWT#MULTI
 * @see SWT#CHECK
 * @see Widget#checkSubclass
 * @see Widget#getStyle
 */
public Tree (Composite parent, int style) {
	super (parent, checkStyle (style));
}

/*
 * Memory of the process, for the records and the strings of the container.
 */
static int peek (int address) {
	byte [] bytes = new byte [4];
	OS.objcpy (bytes, address);
	return (bytes [0] & 0xFF) | ((bytes [1] & 0xFF) << 8) | ((bytes [2] & 0xFF) << 16) | ((bytes [3] & 0xFF) << 24);
}

static void poke (int address, int value) {
	byte [] bytes = {(byte) value, (byte) (value >> 8), (byte) (value >> 16), (byte) (value >> 24)};
	OS.objcpy (address, bytes);
}

static int allocate (int size) {
	int block = OS.malloc (size);
	if (block == 0) SWT.error (SWT.ERROR_NO_HANDLES);
	OS.memset (block, 0, size);
	return block;
}

/*
 * String.getBytes() takes about 9 ms for each call in the Java 1.3.1 of OS/2 (it
 * looks the converter up again): ASCII, which is nearly all of it, is converted here.
 */
static byte [] bytesOf (String string) {
	byte [] bytes = new byte [string.length ()];
	for (int i=0; i<bytes.length; i++) {
		char c = string.charAt (i);
		if (c >= 0x80) return string.getBytes ();
		bytes [i] = (byte) c;
	}
	return bytes;
}

static int allocateString (String string) {
	byte [] bytes = bytesOf (string);
	int block = allocate (bytes.length + 1);
	if (bytes.length > 0) OS.objcpy (block, bytes);
	return block;
}

int send (int msg, int mp1, int mp2) {
	return OS.WinSendMsg (handle, msg, mp1, mp2);
}

/*
 * Records of the container: first child, next sibling and parent of a record
 * (0 stands for the root level), and the TreeItem that owns a record.
 */
int query (int hRecord, int flag) {
	int result = send (OS.CM_QUERYRECORD, hRecord, OS.MPFROM2SHORT ((short) flag, (short) OS.CMA_ITEMORDER));
	return result == -1 ? 0 : result;
}

/* The records have to be placed again at the next paint (the size changed) */
boolean repositionPending;

int firstChild (int hParent) {
	return hParent == 0 ? query (0, OS.CMA_FIRST) : query (hParent, OS.CMA_FIRSTCHILD);
}

TreeItem itemOf (int hRecord) {
	if (hRecord == 0 || hRecord == -1 || items == null) return null;
	int id = peek (hRecord + REC_SIZE);
	TreeItem item = (TreeItem) items.get (id);
	return item != null && item.handle == hRecord ? item : null;
}

TreeItem [] childrenOf (int hParent) {
	int count = 0;
	for (int h = firstChild (hParent); h != 0; h = query (h, OS.CMA_NEXT)) count++;
	TreeItem [] result = new TreeItem [count];
	int index = 0;
	for (int h = firstChild (hParent); h != 0 && index < count; h = query (h, OS.CMA_NEXT)) {
		result [index++] = itemOf (h);
	}
	return result;
}

/*
 * The record after which a new item with the given index goes.
 */
int insertionPoint (int hParent, int index) {
	if (index == 0) return OS.CMA_FIRST;
	int h = firstChild (hParent);
	for (int i = 1; h != 0 && i < index; i++) h = query (h, OS.CMA_NEXT);
	if (h == 0) error (SWT.ERROR_INVALID_RANGE);
	return h;
}

void invalidateRecord (int hRecord, int flags) {
	int array = allocate (4);
	poke (array, hRecord);
	send (OS.CM_INVALIDATERECORD, array, OS.MPFROM2SHORT ((short) 1, (short) flags));
	OS.free (array);
}

/**
 * Adds the listener to the collection of listeners who will
 * be notified when the receiver's selection changes, by sending
 * it one of the messages defined in the <code>SelectionListener</code>
 * interface.
 * <p>
 * When <code>widgetSelected</code> is called, the item field of the event object is valid.
 * <code>widgetDefaultSelected</code> is called when an item is double-clicked.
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
public void addSelectionListener(SelectionListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	TypedListener typedListener = new TypedListener (listener);
	addListener (SWT.Selection, typedListener);
	addListener (SWT.DefaultSelection, typedListener);
}

/**
 * Adds the listener to the collection of listeners who will
 * be notified when an item in the receiver is expanded or collapsed
 * by sending it one of the messages defined in the <code>TreeListener</code>
 * interface.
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
 * @see TreeListener
 * @see #removeTreeListener
 */
public void addTreeListener(TreeListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	TypedListener typedListener = new TypedListener (listener);
	addListener (SWT.Expand, typedListener);
	addListener (SWT.Collapse, typedListener);
}

int callWindowProc (int msg, int mp1, int mp2) {
	if (handle == 0) return 0;
	return OS.WinCallWindowProc (TreeProc, handle, msg, mp1, mp2);
}

static int checkStyle (int style) {
	/*
	* Feature in Windows.  Even when WS_HSCROLL or
	* WS_VSCROLL is not specified, Windows creates
	* trees with scroll bars.  The fix is to set
	* H_SCROLL and V_SCROLL.
	*
	* NOTE: This code appears on all platforms so that
	* applications have consistent scroll bar behavior.
	*/
	style |= SWT.H_SCROLL | SWT.V_SCROLL;
	return checkBits (style, SWT.SINGLE, SWT.MULTI, 0, 0, 0, 0);
}

protected void checkSubclass () {
	if (!isValidSubclass ()) error (SWT.ERROR_INVALID_SUBCLASS);
}

public Point computeSize (int wHint, int hHint, boolean changed) {
	checkWidget ();
	int width = DEFAULT_WIDTH, height = DEFAULT_HEIGHT;
	if (wHint != SWT.DEFAULT) width = wHint;
	if (hHint != SWT.DEFAULT) height = hHint;
	Rectangle trim = computeTrim (0, 0, width, height);
	return new Point (trim.width, trim.height);
}

void createHandle () {
	super.createHandle ();
	state &= ~CANVAS;

	/*
	* The tree view of the container, with the lines and the mini icons. Without
	* CA_DRAWBITMAP it draws icons only, and the images are bitmaps; the icon
	* cell is 32x32 by default, 16x16 makes the rows as high as the text.
	*/
	/*
	* The container keeps the pointer to the structure of CM_SETCNRINFO, it does
	* not copy it: it must live as long as the container does (freeing it, or
	* passing a structure of the stack, made the records of a container that was
	* resized be placed wrongly). It is built in memory of the process.
	*/
	cnrInfoPtr = allocate (92);
	poke (cnrInfoPtr, 92);
	poke (cnrInfoPtr + 20, OS.CV_TREE | OS.CV_ICON | OS.CV_MINI | OS.CA_TREELINE | OS.CA_DRAWBITMAP | OS.CA_OWNERDRAW);
	poke (cnrInfoPtr + 40, 16);
	poke (cnrInfoPtr + 44, 16);
	send (OS.CM_SETCNRINFO, cnrInfoPtr, OS.CMA_FLWINDOWATTR | OS.CMA_SLBITMAPORICON);
}

void createItem (TreeItem item, int hParent, int hInsertAfter) {
	item.foreground = item.background = -1;
	int insert = allocate (24);
	int id = -1, hItem = 0;
	boolean inserted = false;
	boolean oldIgnore = ignoreSelect;
	try {
		id = items.reserve ();
		/* The record, with the id of the item in its extra bytes, and its (empty) text */
		hItem = send (OS.CM_ALLOCRECORD, 4, 1);
		if (hItem == 0 || hItem == -1) error (SWT.ERROR_NO_HANDLES);
		poke (hItem + REC_SIZE, id);
		item.handle = hItem;
		item.setRecordText (hItem, "");

		/* RECORDINSERT: cb, pRecordOrder, pRecordParent, fInvalidateRecord, zOrder, cRecordsInsert */
		poke (insert, 24);
		poke (insert + 4, hInsertAfter);
		poke (insert + 8, hParent);
		poke (insert + 12, OS.TRUE);
		poke (insert + 16, OS.CMA_TOP);
		poke (insert + 20, 1);
		/*
		* The container selects the first record that is inserted in it, and
		* tells so: it is the cursor, the tree has no selection (see the fields).
		*/
		ignoreSelect = true;
		inserted = send (OS.CM_INSERTRECORD, hItem, insert) > 0;
		if (!inserted) error (SWT.ERROR_ITEM_NOT_ADDED);
		items.set (id, item);
		if ((peek (hItem + REC_FLAGS) & OS.CRA_SELECTED) != 0) cursorHandle = hItem;
	} finally {
		ignoreSelect = oldIgnore;
		if (!inserted && id != -1) {
			items.release (id);
			if (hItem != 0 && hItem != -1) {
				/* Reuse the insert buffer as the array of record pointers. */
				poke (insert, hItem);
				send (OS.CM_FREERECORD, insert, 1);
			}
			item.freeText ();
			item.handle = 0;
		}
		OS.free (insert);
	}
}

void createWidget () {
	super.createWidget ();
	items = new ItemSlots ();
}

int defaultBackground () {
	return OS.WinQuerySysColor (super.handle, OS.SYSCLR_WINDOW, 0);
}

/*
 * Removes the record of an item (its children first) from the container.
 */
void destroyItem (TreeItem item) {
	if (item.handle == 0) return;
	TreeItem [] children = childrenOf (item.handle);
	for (int i=0; i<children.length; i++) {
		if (children [i] != null && !children [i].isDisposed ()) children [i].dispose ();
	}
	int id = peek (item.handle + REC_SIZE);
	int array = allocate (4);
	poke (array, item.handle);
	send (OS.CM_REMOVERECORD, array, OS.MPFROM2SHORT ((short) 1, (short) (OS.CMA_FREE | OS.CMA_INVALIDATE)));
	OS.free (array);
	if (items.get (id) == item) items.release (id);
	if (cursorHandle == item.handle) cursorHandle = 0;
	if (anchor == item) anchor = null;
}

/**
 * Deselects all selected items in the receiver.
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void deselectAll () {
	checkWidget ();
	setSelected (getSelection (), false);
}

/**
 * Returns the item at the given point in the receiver
 * or null if no such item exists. The point is in the
 * coordinate system of the receiver.
 *
 * @param point the point used to locate the item
 * @return the item at the given point
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the point is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public TreeItem getItem (Point point) {
	checkWidget ();
	if (point == null) error (SWT.ERROR_NULL_ARGUMENT);
	TreeItem [] all = visibleItems ();
	for (int i=0; i<all.length; i++) {
		if (all [i].getRowBounds ().contains (point)) return all [i];
	}
	return null;
}

/**
 * Returns the number of items contained in the receiver
 * that are direct item children of the receiver.
 *
 * @return the number of items
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public int getItemCount () {
	checkWidget ();
	int count = 0;
	for (int h = firstChild (0); h != 0; h = query (h, OS.CMA_NEXT)) count++;
	return count;
}

/**
 * Returns the height of the area which would be used to
 * display <em>one</em> of the items in the tree.
 *
 * @return the height of one item
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public int getItemHeight () {
	checkWidget ();
	TreeItem [] roots = getItems ();
	if (roots.length > 0) {
		int height = roots [0].getBounds ().height;
		if (height > 0) return height;
	}
	/* Nothing to measure: the height of the font, plus the space between rows */
	return getFont ().getFontData () [0].getHeight () + 6;
}

/**
 * Returns a (possibly empty) array of items contained in the
 * receiver that are direct item children of the receiver.  These
 * are the roots of the tree.
 * <p>
 * Note: This is not the actual structure used by the receiver
 * to maintain its list of items, so modifying the array will
 * not affect the receiver.
 * </p>
 *
 * @return the items
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public TreeItem [] getItems () {
	checkWidget ();
	return childrenOf (0);
}

/**
 * Returns the receiver's parent item, which must be a
 * <code>TreeItem</code> or null when the receiver is a
 * root.
 *
 * @return the receiver's parent item
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public TreeItem getParentItem () {
	checkWidget ();
	return null;
}

/**
 * Returns an array of <code>TreeItem</code>s that are currently
 * selected in the receiver. An empty array indicates that no
 * items are selected.
 * <p>
 * Note: This is not the actual structure used by the receiver
 * to maintain its selection, so modifying the array will
 * not affect the receiver.
 * </p>
 * @return an array representing the selection
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public TreeItem [] getSelection () {
	checkWidget ();
	java.util.Vector result = new java.util.Vector ();
	collectSelected (0, result);
	TreeItem [] array = new TreeItem [result.size ()];
	result.copyInto (array);
	return array;
}

/**
 * Returns the first item in the current vertical viewport, including a
 * partially visible item. Returns null if no item is visible.
 *
 * @return the item at the top of the receiver
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 * @see #setTopItem(TreeItem)
 * @since 2.1
 */
public TreeItem getTopItem () {
	checkWidget ();
	if (firstChild (0) == 0) return null;
	/* QUERYRECFROMRECT: cb, RECTL, fsSearch (PMSTDDLG.H). */
	int queryRect = allocate (24);
	try {
		int rect = queryRect + 4;
		if (!queryViewport (rect)) return null;
		poke (queryRect, 24);
		/*
		 * Include rows whose label and icon are hidden by horizontal scrolling.
		 * Leave room for PM to compute a signed width for the search rectangle.
		 */
		poke (rect, Integer.MIN_VALUE / 2);
		poke (rect + 8, Integer.MAX_VALUE / 2);
		poke (queryRect + 20, OS.CMA_PARTIAL);
		return itemOf (send (OS.CM_QUERYRECORDFROMRECT, OS.CMA_FIRST, queryRect));
	} finally {
		OS.free (queryRect);
	}
}

boolean queryViewport (int rect) {
	return send (OS.CM_QUERYVIEWPORTRECT, rect, OS.CMA_WINDOW) != 0 &&
		peek (rect + 12) > peek (rect + 4);
}

/* The selected items under a record, in the order of the tree */
void collectSelected (int hParent, java.util.Vector result) {
	for (int h = firstChild (hParent); h != 0; h = query (h, OS.CMA_NEXT)) {
		TreeItem item = itemOf (h);
		if (item == null) continue;
		if (item.selected) result.addElement (item);
		collectSelected (h, result);
	}
}

/*
 * Selects or deselects items and paints them again: the text of a record is drawn
 * by the tree (see wmDrawChild()).
 */
void setSelected (TreeItem [] items, boolean selected) {
	TreeItem [] changed = new TreeItem [items.length];
	int count = 0;
	for (int i=0; i<items.length; i++) {
		if (items [i].selected != selected) {
			items [i].selected = selected;
			changed [count++] = items [i];
		}
	}
	if (count == 0 || handle == 0) return;
	/* Many records are painted again at once */
	if (count > 8) {
		OS.WinInvalidateRect (handle, null, true);
		return;
	}
	for (int i=0; i<count; i++) invalidateRecord (changed [i].handle, OS.CMA_NOREPOSITION);
}

/**
 * Returns the number of selected items contained in the receiver.
 *
 * @return the number of selected items
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public int getSelectionCount () {
	checkWidget ();
	return getSelection ().length;
}

void releaseWidget () {
	for (int i=0; i<items.limit (); i++) {
		TreeItem item = (TreeItem) items.get (i);
		if (item != null && !item.isDisposed ()) {
			item.releaseWidget ();
			item.releaseHandle ();
		}
	}
	items = null;
	if (cnrInfoPtr != 0) OS.free (cnrInfoPtr);
	cnrInfoPtr = 0;
	super.releaseWidget ();
}

/**
 * Removes all of the items from the receiver.
 * <p>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void removeAll () {
	checkWidget ();
	/* No records at all, and the container frees the ones it allocated */
	send (OS.CM_REMOVERECORD, 0, OS.MPFROM2SHORT ((short) 0, (short) (OS.CMA_FREE | OS.CMA_INVALIDATE)));
	for (int i=0; i<items.limit (); i++) {
		TreeItem item = (TreeItem) items.get (i);
		if (item != null && !item.isDisposed ()) {
			item.releaseWidget ();
			item.releaseHandle ();
		}
	}
	items = new ItemSlots ();
	cursorHandle = 0;
	anchor = null;
}

/**
 * Removes the listener from the collection of listeners who will
 * be notified when the receiver's selection changes.
 *
 * @param listener the listener which should no longer be notified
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
public void removeSelectionListener (SelectionListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	if (eventTable == null) return;
	eventTable.unhook (SWT.Selection, listener);
	eventTable.unhook (SWT.DefaultSelection, listener);
}

/**
 * Removes the listener from the collection of listeners who will
 * be notified when items in the receiver are expanded or collapsed.
 *
 * @param listener the listener which should no longer be notified
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the listener is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see TreeListener
 * @see #addTreeListener
 */
public void removeTreeListener(TreeListener listener) {
	checkWidget ();
	if (listener == null) error (SWT.ERROR_NULL_ARGUMENT);
	if (eventTable == null) return;
	eventTable.unhook (SWT.Expand, listener);
	eventTable.unhook (SWT.Collapse, listener);
}

/**
 * Selects all the items in the receiver.
 * <p>
 * If the receiver is single-select, do nothing.
 * </p>
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void selectAll () {
	checkWidget ();
	if ((style & SWT.SINGLE) != 0) return;
	int count = 0;
	for (int i=0; i<items.limit (); i++) if (items.get (i) != null) count++;
	TreeItem [] all = new TreeItem [count];
	for (int i=0, j=0; i<items.limit (); i++) {
		TreeItem item = (TreeItem) items.get (i);
		if (item != null) all [j++] = item;
	}
	setSelected (all, true);
}

/**
 * Display a mark indicating the point at which an item will be inserted.
 * The drop insert item has a visual hint to show where a dragged item
 * will be inserted when dropped on the tree.
 * <p>
 * OS/2 note: it does nothing, the container has no insert mark.
 * </p>
 *
 * @param item the insert item.  Null will clear the insertion mark.
 * @param before true places the insert mark above 'item'. false places the insert mark below 'item'.
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_INVALID_ARGUMENT - if the item has been disposed</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setInsertMark (TreeItem item, boolean before) {
	checkWidget ();
	if (item != null && item.isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
}

/**
 * Sets the receiver's selection to be the given array of items.
 * The current selected is first cleared, then the new items are selected.
 *
 * @param items the array of items
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the array of items is null</li>
 *    <li>ERROR_INVALID_ARGUMENT - if one of the items has been disposed</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setSelection (TreeItem [] items) {
	checkWidget ();
	if (items == null) error (SWT.ERROR_NULL_ARGUMENT);
	for (int i=0; i<items.length; i++) {
		if (items [i] == null || items [i].isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
	}
	int count = (style & SWT.SINGLE) != 0 ? Math.min (items.length, 1) : items.length;
	TreeItem [] selection = new TreeItem [count];
	System.arraycopy (items, 0, selection, 0, count);
	deselectAll ();
	setSelected (selection, true);
	if (count == 0) return;
	/* The first one is shown and gets the cursor (the container does not select a record that is not shown) */
	showItem (selection [0]);
	setCursor (selection [0]);
	anchor = selection [0];
}

/**
 * Scrolls the item to the top of the receiver as far as the scrollbar allows.
 *
 * @param item the item to show at the top
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the item is null</li>
 *    <li>ERROR_INVALID_ARGUMENT - if the item has been disposed</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 * @see #getTopItem()
 * @since 2.1
 */
public void setTopItem (TreeItem item) {
	checkWidget ();
	if (item == null) error (SWT.ERROR_NULL_ARGUMENT);
	if (item.isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
	if (item.parent != this) return;

	expandAncestors (item);
	Rectangle row = item.getRowBounds ();
	if (row.height == 0) return;
	int rect = allocate (16);
	try {
		if (!queryViewport (rect)) return;
		int delta = row.y - (getHeight () - peek (rect + 12));
		if (delta != 0) send (OS.CM_SCROLLWINDOW, OS.CMA_VERTICAL, delta);
	} finally {
		OS.free (rect);
	}
}

void expandAncestors (TreeItem item) {
	TreeItem parentItem = item.getParentItem ();
	if (parentItem == null) return;
	expandAncestors (parentItem);
	if (!parentItem.getExpanded ()) parentItem.setExpanded (true);
}

/* Moves the cursor of the container (its selected record) without reporting it */
void setCursor (TreeItem item) {
	boolean oldIgnore = ignoreSelect;
	ignoreSelect = true;
	send (OS.CM_SETRECORDEMPHASIS, item.handle, OS.MPFROM2SHORT ((short) 1, (short) (OS.CRA_SELECTED | OS.CRA_CURSORED)));
	ignoreSelect = oldIgnore;
	cursorHandle = item.handle;
}

/**
 * Shows the item.  If the item is already showing in the receiver,
 * this method simply returns.  Otherwise, the items are scrolled
 * and expanded until the item is visible.
 *
 * @param item the item to be shown
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the item is null</li>
 *    <li>ERROR_INVALID_ARGUMENT - if the item has been disposed</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see Tree#showSelection()
 */
public void showItem (TreeItem item) {
	checkWidget ();
	if (item == null) error (SWT.ERROR_NULL_ARGUMENT);
	if (item.isDisposed ()) error (SWT.ERROR_INVALID_ARGUMENT);
	/* Expand the parents, from the root down */
	TreeItem parentItem = item.getParentItem ();
	if (parentItem != null) {
		showItem (parentItem);
		if (!parentItem.getExpanded ()) parentItem.setExpanded (true);
	}
	/* Scroll if the item is out of the visible part of the container */
	Rectangle bounds = item.getBounds ();
	if (bounds.height == 0) return;
	Rectangle area = getClientArea ();
	int delta = 0;
	if (bounds.y < 0) delta = bounds.y;
	else if (bounds.y + bounds.height > area.height) delta = bounds.y + bounds.height - area.height;
	if (delta != 0) {
		/* CM_SCROLLWINDOW: a positive amount shows the records that are lower, as in Table (seen on the screen 2026-11-13) */
		send (OS.CM_SCROLLWINDOW, OS.CMA_VERTICAL, delta);
	}
}

/**
 * Shows the selection.  If the selection is already showing in the receiver,
 * this method simply returns.  Otherwise, the items are scrolled until
 * the selection is visible.
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 *
 * @see Tree#showItem(TreeItem)
 */
public void showSelection () {
	checkWidget ();
	TreeItem [] selection = getSelection ();
	if (selection.length > 0) showItem (selection [0]);
}

/**
 * If the argument is <code>false</code>, causes the receiver to have
 * all drawing operations ignored until it is called again with
 * the argument <code>true</code>.
 * <p>
 * OS/2 note: the container paints what is added to it even if its updating
 * is disabled (each item, without the images that come after), so it is hidden
 * meanwhile, and shown, with its records placed again, when the drawing is on.
 * </p>
 *
 * @param redraw the new redraw state
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the receiver has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the receiver</li>
 * </ul>
 */
public void setRedraw (boolean redraw) {
	checkWidget ();
	if (!redraw && drawCount == 0) OS.WinShowWindow (handle, false);
	super.setRedraw (redraw);
	if (redraw && drawCount == 0) {
		if (items != null && firstChild (0) != 0) {
			send (OS.CM_INVALIDATERECORD, 0, OS.MPFROM2SHORT ((short) 0, (short) OS.CMA_REPOSITION));
		}
		OS.WinShowWindow (handle, true);
	}
}

/*
 * The items that are on the screen (the expanded ones), in order.
 */
TreeItem [] visibleItems () {
	java.util.Vector result = new java.util.Vector ();
	collectVisible (0, result);
	TreeItem [] array = new TreeItem [result.size ()];
	result.copyInto (array);
	return array;
}

void collectVisible (int hParent, java.util.Vector result) {
	for (int h = firstChild (hParent); h != 0; h = query (h, OS.CMA_NEXT)) {
		TreeItem item = itemOf (h);
		if (item == null) continue;
		result.addElement (item);
		if ((peek (h + REC_FLAGS) & OS.CRA_EXPANDED) != 0) collectVisible (h, result);
	}
}

int widgetStyle () {
	/*
	* Scrollable adds SBS_VERT, whose value (1) is CCS_EXTENDSEL in the
	* container: it would be always in extended selection mode.
	*/
	int bits = (super.widgetStyle () & ~OS.SBS_VERT) | OS.CCS_READONLY | OS.CCS_AUTOPOSITION;
	bits |= (style & SWT.MULTI) != 0 ? OS.CCS_EXTENDSEL : OS.CCS_SINGLESEL;
	return bits;
}

PSZ windowClass () {
	return TreeClass;
}

int windowProc () {
	return TreeProc;
}

int windowProc (int msg, int mp1, int mp2) {
	if ((msg == OS.WM_BUTTON1UP || msg == OS.WM_BUTTON1CLICK) && checkClick) {
		/* The rest of a click on a check box: the container moves its cursor with WM_BUTTON1CLICK */
		if (msg == OS.WM_BUTTON1CLICK) checkClick = false;
		return 0;
	}
	if (msg == OS.WM_BUTTON1DOWN && items != null && handle != 0) {
		checkClick = false;
		/*
		* A click selects the item under the pointer (its icon or its text, not the plus
		* sign). The container selects the record of the row, also from the plus sign: that
		* record becomes the cursor, whose notification is not taken as a move of the keyboard.
		*/
		Point point = new Point ((short) (mp1 & 0xFFFF), getHeight () - 1 - (short) (mp1 >> 16));
		TreeItem item = null, row = null;
		TreeItem [] visible = visibleItems ();
		/* A click on a check box changes it, and the container does not get it: the selection stays */
		if ((style & SWT.CHECK) != 0) {
			for (int i=0; i<visible.length; i++) {
				if (checkBounds (visible [i]).contains (point)) {
					toggleCheck (visible [i]);
					checkClick = true;
					return 0;
				}
			}
		}
		for (int i=0; i<visible.length && row == null; i++) {
			Rectangle bounds = visible [i].getRowBounds ();
			if (bounds.y <= point.y && point.y < bounds.y + bounds.height) {
				row = visible [i];
				if (bounds.contains (point)) item = row;
			}
		}
		if (row != null) cursorHandle = row.handle;
		int result = super.windowProc (msg, mp1, mp2);
		if (item != null && !isDisposed () && !item.isDisposed ()) clickItem (item, OS.SHORT2FROMMP (mp2));
		return result;
	}
	if (msg == OS.WM_CHAR && (style & SWT.CHECK) != 0) {
		/* The space bar changes the check box of the item that has the cursor */
		int flags = mp1 & 0xFFFF;
		TreeItem item = itemOf (cursorHandle);
		if ((flags & OS.KC_KEYUP) == 0 && (flags & OS.KC_VIRTUALKEY) != 0 && ((mp2 >> 16) & 0xFFFF) == OS.VK_SPACE && item != null) {
			toggleCheck (item);
			return 0;
		}
	}
	/*
	* The records are placed again before the first paint after a change of size (see below):
	* the container has not taken the viewport yet when WM_SIZE returns.
	*/
	if (msg == OS.WM_PAINT && repositionPending && items != null && handle != 0 && !isDisposed ()) {
		repositionPending = false;
		if (firstChild (0) != 0) send (OS.CM_INVALIDATERECORD, 0, OS.MPFROM2SHORT ((short) 0, (short) OS.CMA_REPOSITION));
	}
	int result = super.windowProc (msg, mp1, mp2);
	/*
	* The container does not place its records again when it changes of
	* size: the ones inserted while it had no size are all in the same
	* place, and when it grows they go out of the visible part (they are
	* moved by the old height). It has to be told, once it has taken the
	* new size: no array of records and a count of 0 stand for all of them.
	* Nothing is done for an empty container, and the texts are not measured
	* again (they do not depend on the size), to repaint as little as possible.
	*/
	if (msg == OS.WM_SIZE && items != null && handle != 0 && !isDisposed () && firstChild (0) != 0) {
		send (OS.CM_INVALIDATERECORD, 0, OS.MPFROM2SHORT ((short) 0, (short) OS.CMA_REPOSITION));
		repositionPending = true;
	}
	return result;
}

/*
 * Notifications of the container (WM_CONTROL): mp1 = (id, code) and mp2
 * is a pointer to a structure that depends on the code.
 */
/* The spaces before the text of a record with SWT.CHECK, or nothing (see the fields) */
String checkPrefix () {
	return (style & SWT.CHECK) != 0 ? CHECK_PREFIX : "";
}

/*
 * The check box of an item, in the coordinates of the tree: one pixel inside the left of
 * the rectangle of its text and in its middle, as it is drawn. Empty without SWT.CHECK.
 */
Rectangle checkBounds (TreeItem item) {
	if ((style & SWT.CHECK) == 0) return new Rectangle (0, 0, 0, 0);
	Rectangle text = item.getBounds (OS.CMA_TEXT);
	if (text.height == 0) return text;
	int x = text.x + 1 - textOffset (item);
	int size = Math.min (Table.CHECK_SIZE, text.height);
	return new Rectangle (x, text.y + (text.height + 1 - size) / 2, size, size);
}

int textOffset (TreeItem item) {
	if (item.getImage () != null) return 0;
	// PM reserves the same icon cell and gap even when the record has no image.
	if (textOffsetWithoutImage == 0) {
		Rectangle icon = item.getBounds (OS.CMA_ICON);
		if (icon.width > 0) {
			Rectangle text = item.getBounds (OS.CMA_TEXT);
			textOffsetWithoutImage = Math.max (0, text.x - icon.x);
		}
	}
	return textOffsetWithoutImage;
}

/* The check box of an item changed by the user: a Selection with SWT.CHECK, as on Windows */
void toggleCheck (TreeItem item) {
	item.setChecked (!item.checked);
	Event event = new Event ();
	event.item = item;
	event.detail = SWT.CHECK;
	postEvent (SWT.Selection, event);
}

/*
 * A click of the user on an item, with the keys that were down: Ctrl adds or removes it,
 * and Shift selects the items between the anchor and it, in a MULTI tree, as on Windows.
 */
void clickItem (TreeItem item, int keys) {
	TreeItem [] old = getSelection ();
	boolean multi = (style & SWT.MULTI) != 0;
	if (multi && (keys & OS.KC_CTRL) != 0) {
		setSelected (new TreeItem [] {item}, !item.selected);
		anchor = item;
	} else if (multi && (keys & OS.KC_SHIFT) != 0 && anchor != null && !anchor.isDisposed ()) {
		TreeItem [] visible = visibleItems ();
		int from = -1, to = -1;
		for (int i=0; i<visible.length; i++) {
			if (visible [i] == anchor) from = i;
			if (visible [i] == item) to = i;
		}
		if (from == -1) from = to;
		TreeItem [] range = new TreeItem [Math.abs (to - from) + 1];
		System.arraycopy (visible, Math.min (from, to), range, 0, range.length);
		setSelected (old, false);
		setSelected (range, true);
	} else {
		setSelected (old, false);
		setSelected (new TreeItem [] {item}, true);
		anchor = item;
	}
	/* A SINGLE tree reports a change only, a MULTI one every click (Windows) */
	if (!multi && old.length == 1 && old [0] == item) return;
	Event event = new Event ();
	event.item = item;
	postEvent (SWT.Selection, event);
}

/*
 * The text of a record (WM_DRAWITEM of the container, CA_OWNERDRAW): with the colors of the
 * highlight when the item is selected, else with its own colors or those of the tree. The rest
 * (the icon, the lines, the plus sign and the dotted frame of the cursor) is drawn by the
 * container. OWNERITEM.hItem points to a CNRDRAWITEMINFO: pRecord, pFieldInfo. The colors are
 * RGB values: the presentation space of the container is put in RGB mode for the text and
 * given back with its default color table.
 */
MRESULT wmDrawChild (int mp1, int mp2) {
	OWNERITEM struct = new OWNERITEM ();
	OS.objcpy (struct, mp2);
	if (struct.idItem == OS.CMA_ICON && struct.hItem != 0) return drawImage (struct);
	if (struct.idItem != OS.CMA_TEXT || struct.hItem == 0) return null;
	TreeItem item = itemOf (peek (struct.hItem));
	if (item == null) return null;
	byte [] text = bytesOf (item.getText ());
	int foreground, background;
	if (item.selected) {
		foreground = OS.WinQuerySysColor (OS.HWND_DESKTOP, OS.SYSCLR_HILITEFOREGROUND, 0);
		background = OS.WinQuerySysColor (OS.HWND_DESKTOP, OS.SYSCLR_HILITEBACKGROUND, 0);
	} else {
		foreground = item.foreground != -1 ? item.foreground : getForegroundPixel ();
		background = item.background != -1 ? item.background : getBackgroundPixel ();
	}
	OS.GpiCreateLogColorTable (struct.hps, 0, OS.LCOLF_RGB, 0, 0, null);
	int offset = textOffset (item);
	if (offset != 0) {
		// Repaint the part of the original text rectangle that the label has vacated.
		RECTL trailing = new RECTL ();
		trailing.xLeft = Math.max (struct.rclItem.xLeft, struct.rclItem.xRight - offset);
		trailing.xRight = struct.rclItem.xRight;
		trailing.yBottom = struct.rclItem.yBottom;
		trailing.yTop = struct.rclItem.yTop;
		OS.WinFillRect (struct.hps, trailing, getBackgroundPixel ());
		struct.rclItem.xLeft -= offset;
		struct.rclItem.xRight -= offset;
	}
	if ((style & SWT.CHECK) != 0) {
		/* The check box in the room of the spaces, in the middle of the text (see checkBounds()), and the text after it */
		int height = struct.rclItem.yTop - struct.rclItem.yBottom, size = Math.min (Table.CHECK_SIZE, height);
		OS.WinFillRect (struct.hps, struct.rclItem, background);
		Table.drawCheck (struct.hps, struct.rclItem.xLeft + 1, struct.rclItem.yBottom + (height - size) / 2, size, item.checked, item.grayed);
		RECTL rest = new RECTL ();
		rest.xLeft = struct.rclItem.xLeft + 1 + size + CHECK_GAP;
		rest.xRight = struct.rclItem.xRight;
		rest.yBottom = struct.rclItem.yBottom;
		rest.yTop = struct.rclItem.yTop;
		OS.WinDrawText (struct.hps, text.length, text, rest, foreground, background, OS.DT_LEFT | OS.DT_VCENTER);
	} else {
		OS.WinDrawText (struct.hps, text.length, text, struct.rclItem, foreground, background, OS.DT_LEFT | OS.DT_VCENTER | OS.DT_ERASERECT);
	}
	OS.GpiCreateLogColorTable (struct.hps, OS.LCOL_RESET, OS.LCOLF_DEFAULT, 0, 0, null);
	return new MRESULT (OS.TRUE);
}

/*
 * The image of a record (the icon part of WM_DRAWITEM): Windows draws the images of a tree from
 * an image list, with their mask; the container drew nothing here (it owner draws the item). The
 * image is drawn with its transparency, centered in the part, on the background of the tree.
 */
MRESULT drawImage (OWNERITEM struct) {
	TreeItem item = itemOf (peek (struct.hItem));
	if (item == null) return null;
	Image image = item.getImage ();
	if (image == null) return MRESULT.TRUE;
	OS.GpiCreateLogColorTable (struct.hps, 0, OS.LCOLF_RGB, 0, 0, null);
	OS.WinFillRect (struct.hps, struct.rclItem, getBackgroundPixel ());
	Rectangle bounds = image.getBounds ();
	int x = struct.rclItem.xLeft + (struct.rclItem.xRight - struct.rclItem.xLeft - bounds.width) / 2;
	int y = struct.rclItem.yBottom + (struct.rclItem.yTop - struct.rclItem.yBottom - bounds.height) / 2;
	image.internal_draw (struct.hps, x, y);
	OS.GpiCreateLogColorTable (struct.hps, OS.LCOL_RESET, OS.LCOLF_DEFAULT, 0, 0, null);
	return new MRESULT (OS.TRUE);
}

MRESULT wmControlChild (int mp1, int mp2) {
	switch (OS.SHORT2FROMMP (mp1)) {
		case OS.CN_EMPHASIS: {
			/* NOTIFYRECORDEMPHASIS: hwndCnr, pRecord, fEmphasisMask */
			int hRecord = peek (mp2 + 4);
			int mask = peek (mp2 + 8);
			/*
			* The container sends several notifications for one move of its cursor
			* (for the record that gets it and for the one that loses it). A record
			* that is not the cursor yet was moved to with the keyboard: it is the
			* selection, as on Windows. The clicks are handled in windowProc().
			*/
			if (!ignoreSelect && (mask & OS.CRA_SELECTED) != 0 && hRecord != 0 && hRecord != cursorHandle) {
				TreeItem item = itemOf (hRecord);
				if (item != null && (peek (hRecord + REC_FLAGS) & OS.CRA_SELECTED) != 0) {
					cursorHandle = hRecord;
					anchor = item;
					setSelected (getSelection (), false);
					setSelected (new TreeItem [] {item}, true);
					Event event = new Event ();
					event.item = item;
					postEvent (SWT.Selection, event);
				}
			}
			break;
		}
		case OS.CN_ENTER: {
			/* NOTIFYRECORDENTER: hwndCnr, fKey, pRecord */
			TreeItem item = itemOf (peek (mp2 + 8));
			if (item != null) {
				Event event = new Event ();
				event.item = item;
				postEvent (SWT.DefaultSelection, event);
			}
			break;
		}
		case OS.CN_EXPANDTREE:
		case OS.CN_COLLAPSETREE: {
			/* The notification is the pointer to the record itself */
			TreeItem item = itemOf (mp2);
			if (item != null && !ignoreExpand) {
				Event event = new Event ();
				event.item = item;
				sendEvent (OS.SHORT2FROMMP (mp1) == OS.CN_EXPANDTREE ? SWT.Expand : SWT.Collapse, event);
			}
			break;
		}
	}
	return super.wmControlChild (mp1, mp2);
}

}
