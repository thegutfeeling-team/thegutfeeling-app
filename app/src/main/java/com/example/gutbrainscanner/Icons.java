package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/**
 * The app's own line-icon set, drawn in code on a 24 x 24 grid (no image files needed).
 * Each icon is a path ("M x y" move, "L" line, "H"/"V" horizontal/vertical line, "C" curve, "Z" close)
 * plus optional circles "cx cy r" (circles with r <= 1.5 are drawn filled, as dots).
 */
public final class Icons {

    private static final Map<String, String[]> ICONS = new HashMap<>();

    static {
        // name -> { path, circles }
        add("home", "M3 11 L12 4 L21 11 M5.5 9.5 V20 H18.5 V9.5 M10 20 V14.5 H14 V20", "");
        add("leaf", "M5 19 C5 10 11 5 20 4 C20 13 15 19 6 19 Z M5 19 L13 11", "");
        add("brain", "M12 5 C10 3 6 4 6 7 C3.5 7.5 3 11 5 12.5 C3.5 14.5 5 18 8 17.5 C9 19.5 11.5 19.5 12 18 "
                + "M12 5 C14 3 18 4 18 7 C20.5 7.5 21 11 19 12.5 C20.5 14.5 19 18 16 17.5 C15 19.5 12.5 19.5 12 18 "
                + "M12 5 V18 M8.5 9 C9.5 9.5 9.5 11 8.5 11.5 M15.5 9 C14.5 9.5 14.5 11 15.5 11.5", "");
        add("chart", "M4 20 H20 M7 16.5 V11 M12 16.5 V6 M17 16.5 V9", "");
        add("sliders", "M4 7 H7 M11 7 H20 M4 12 H13 M17 12 H20 M4 17 H9 M13 17 H20", "9 7 2;15 12 2;11 17 2");
        add("camera", "M4 8 H8 L10 5.5 H14 L16 8 H20 V19 H4 Z", "12 13 3.5");
        add("image", "M4 5 H20 V19 H4 Z M4 16 L9 11 L13 15 L15.5 12.5 L20 17", "15.5 8.5 1.4");
        add("edit", "M4 20 H8 L19 9 L15 5 L4 16 Z M13 7 L17 11", "");
        add("book", "M5 18 V5.5 C5 4.7 5.7 4 6.5 4 H18 V16 H7 C5.9 16 5 16.9 5 18 C5 19.1 5.9 20 7 20 H18 V16", "");
        add("refresh", "M20 12 C20 16.4 16.4 20 12 20 C7.6 20 4 16.4 4 12 C4 7.6 7.6 4 12 4 C14.8 4 17.2 5.4 18.6 7.6 M19 3.5 V8 H14.5", "");
        add("tag", "M4 4 H11 L20 13 L13 20 L4 11 Z", "8 8 1.4");
        add("keyboard", "M3 7 H21 V17 H3 Z M7.5 14 H16.5 M6.5 10.5 H7.5 M10.5 10.5 H11.5 M14.5 10.5 H15.5", "");
        add("check", "M5 12.5 L10 17 L19 7", "");
        add("x", "M6 6 L18 18 M18 6 L6 18", "");
        add("arrow_left", "M19 12 H5 M11 6 L5 12 L11 18", "");
        add("arrow_right", "M5 12 H19 M13 6 L19 12 L13 18", "");
        add("chevron_right", "M9.5 6 L15.5 12 L9.5 18", "");
        add("chevron_down", "M6 9.5 L12 15.5 L18 9.5", "");
        add("chevron_up", "M6 14.5 L12 8.5 L18 14.5", "");
        add("external", "M14 4 H20 V10 M20 4 L11 13 M18 14 V20 H4 V6 H10", "");
        add("alert", "M12 4 L21 20 H3 Z M12 10 V14", "12 17 1");
        add("info", "M12 11 V16", "12 12 9;12 8 1");
        add("plate", "", "12 12 8.5;12 12 4.5");
        add("lock", "M6 11 H18 V20 H6 Z M8.5 11 V8 C8.5 6 10 4.5 12 4.5 C14 4.5 15.5 6 15.5 8 V11", "");
        add("palette", "M12 3.5 C7.3 3.5 3.5 7.3 3.5 12 C3.5 16.7 7.3 20.5 12 20.5 C13 20.5 13.5 19.8 13.5 19 "
                + "C13.5 18 12.8 17.5 12.8 16.5 C12.8 15.6 13.5 15 14.5 15 H16.5 C18.7 15 20.5 13.2 20.5 11 "
                + "C20.5 6.9 16.7 3.5 12 3.5 Z", "8 10 1.3;11 7 1.3;15.5 7.5 1.3");
        add("trash", "M5 7 H19 M9.5 7 V4.5 H14.5 V7 M7 7 L8 20 H16 L17 7", "");
        add("flask", "M9 3.5 H15 M10 3.5 V9 L5 19.5 H19 L14 9 V3.5 M7.5 14.5 H16.5", "");
        add("pulse", "M3 12 H7 L9.5 7 L14 17 L16.5 12 H21", "");
        add("gut", "M8 5 H16 C18.7 5 18.7 9 16 9 H8 C5.3 9 5.3 13 8 13 H16 C18.7 13 18.7 17 16 17 H10", "");
        add("search", "M15.5 15.5 L20 20", "10.5 10.5 6");
        add("clock", "M12 7.5 V12 L15 14", "12 12 8.5");
        add("user", "M5 20 C5 16.5 8 14.5 12 14.5 C16 14.5 19 16.5 19 20", "12 8.5 3.5");
        add("dot", "", "12 12 1.5");
    }

    private static void add(String name, String path, String circles) {
        ICONS.put(name, new String[]{path, circles});
    }

    private Icons() {
    }

    /** A drawable for an icon, tinted, sized by whatever view holds it. */
    public static Drawable get(String name, int color) {
        return new IconDrawable(name, color, 0);
    }

    /** Same, with fixed size in dp (for icons next to text). */
    public static Drawable get(Context c, String name, int color, int sizeDp) {
        IconDrawable d = new IconDrawable(name, color, Ui.dp(c, sizeDp));
        d.setBounds(0, 0, Ui.dp(c, sizeDp), Ui.dp(c, sizeDp));
        return d;
    }

    static final class IconDrawable extends Drawable {
        private final Path path = new Path();
        private final float[][] circles;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;

        IconDrawable(String name, int color, int size) {
            this.size = size;
            String[] def = ICONS.containsKey(name) ? ICONS.get(name) : ICONS.get("dot");
            parse(def[0], path);
            String[] cs = def[1].isEmpty() ? new String[0] : def[1].split(";");
            circles = new float[cs.length][];
            for (int i = 0; i < cs.length; i++) {
                String[] p = cs[i].trim().split("\\s+");
                circles[i] = new float[]{Float.parseFloat(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2])};
            }
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1.8f);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(color);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height()) / 24f;
            canvas.save();
            canvas.translate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f);
            canvas.scale(s, s);
            canvas.drawPath(path, stroke);
            for (float[] c : circles) {
                canvas.drawCircle(c[0], c[1], c[2], c[2] <= 1.5f ? fill : stroke);
            }
            canvas.restore();
        }

        @Override
        public int getIntrinsicWidth() {
            return size > 0 ? size : -1;
        }

        @Override
        public int getIntrinsicHeight() {
            return size > 0 ? size : -1;
        }

        @Override
        public void setAlpha(int alpha) {
            stroke.setAlpha(alpha);
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            stroke.setColorFilter(cf);
            fill.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Tiny parser for absolute SVG path commands: M L H V C Z. */
    static void parse(String d, Path p) {
        String[] t = d.trim().isEmpty() ? new String[0] : d.trim().split("\\s+");
        float x = 0, y = 0;
        char cmd = 'M';
        int i = 0;
        while (i < t.length) {
            String tok = t[i];
            if (Character.isLetter(tok.charAt(0))) {
                cmd = tok.charAt(0);
                tok = tok.substring(1);
                if (tok.isEmpty()) {
                    i++;
                    if (cmd == 'Z') {
                        p.close();
                        continue;
                    }
                    tok = t[i];
                }
                t[i] = tok;
            }
            switch (cmd) {
                case 'M':
                    x = f(t[i]);
                    y = f(t[i + 1]);
                    p.moveTo(x, y);
                    i += 2;
                    cmd = 'L';
                    break;
                case 'L':
                    x = f(t[i]);
                    y = f(t[i + 1]);
                    p.lineTo(x, y);
                    i += 2;
                    break;
                case 'H':
                    x = f(t[i]);
                    p.lineTo(x, y);
                    i += 1;
                    break;
                case 'V':
                    y = f(t[i]);
                    p.lineTo(x, y);
                    i += 1;
                    break;
                case 'C':
                    p.cubicTo(f(t[i]), f(t[i + 1]), f(t[i + 2]), f(t[i + 3]), f(t[i + 4]), f(t[i + 5]));
                    x = f(t[i + 4]);
                    y = f(t[i + 5]);
                    i += 6;
                    break;
                default:
                    i++;
            }
        }
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }
}
