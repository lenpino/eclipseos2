/*
 * Copyright (c) 2026 EclipseOS2 Team.
 * This file is made available under the terms of the Common Public License v1.0
 * which accompanies this distribution.
 */

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.RGB;

/** Checks indexed bitmap transparency across repeated draws and palette changes. */
public class SWT006_04 extends SWTTestCase {
    static {
        STEP = "006";
        TEST = "04";
        DESC = "Indexed bitmap transparency";
    }

    void initComponents() {
        Color red = display.getSystemColor(SWT.COLOR_RED);
        Color blue = display.getSystemColor(SWT.COLOR_BLUE);
        Color green = display.getSystemColor(SWT.COLOR_GREEN);
        Color white = display.getSystemColor(SWT.COLOR_WHITE);
        ImageData data = new ImageData(8, 8, 4,
            new PaletteData(new RGB[] {red.getRGB(), blue.getRGB()}));
        data.transparentPixel = 0;
        data.setPixel(1, 1, 1);
        Image source = new Image(display, data);
        Image target = new Image(display, 8, 8);
        try {
            checkTransparentColor(source, red);
            checkDraw(source, target, white, blue);
            checkDraw(source, target, white, blue);

            Image copy = new Image(display, source, SWT.IMAGE_COPY);
            try {
                source.setBackground(green);
                checkTransparentColor(copy, red);
                checkTransparentColor(source, green);
                checkDraw(source, target, white, blue);

                GC writer = new GC(source);
                try {
                    checkTransparentColor(source, green);
                    checkDraw(source, target, white, blue);
                } finally {
                    writer.dispose();
                }
                checkTransparentColor(source, green);
                checkDraw(source, target, white, blue);
            } finally {
                copy.dispose();
            }
        } finally {
            target.dispose();
            source.dispose();
        }
        say("Indexed transparency checks passed.");
        display.asyncExec(new Runnable() {
            public void run() { shell.dispose(); }
        });
    }

    void checkTransparentColor(Image image, Color expected) {
        RGB rgb = expected.getRGB();
        int packed = (rgb.red << 16) | (rgb.green << 8) | rgb.blue;
        check(image.internal_transparent_rgb() == packed, "Wrong native transparent RGB");
        Color background = image.getBackground();
        check(background != null && rgb.equals(background.getRGB()), "Wrong transparent background");
    }

    void checkDraw(Image source, Image target, Color background, Color foreground) {
        GC gc = new GC(target);
        try {
            gc.setBackground(background);
            gc.fillRectangle(0, 0, 8, 8);
            gc.drawImage(source, 0, 0);
        } finally {
            gc.dispose();
        }
        ImageData output = target.getImageData();
        check(background.getRGB().equals(output.palette.getRGB(output.getPixel(0, 0))),
            "Transparent pixel obscured its destination");
        check(foreground.getRGB().equals(output.palette.getRGB(output.getPixel(1, 1))),
            "Opaque pixel was not drawn");
    }

    void check(boolean result, String message) {
        if (!result) throw new IllegalStateException(message);
    }

    public static void main(String[] args) {
        go(new SWT006_04());
    }
}
