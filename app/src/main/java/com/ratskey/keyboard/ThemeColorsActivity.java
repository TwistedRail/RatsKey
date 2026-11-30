package com.ratskey.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.Keyboard;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Arrays;
import java.util.Locale;

public final class ThemeColorsActivity extends Activity {
    private static final int[] ROLES = {R.string.theme_color_deck_label, R.string.theme_color_key_label,
            R.string.theme_color_text_label, R.string.theme_color_accent_label, R.string.theme_color_outline_label,
            R.string.theme_color_pressed_label, R.string.theme_color_modifier_label};
    private static final int[] NAMES = {R.string.theme_preset_graphite, R.string.theme_preset_paper, R.string.theme_preset_plum,
            R.string.theme_color_preset_tokyo, R.string.theme_color_preset_hacker, R.string.theme_color_preset_gruvbox,
            R.string.theme_color_preset_emerald};
    // Deck, key, text, accent, outline, pressed key, function key. Attribution is in THEMES.md.
    private static final int[][] PRESETS = {
            {0xff1b1d22, 0xff32353d, 0xfff7f8fb, 0xffa9c7ff, 0xff454952, 0xff475a77, 0xff434650},
            {0xffdedfe4, 0xffffffff, 0xff242632, 0xff455e92, 0xffb9bec9, 0xffbbcee9, 0xffd6dce6},
            {0xff382738, 0xff64475d, 0xffffedf7, 0xffe5a9d0, 0xff86667e, 0xff815777, 0xff513c50},
            {0xff1a1b26, 0xff24283b, 0xffc0caf5, 0xff7aa2f7, 0xff414868, 0xff414868, 0xff292e42},
            {0xff0b0c16, 0xff151828, 0xffddf7ff, 0xff82fb9c, 0xff2d503e, 0xff25523d, 0xff163327},
            {0xff282828, 0xff3c3836, 0xffd4be98, 0xff7daea3, 0xff665c54, 0xff504945, 0xff302e2b},
            {0xff0f2024, 0xff20363a, 0xffe0f3ec, 0xff71e3bc, 0xff385652, 0xff315a51, 0xff1c4641}
    };

    private ThemeProfileStore profiles;
    private String profileId;
    private SettingsScreen screen;
    private Preview preview;
    private TouchColorPicker picker;
    private int[] draft;
    private int editing;
    private TextView presetValue;
    private Button exact;
    private View roleSwatch;
    private EditText hexDialog;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        profiles = new ThemeProfileStore(this);
        profileId = getIntent().getStringExtra(ThemeProfileStore.EXTRA_PROFILE);
        if (profileId == null || !profiles.ids().contains(profileId)) { finish(); return; }
        draft = profiles.palette(profileId).colors();
        if (state != null) {
            int[] restored = state.getIntArray("draft");
            if (restored != null) System.arraycopy(restored, 0, draft, 0, Math.min(restored.length, draft.length));
            editing = Math.max(0, Math.min(ROLES.length - 1, state.getInt("editing")));
        }
        screen = new SettingsScreen(this, R.string.theme_colors_title, true);
        preview = new Preview(this);
        preview.setId(R.id.theme_color_preview);
        preview.setContentDescription(getString(R.string.theme_color_preview_label));
        screen.root.addView(preview, new LinearLayout.LayoutParams(-1, screen.dp(140)));
        screen.root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int available = b - t - v.getPaddingTop() - v.getPaddingBottom();
            int height = Math.max(1, Math.min(screen.dp(248), Math.round(available * .32f)));
            if (preview.getLayoutParams().height != height) {
                preview.getLayoutParams().height = height;
                preview.post(preview::requestLayout);
            }
        });
        screen.scrollBody();
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setPadding(screen.dp(12), screen.dp(4), screen.dp(12), screen.dp(4));
        Button cancel = button(getText(android.R.string.cancel), SettingsScreen.PAGE);
        cancel.setOnClickListener(v -> finish());
        actions.addView(cancel);
        Button save = button(getText(R.string.theme_color_save_label), SettingsScreen.ACCENT);
        save.setTextColor(SettingsScreen.PAGE);
        save.setId(R.id.theme_color_save);
        save.setOnClickListener(v -> {
            profiles.save(profileId, palette());
            finish();
        });
        actions.addView(save);
        screen.root.addView(actions);
        render();
        if (state != null) {
            picker.restore(state.getFloatArray("hsv"));
            if (state.containsKey("hexDialog")) showExact(state.getString("hexDialog"));
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putIntArray("draft", draft);
        state.putInt("editing", editing);
        state.putFloatArray("hsv", picker.values());
        if (hexDialog != null) state.putString("hexDialog", hexDialog.getText().toString());
    }

    private KeyboardPalette palette() {
        return new KeyboardPalette(draft[0], draft[1], draft[2], draft[3], draft[4], draft[5], draft[6]);
    }

    private int presetIndex() {
        for (int i = 0; i < PRESETS.length; i++) if (Arrays.equals(draft, PRESETS[i])) return i;
        return -1;
    }

    private Button button(CharSequence label, int surface) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setMinHeight(screen.dp(48));
        b.setStateListAnimator(null);
        b.setTextColor(SettingsScreen.ACCENT);
        b.setBackground(screen.buttonSurface(surface, 16));
        b.setPadding(screen.dp(16), 0, screen.dp(16), 0);
        return b;
    }

    private void render() {
        screen.body.removeAllViews();
        screen.section(0);
        presetValue = screen.text("", 16, SettingsScreen.ACCENT);
        screen.row(getText(R.string.theme_color_presets), null, withChevron(presetValue),
                () -> choose(true)).setId(R.id.theme_color_preset);
        screen.row("Reset to original", "Restore the profile’s original colors", null, () -> {
            new AlertDialog.Builder(this).setTitle("Reset profile?").setPositiveButton("Reset", (d, w) -> {
                draft = profiles.original(profileId).colors(); render();
            }).setNegativeButton(android.R.string.cancel, null).show();
        });
        screen.section(R.string.theme_color_role);
        roleSwatch = new View(this);
        roleSwatch.setLayoutParams(new LinearLayout.LayoutParams(screen.dp(36), screen.dp(28)));
        GradientDrawable chip = screen.shape(draft[editing], 8);
        chip.setStroke(screen.dp(1), SettingsScreen.SECONDARY);
        roleSwatch.setBackground(chip);
        roleSwatch.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screen.row(getText(ROLES[editing]), null, withChevron(roleSwatch), () -> choose(false)).setId(R.id.theme_color_role);
        picker = new TouchColorPicker(screen, draft[editing], color -> {
            draft[editing] = color;
            updatePreview();
        });
        screen.addToGroup(picker);
        exact = button("", SettingsScreen.SURFACE);
        exact.setId(R.id.theme_color_exact);
        exact.setOnClickListener(v -> showExact(format(draft[editing])));
        screen.addToGroup(exact);
        updatePreview();
    }

    private View withChevron(View value) {
        LinearLayout trailing = new LinearLayout(this);
        trailing.setGravity(Gravity.CENTER_VERTICAL);
        trailing.addView(value);
        TextView arrow = screen.text("▾", 16, SettingsScreen.SECONDARY);
        arrow.setPaddingRelative(screen.dp(8), 0, screen.dp(4), 0);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        trailing.addView(arrow);
        return trailing;
    }

    private static String format(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0xffffff);
    }

    private void updatePreview() {
        preview.setPalette(palette());
        int selected = presetIndex();
        presetValue.setText(selected < 0 ? R.string.theme_color_custom : NAMES[selected]);
        ((GradientDrawable) roleSwatch.getBackground()).setColor(draft[editing]);
        exact.setText(getString(R.string.theme_color_hex_label) + "   " + format(draft[editing]));
    }

    private void choose(boolean preset) {
        int[] ids = preset ? NAMES : ROLES;
        String[] options = new String[ids.length];
        for (int i = 0; i < options.length; i++) options[i] = getString(ids[i]);
        new AlertDialog.Builder(this).setTitle(preset ? R.string.theme_color_presets : R.string.theme_color_role)
                .setSingleChoiceItems(options, preset ? presetIndex() : editing, (d, i) -> {
                    d.dismiss();
                    if (preset) draft = PRESETS[i].clone();
                    else editing = i;
                    render();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showExact(String value) {
        LinearLayout box = screen.column();
        box.setPadding(screen.dp(20), 0, screen.dp(20), 0);
        EditText field = new EditText(this);
        hexDialog = field;
        field.setId(R.id.theme_color_hex);
        field.setContentDescription(getText(R.string.theme_color_hex_label));
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setSelectAllOnFocus(true);
        field.setText(value);
        box.addView(field);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.theme_color_hex_label).setView(box)
                .setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null).create();
        dialog.setOnDismissListener(d -> hexDialog = null);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String input = field.getText().toString().trim();
            if (!input.matches("#?[a-fA-F0-9]{6}")) {
                field.setError(getText(R.string.theme_color_hex_error));
                return;
            }
            draft[editing] = Color.parseColor(input.startsWith("#") ? input : "#" + input);
            picker.setColor(draft[editing]);
            updatePreview();
            dialog.dismiss();
        });
        field.setOnEditorActionListener((v, action, e) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
    }

    private static final class Preview extends View {
        private final Keyboard keyboard;
        private final PaletteKeyPainter painter;
        private final Drawable[] tools = new Drawable[3];
        private final int toolsHeight;
        private KeyboardPalette palette;
        Preview(Context c) {
            super(c);
            try {
                KeyboardConfig language = KeyboardConfig.getKeyboard(c, KeyboardConfig.getCurrentKeyboard(c));
                LayoutConfig layout = LayoutConfig.getLayout(c, LayoutConfig.getCurrentLayout(c));
                int keys = language.latin && layout.layout > 0 ? layout.layout : language.qwerty;
                keyboard = new LatinKeyboard(c, keys);
            } catch (java.io.IOException | org.xmlpull.v1.XmlPullParserException e) {
                throw new IllegalStateException("Invalid keyboard layout resource", e);
            }
            toolsHeight = Math.round(36 * getResources().getDisplayMetrics().density);
            int[] icons = {R.drawable.km_tools_emoji, R.drawable.km_tools_copy, R.drawable.km_tools_paste};
            for (int i = 0; i < icons.length; i++) tools[i] = c.getDrawable(icons[i]).mutate();
            keyboard.setShifted(true);
            painter = new PaletteKeyPainter(c);
        }

        void setPalette(KeyboardPalette palette) {
            this.palette = palette;
            for (Drawable icon : tools) icon.setTint(palette.accent);
            setBackgroundColor(palette.deck);
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            if (palette == null) return;
            int w = keyboard.getMinWidth(), h = keyboard.getHeight() + toolsHeight;
            if (w <= 0 || h <= 0) return;
            float scale = Math.min((float) getWidth() / w, (float) getHeight() / h);
            c.save();
            c.translate((getWidth() - w * scale) / 2, (getHeight() - h * scale) / 2);
            c.scale(scale, scale);
            for (int i = 0; i < tools.length; i++) {
                Drawable icon = tools[i];
                int left = w * (2 * i + 1) / 6 - icon.getIntrinsicWidth() / 2;
                int top = (toolsHeight - icon.getIntrinsicHeight()) / 2;
                icon.setBounds(left, top, left + icon.getIntrinsicWidth(), top + icon.getIntrinsicHeight());
                icon.draw(c);
            }
            c.translate(0, toolsHeight);
            c.clipRect(0, 0, w, keyboard.getHeight());
            painter.draw(c, keyboard, palette);
            ArabicAlternates.drawHints(c, keyboard, palette.text, getResources().getDisplayMetrics().density);
            c.restore();
        }
    }
}
