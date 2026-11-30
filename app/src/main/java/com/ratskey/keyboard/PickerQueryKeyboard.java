package com.ratskey.keyboard;

import android.inputmethodservice.KeyboardView;
import java.util.Locale;

/** Explicit picker-only keyboard: no editor connection, composition or gesture engine. */
final class PickerQueryKeyboard implements KeyboardView.OnKeyboardActionListener {
    interface TextSink { void accept(String value); }
    private final LatinKeyboardView view;
    private final LatinKeyboard letters, symbols, moreSymbols;
    private final TextSink append;
    private final Runnable delete, submit;
    private boolean shifted;
    private int mode;

    PickerQueryKeyboard(LatinKeyboardView view, LatinKeyboard letters, LatinKeyboard symbols, LatinKeyboard moreSymbols,
                        TextSink append, Runnable delete, Runnable submit) {
        this.view = view; this.letters = letters; this.symbols = symbols; this.moreSymbols = moreSymbols;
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
                switchMode(mode == 2 ? 1 : 2);
                break;
            case -2:
                switchMode(mode == 0 ? 1 : 0);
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
    private void switchMode(int next) {
        mode = next;
        shifted = false;
        view.setKeyboard(mode == 0 ? letters : mode == 1 ? symbols : moreSymbols);
        view.setShifted(false);
    }
    @Override public void onText(CharSequence text) { if (text != null) append.accept(text.toString()); }
    @Override public void onPress(int code) {}
    @Override public void onRelease(int code) {}
    @Override public void swipeLeft() {}
    @Override public void swipeRight() {}
    @Override public void swipeUp() {}
    @Override public void swipeDown() {}
}
