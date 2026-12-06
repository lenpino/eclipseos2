package org.eclipse.swt.widgets;

/*
 * Copyright (c) 2000, 2002 IBM Corp.  All rights reserved.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 */

import org.eclipse.swt.internal.pm.*;
import org.eclipse.swt.*;
import org.eclipse.swt.graphics.*;
import org.eclipse.swt.widgets.*;

/**
 * Instances of this class allow the user to select a font
 * from all available fonts in the system.
 * <p>
 * IMPORTANT: This class is intended to be subclassed <em>only</em>
 * within the SWT implementation.
 * </p>
 */
public class FontDialog extends Dialog {
	FontData fontData;
	
/**
 * Constructs a new instance of this class given only its
 * parent.
 * <p>
 * Note: Currently, null can be passed in for the parent.
 * This has the effect of creating the dialog on the currently active
 * display if there is one. If there is no current display, the 
 * dialog is created on a "default" display. <b>Passing in null as
 * the parent is not considered to be good coding style,
 * and may not be supported in a future release of SWT.</b>
 * </p>
 *
 * @param parent a shell which will be the parent of the new instance
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the parent is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the parent</li>
 *    <li>ERROR_INVALID_SUBCLASS - if this class is not an allowed subclass</li>
 * </ul>
 */
public FontDialog (Shell parent) {
	this (parent, SWT.PRIMARY_MODAL);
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
 * Note: Currently, null can be passed in for the parent.
 * This has the effect of creating the dialog on the currently active
 * display if there is one. If there is no current display, the 
 * dialog is created on a "default" display. <b>Passing in null as
 * the parent is not considered to be good coding style,
 * and may not be supported in a future release of SWT.</b>
 * </p>
 *
 * @param parent a shell which will be the parent of the new instance
 *
 * @exception IllegalArgumentException <ul>
 *    <li>ERROR_NULL_ARGUMENT - if the parent is null</li>
 * </ul>
 * @exception SWTException <ul>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the parent</li>
 *    <li>ERROR_INVALID_SUBCLASS - if this class is not an allowed subclass</li>
 * </ul>
 */
public FontDialog (Shell parent, int style) {
	super (parent, style);
	checkSubclass ();
}

/**
 * Returns a FontData object describing the font that was
 * selected in the dialog, or null if none is available.
 * 
 * @return the FontData for the selected font, or null
 * @deprecated use #getFontList()
 */
public FontData getFontData() {
	return fontData;
}

/**
 * Returns the font data selected in the dialog, or null if none is available.
 *
 * @return the selected font data
 * @since 2.1.1
 */
public FontData [] getFontList () {
	return fontData == null ? null : new FontData [] {fontData};
}

/**
 * Makes the dialog visible and brings it to the front
 * of the display.
 *
 * @return a FontData object describing the font that was selected,
 *         or null if the dialog was cancelled or an error occurred
 *
 * @exception SWTException <ul>
 *    <li>ERROR_WIDGET_DISPOSED - if the dialog has been disposed</li>
 *    <li>ERROR_THREAD_INVALID_ACCESS - if not called from the thread that created the dialog</li>
 * </ul>
 */
public FontData open () {
	int hwndOwner = parent != null ? parent.handle : 0;
	int hps = OS.WinGetScreenPS(OS.HWND_DESKTOP);
	if (hps == 0) return null;
	try {
		FONTDLG fontDlg = new FONTDLG();
		fontDlg.cbSize = FONTDLG.sizeof;
		fontDlg.hpsScreen = hps;
		fontDlg.fl = OS.FNTS_CENTER;
		byte[] family = new byte[OS.FACESIZE];
		fontDlg.usFamilyBufLen = (short) family.length;
		fontDlg.fxPointSize = fontData != null ? fontData.getHeight() : 0;
		if (fontDlg.fxPointSize <= 0 || fontDlg.fxPointSize > Short.MAX_VALUE) {
			fontDlg.fxPointSize = Display.getCurrent().getSystemFont().getFontData()[0].getHeight();
		}
		if (fontData != null) {
			fontDlg.fl |= OS.FNTS_INITFROMFATTRS;
			byte[] name = fontData.getName().getBytes();
			System.arraycopy(name, 0, family, 0, Math.min(name.length, family.length - 1));
			fontDlg.fAttrs = fontData.getFAttrs();
		}
		fontDlg.pszFamilyname = new PSZ(family);
		fontDlg.clrFore = OS.CLR_BLACK;
		fontDlg.clrBack = OS.CLR_WHITE;
		fontDlg.pszTitle = new PSZ("Fonts");
		fontDlg.pszPreview = new PSZ("Eclipse/2");
		OS.WinFontDlg(OS.HWND_DESKTOP, hwndOwner, fontDlg);
		if (fontDlg.lReturn != OS.DID_OK) return null;

		fontDlg.fAttrs.height = fontDlg.fxPointSize;
		fontDlg.fAttrs.fm_szFamilyname = fontDlg.pszFamilyname.toString();
		fontDlg.fAttrs.fm_usWeightClass = fontDlg.usWeight;
		fontDlg.fAttrs.fm_fsSelection = (short) (fontDlg.fAttrs.fsSelection | fontDlg.flStyle);
		fontData = FontData.pm_new(fontDlg.fAttrs);
		return fontData;
	} finally {
		OS.WinReleasePS(hps);
	}
}

/**
 * Sets a FontData object describing the font to be
 * selected by default in the dialog, or null to let
 * the platform choose one.
 * 
 * @param fontData the FontData to use initially, or null
 * @deprecated use #setFontList(FontData[])
 */
public void setFontData (FontData fontData) {
	this.fontData = fontData;
}

/**
 * Sets the font data used to initialize the dialog. A null or empty
 * list lets the platform choose a font.
 *
 * @param fontData the font data to use initially, or null
 * @since 2.1.1
 */
public void setFontList (FontData [] fontData) {
	this.fontData = fontData == null || fontData.length == 0 ? null : fontData [0];
}

}
