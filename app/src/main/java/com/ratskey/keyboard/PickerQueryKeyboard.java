package com.ratskey.keyboard;

import android.inputmethodservice.KeyboardView;
import java.util.Locale;

/** Explicit picker-only keyboard: no editor connection, composition or gesture engine. */
final class PickerQueryKeyboard implements KeyboardView.OnKeyboardActionListener {
    interface TextSink { void accept(String value); }
    private final LatinKeyboardView view;
    private final LatinKeyboard letters, symbols;
    private final TextSink append;
    private final Runnable delete, submit;
    private boolean shifted, numeric;

    PickerQueryKeyboard(LatinKeyboardView view, LatinKeyboard letters, LatinKeyboard symbols,
                        TextSink append, Runnable delete, Runnable submit) {
        this.view = view; this.letters = letters; this.symbols = symbols;
        this.append = append; this.delete = delete; this.submit = submit;
        view.setKeyboard(letters);
        view.setPreviewEnabled(false);
        view.showTraces(false);
        view.setOnKeyboardActionListener(this);
    }
    @Override public void onKey(int code, int[] codes) {
        switch (code) {
            case -1:
                shifted = !shifted;
                view.setShifted(shifted);
                break;
            case -6:
            case -2:
                numeric = !numeric;
                shifted = false;
                view.setKeyboard(numeric ? symbols : letters);
                view.setShifted(false);
                break;
            case -5: delete.run(); break;
            case 10: submit.run(); break;
            default:
                if (code > 0 && Character.isValidCodePoint(code) && !Character.isISOControl(code)) {
                    String value = new String(Character.toChars(code));
                    append.accept(shifted ? value.toUpperCase(Locale.ROOT) : value);
                    if (shifted) { shifted = false; view.setShifted(false); }
                }
        }
    }
    @Override public void onText(CharSequence text) { if (text != null) append.accept(text.toString()); }
    @Override public void onPress(int code) {}
    @Override public void onRelease(int code) {}
    @Override public void swipeLeft() {}
    @Override public void swipeRight() {}
    @Override public void swipeUp() {}
    @Override public void swipeDown() {}
}
