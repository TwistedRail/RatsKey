package com.ratskey.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

/** One entry point for immutable built-ins and independent editable profiles. */
public final class ThemeManagerActivity extends Activity {
    private ThemeProfileStore store;
    private SettingsScreen screen;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); store = new ThemeProfileStore(this);
        screen = new SettingsScreen(this, R.string.theme_manager_title, true); screen.scrollBody();
    }
    @Override protected void onResume() { super.onResume(); render(); }
    private void render() {
        screen.body.removeAllViews();
        screen.section(R.string.theme_manager_builtin);
        String active = ThemeConfig.getCurrentTheme(this);
        for (String theme : ThemeConfig.getThemes(this)) {
            if (KeyboardPalette.CUSTOM.equals(theme)) continue;
            String title = theme;
            try { title = ThemeConfig.getTheme(this, theme).label; } catch (Exception ignored) {}
            final String label = title;
            boolean selected = theme.equals(active);
            screen.row(label, selected ? "Active · Built-in" : "Built-in", null, () ->
                    new AlertDialog.Builder(this).setTitle(label).setItems(new String[]{"Activate", "Duplicate and edit"}, (d, which) -> {
                        if (which == 0) { ThemeConfig.setCurrentTheme(this, theme); render(); }
                        else edit(store.create(label + " copy", store.builtIn(theme)));
                    }).show());
        }
        screen.section(R.string.theme_manager_profiles);
        for (String id : store.ids()) {
            boolean selected = id.equals(store.activeId());
            KeyboardPalette p = store.palette(id);
            TextView swatch = screen.text(selected ? "✓" : "●", 24, p.accent);
            screen.row(store.name(id), selected ? "Active · Custom profile" : "Custom profile", swatch, () -> options(id));
        }
        screen.row("+ Add custom profile", "Create an independent theme", null, () -> nameDialog("New profile", "Custom " + (store.ids().size()+1), name -> edit(store.create(name, KeyboardPalette.graphite(this)))));
    }
    private void options(String id) {
        new AlertDialog.Builder(this).setTitle(store.name(id)).setItems(new String[]{"Activate", "Edit", "Rename", "Duplicate", "Delete"}, (d, which) -> {
            switch (which) {
                case 0: store.activate(id); render(); break;
                case 1: edit(id); break;
                case 2: nameDialog("Rename profile", store.name(id), name -> { store.rename(id, name); render(); }); break;
                case 3: edit(store.duplicate(id)); break;
                case 4: new AlertDialog.Builder(this).setTitle("Delete " + store.name(id) + "?")
                        .setMessage("This removes only this profile. If active, Graphite will be selected.")
                        .setPositiveButton("Delete", (dialog, w) -> { store.delete(id); render(); })
                        .setNegativeButton(android.R.string.cancel, null).show(); break;
            }
        }).show();
    }
    private interface NameAction { void run(String name); }
    private void nameDialog(String title, String value, NameAction action) {
        EditText input = new EditText(this); input.setSingleLine(true); input.setText(value); input.selectAll();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setView(input)
                .setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null).create();
        dialog.show(); dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim(); if (name.isEmpty()) { input.setError("Enter a profile name"); return; }
            action.run(name); dialog.dismiss();
        });
    }
    private void edit(String id) { startActivity(new Intent(this, ThemeColorsActivity.class).putExtra(ThemeProfileStore.EXTRA_PROFILE, id)); }
}
