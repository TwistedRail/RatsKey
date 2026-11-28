package com.ratskey.keyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.inputmethodservice.Keyboard;
import java.util.HashMap;
import java.util.Map;

/** Alternate outputs are in physical Arabic keyboard order. Ligatures use ordinary Unicode letters. */
final class ArabicAlternates {
    private static final Map<Integer, String[]> CHOICES = new HashMap<>();
    private static final Paint HINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    static {
        add('ض', "َ"); add('ص', "ً"); add('ث', "ُ"); add('ق', "ٌ");
        add('ف', "لإ"); add('غ', "إ"); add('ع', "`"); add('ه', "÷"); add('خ', "×");
        add('ح', "؛"); add('ج', ">"); add('د', "<");
        add('ش', "ِ"); add('س', "ٍ"); add('ي', "[", "ئ", "~");
        add('ب', "]"); add('ل', "لأ", "لا", "لآ", "لإ"); add('ا', "أ", "إ", "آ", "ٱ");
        add('ت', "ـ"); add('ن', "،"); add('م', "/"); add('ك', ":"); add('ط', "\"");
        add('ذ', "ّ"); add('ء', "ْ"); add('ؤ', "{"); add('ر', "}");
        add('ى', "آ", "ئ", "~"); add('ة', "'"); add('و', ","); add('ز', "."); add('ظ', "؟");
        add('،', ",", "؛", "؟");
        add('.', "َ", "ُ", "ِ", "ّ", "ْ", "ً", "ٌ", "ٍ", "ٰ", "ٓ", "ـ");
        String digits = "١٢٣٤٥٦٧٨٩٠", ascii = "1234567890", shifted = "!@#$%^&*()";
        for (int i = 0; i < digits.length(); i++) {
            add(digits.charAt(i), String.valueOf(shifted.charAt(i)), String.valueOf(ascii.charAt(i)));
        }
    }

    private static void add(char key, String... choices) { CHOICES.put((int) key, choices); }

    static String[] choices(int code) { return CHOICES.get(code); }

    static String label(String value) {
        return Character.getType(value.charAt(0)) == Character.NON_SPACING_MARK ? "◌" + value : value;
    }

    static void drawHints(Canvas canvas, Keyboard keyboard, int color, float density) {
        if (!(keyboard instanceof LatinKeyboard) || !((LatinKeyboard) keyboard).isArabicLetterLayout()) return;
        HINT.setColor(color);
        HINT.setAlpha(190);
        HINT.setTextAlign(Paint.Align.RIGHT);
        for (Keyboard.Key key : keyboard.getKeys()) {
            String[] choices = choices(key.codes[0]);
            if (choices == null) continue;
            HINT.setTextSize(Math.min(12 * density, key.height * .24f));
            canvas.drawText(label(choices[0]), key.x + key.width - 5 * density,
                    key.y + 4 * density - HINT.ascent(), HINT);
        }
    }
}
