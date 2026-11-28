package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.LruCache;
import android.widget.TextView;
import java.util.Locale;

/** Shows a code-point label when a character is invisible or none of our fonts can draw it. */
final class UnicodeGlyphs {
    private static final String[] FONTS = {"NotoSansMath-Regular", "NotoSansSymbols2-Regular",
            "NotoSansSymbols-Regular", "NotoMusic-Regular"};
    private static final int MISSING = -1;
    private final Typeface[] faces = new Typeface[FONTS.length + 2];
    private final LruCache<Integer, Integer> choices = new LruCache<>(1024);
    private final Context context;
    private final Paint probe = new Paint();

    UnicodeGlyphs(Context context) {
        this.context = context.getApplicationContext();
        faces[0] = Typeface.DEFAULT;
    }

    void bind(TextView tile, int codePoint, float glyphSp) {
        String value = new String(Character.toChars(codePoint));
        int type = Character.getType(codePoint);
        boolean invisible = Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)
                || type == Character.CONTROL || type == Character.FORMAT
                || (codePoint >= 0xfe00 && codePoint <= 0xfe0f)
                || (codePoint >= 0xe0000 && codePoint <= 0xe0fff)
                || codePoint == 0x034f || codePoint == 0x2800;
        int font = invisible ? MISSING : choose(codePoint, value);
        if (font == MISSING) {
            tile.setTypeface(Typeface.DEFAULT);
            String code = String.format(Locale.ROOT, "U+%04X", codePoint);
            tile.setTextSize(Math.min(10f, glyphSp));
            tile.setText(code);
        } else {
            tile.setTypeface(faces[font]);
            tile.setTextSize(glyphSp);
            boolean mark = type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                    || type == Character.COMBINING_SPACING_MARK;
            tile.setText(mark ? "◌" + value : value);
        }
    }

    private int choose(int codePoint, String value) {
        Integer cached = choices.get(codePoint);
        if (cached != null) return cached;
        int choice = MISSING;
        for (int i = 0; i < faces.length; i++) {
            if (faces[i] == null) {
                faces[i] = i == faces.length - 1 ? EmojiCatalog.get(context).font
                        : Typeface.createFromAsset(context.getAssets(), "symbolfonts/" + FONTS[i - 1] + ".ttf");
            }
            probe.setTypeface(faces[i]);
            if (probe.hasGlyph(value)) {
                choice = i;
                break;
            }
        }
        choices.put(codePoint, choice);
        return choice;
    }
}
