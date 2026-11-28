package com.ratskey.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

/** A real editor window allows the selected IME (including RatsKey) to compose the emote. */
public final class CustomEmoteActivity extends Activity {
    static List<String> savedEmotes(Context context) {
        List<String> result = new ArrayList<>(preferences(context).getStringSet("entries", Collections.emptySet()));
        Collections.sort(result);
        return result;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("custom_emotes", MODE_PRIVATE);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int inset = Math.round(20 * getResources().getDisplayMetrics().density);
        form.setPadding(inset, inset, inset, inset);
        scroll.addView(form);
        // Honor system bars on edge-to-edge Android versions.
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }
        TextView title = new TextView(this);
        title.setText(R.string.km_picker_add);
        title.setTextSize(22);
        form.addView(title);
        EditText input = new EditText(this);
        input.setId(android.R.id.edit);
        input.setSingleLine(true);
        input.setPrivateImeOptions("com.ratskey.keyboard.CUSTOM_EMOTE_EDITOR");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setHint(R.string.km_picker_hint);
        form.addView(input);
        title.setLabelFor(input.getId());
        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.END);
        form.addView(buttons);
        Button cancel = new Button(this);
        cancel.setText(android.R.string.cancel);
        cancel.setOnClickListener(v -> finish());
        buttons.addView(cancel);
        Button save = new Button(this);
        save.setText(R.string.km_picker_save);
        save.setOnClickListener(v -> save(input));
        buttons.addView(save);
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            save(input);
            return true;
        });
        setContentView(scroll);
        input.requestFocus();
    }

    private void save(EditText input) {
        String emote = input.getText().toString();
        if (emote.trim().isEmpty()) {
            input.setError(getText(R.string.km_picker_empty));
            return;
        }
        SharedPreferences preferences = preferences(this);
        Set<String> entries = new HashSet<>(preferences.getStringSet("entries", Collections.emptySet()));
        entries.add(emote);
        preferences.edit().putStringSet("entries", entries).apply();
        finish();
    }
}
