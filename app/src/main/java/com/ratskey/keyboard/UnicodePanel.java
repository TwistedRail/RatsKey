package com.ratskey.keyboard;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CursorAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The query pad edits only this panel. The host app retains its original InputConnection. */
final class UnicodePanel extends LinearLayout {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final KeyboardPalette palette;
    private final UnicodeGlyphs glyphs;
    private final KeyboardPicker.Actions actions;
    private final ViewGroup.LayoutParams fill = new LayoutParams(-1, 0, 1);
    private UnicodeCatalog catalog;
    private CursorAdapter adapter;
    private String filter = "block:Mathematical Operators";
    private String filterLabel = "Mathematical Operators";
    private String query = "";
    private String draft = "";
    private boolean editing, numbers, shifted;
    private int generation;
    private TextView draftView;
    private GridView grid;
    private TextView message;
    private PopupMenu altMenu;

    UnicodePanel(Context context, KeyboardPalette palette, KeyboardPicker.Actions actions) {
        super(context);
        this.palette = palette;
        this.actions = actions;
        glyphs = new UnicodeGlyphs(context);
        setOrientation(VERTICAL);
        setBackgroundColor(palette.deck);
    }

    void browse() {
        editing = false;
        clearViews();
        int request = generation;
        LinearLayout bar = bar();
        Button find = button(query.isEmpty() ? "Search Unicode" : query, this::edit);
        find.setContentDescription("Search Unicode");
        bar.addView(find, weighted(1.3f));
        Button alt = button("Alt codes", null);
        alt.setOnClickListener(v -> altCodes(v));
        bar.addView(alt, weighted(0.8f));
        Button groups = button((query.isEmpty() ? filterLabel : "Browse") + " ▾", this::filters);
        groups.setContentDescription("Browse Unicode blocks");
        bar.addView(groups, weight());

        message = label("Loading characters…", 13);
        message.setGravity(Gravity.CENTER);
        addView(message, fill);
        grid = new GridView(getContext());
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(54));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(dp(2));
        grid.setHorizontalSpacing(dp(2));
        grid.setCacheColorHint(palette.deck);
        grid.setOnItemClickListener((parent, view, pos, id) -> insert((int) id));
        grid.setOnItemLongClickListener((parent, view, pos, id) -> {
            Cursor row = (Cursor) parent.getItemAtPosition(pos);
            details((int) id, row.getString(1));
            return true;
        });
        View gridArea = PickerScrollBar.beside(grid, palette);
        gridArea.setVisibility(GONE);
        addView(gridArea, fill);
        String text = query, group = filter;
        WORKER.execute(() -> {
            try {
                UnicodeCatalog data = UnicodeCatalog.open(getContext().getApplicationContext());
                Cursor rows = data.find(text, group);
                try { rows.getCount(); } catch (RuntimeException error) { rows.close(); throw error; }
                main.post(() -> {
                    if (request != generation) { rows.close(); return; }
                    catalog = data;
                    adapter = tiles(rows, text.isEmpty() ? group : "");
                    grid.setAdapter(adapter);
                    boolean empty = rows.getCount() == 0;
                    message.setText("No matching characters");
                    message.setVisibility(empty ? VISIBLE : GONE);
                    gridArea.setVisibility(empty ? GONE : VISIBLE);
                });
            } catch (Exception error) {
                android.util.Log.e("RatsKeyUnicode", "Cannot load Unicode catalog", error);
                main.post(() -> {
                    if (request == generation) message.setText("Could not load Unicode. Tap Search Unicode to retry.");
                });
            }
        });
    }

    private CursorAdapter tiles(Cursor rows, String group) {
        return new CursorAdapter(getContext(), rows, 0) {
            @Override public View newView(Context context, Cursor cursor, ViewGroup parent) {
                LinearLayout cell = new LinearLayout(context);
                cell.setOrientation(VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setLayoutParams(new AbsListView.LayoutParams(-1, dp(51)));
                TextView glyph = label("", 24);
                glyph.setSingleLine(true);
                glyph.setGravity(Gravity.CENTER);
                cell.addView(glyph, new LayoutParams(-1, 0, 1));
                TextView code = label("", 9);
                code.setGravity(Gravity.CENTER);
                code.setSingleLine(true);
                code.setTextColor(palette.accent);
                cell.addView(code, new LayoutParams(-1, -2));
                return cell;
            }
            @Override public void bindView(View view, Context context, Cursor row) {
                LinearLayout cell = (LinearLayout) view;
                int cp = row.getInt(0);
                String code = UnicodeCatalog.code(cp);
                TextView glyph = (TextView) cell.getChildAt(0);
                glyphs.bind(glyph, cp, 24);
                TextView caption = (TextView) cell.getChildAt(1);
                if (row.getColumnCount() > 2) {
                    caption.setText(group.equals("win") ? String.format(Locale.ROOT, "Alt+%04d", row.getInt(2))
                            : "Alt+" + row.getInt(2));
                } else {
                    caption.setText(code);
                }
                caption.setVisibility(TextUtils.equals(glyph.getText(), caption.getText()) ? GONE : VISIBLE);
                cell.setContentDescription(code + " " + row.getString(1));
            }
        };
    }

    private void insert(int cp) { actions.onInsert(new String(Character.toChars(cp))); }

    private void details(int cp, String name) {
        clearViews();
        int request = generation;
        LinearLayout buttons = bar();
        buttons.addView(button("Back", this::browse), weight());
        buttons.addView(button("Insert", () -> insert(cp)), weight());
        ScrollView scroll = new ScrollView(getContext());
        addView(scroll, fill);
        LinearLayout body = new LinearLayout(getContext());
        body.setPadding(dp(9), dp(4), dp(9), dp(4));
        body.setOrientation(VERTICAL);
        scroll.addView(body);
        body.addView(label(UnicodeCatalog.code(cp) + "  " + name, 16));
        TextView facts = label("", 14);
        body.addView(facts);
        WORKER.execute(() -> {
            String info = catalog.details(cp);
            main.post(() -> { if (request == generation) facts.setText(info); });
        });
    }

    private void altCodes(View anchor) {
        altMenu = new PopupMenu(getContext(), anchor);
        altMenu.getMenu().add(0, 0, 0, "IBM CP437 · Alt+n");
        altMenu.getMenu().add(0, 1, 1, "Windows CP1252 · Alt+0nnn");
        altMenu.setOnMenuItemClickListener(item -> {
            filter = item.getItemId() == 0 ? "oem" : "win";
            filterLabel = item.getItemId() == 0 ? "IBM CP437" : "Windows CP1252";
            query = "";
            browse();
            return true;
        });
        altMenu.setOnDismissListener(menu -> altMenu = null);
        altMenu.show();
    }

    private void filters() {
        if (catalog == null) return;
        clearViews();
        int request = generation;
        LinearLayout navigation = bar();
        navigation.addView(button("Back", this::browse), weight());
        navigation.addView(label("Blocks and categories", 14), weight());
        ListView list = new ListView(getContext());
        list.setCacheColorHint(palette.deck);
        addView(PickerScrollBar.beside(list, palette), fill);
        WORKER.execute(() -> {
            List<String> names = new ArrayList<>(), keys = new ArrayList<>();
            names.add("All characters"); keys.add("all");
            names.add("Alt codes · IBM CP437"); keys.add("oem");
            names.add("Alt codes · Windows CP1252"); keys.add("win");
            for (String cat : UnicodeCatalog.CATEGORIES) {
                names.add(cat.substring(3) + " · " + cat.substring(0, 2));
                keys.add("cat:" + cat.substring(0, 2));
            }
            for (String block : catalog.blocks()) { names.add(block); keys.add("block:" + block); }
            main.post(() -> {
                if (request != generation) return;
                list.setAdapter(new ArrayAdapter<String>(getContext(), android.R.layout.simple_list_item_1, names) {
                    @Override public View getView(int pos, View old, ViewGroup parent) {
                        TextView text = (TextView) super.getView(pos, old, parent);
                        text.setTextColor(palette.text);
                        return text;
                    }
                });
                list.setOnItemClickListener((parent, view, pos, id) -> {
                    filter = keys.get(pos); filterLabel = names.get(pos);
                    query = "";
                    browse();
                });
            });
        });
    }

    private void edit() {
        draft = query;
        editing = true;
        shifted = false;
        numbers = false;
        drawPad();
    }

    private void drawPad() {
        clearViews();
        LinearLayout bar = bar();
        draftView = label("", 14);
        draftView.setSingleLine(true);
        draftView.setGravity(Gravity.CENTER_VERTICAL);
        draftView.setEllipsize(TextUtils.TruncateAt.START);
        draftView.setHint("Name, U+, Alt+ or \\LaTeX");
        draftView.setHintTextColor(palette.accent);
        draftView.setContentDescription("Unicode search query");
        bar.addView(draftView, weight());
        draftView.setText(draft);
        Button clear = button("Clear", () -> { draft = ""; updateDraft(); });
        clear.setContentDescription("Clear search");
        bar.addView(clear);
        String[] lines = numbers ? new String[]{"1234567890", "+-{}[]()#=", "\\/.,;:'!?@"}
                : new String[]{"qwertyuiop", "asdfghjkl", "zxcvbnm"};
        for (String chars : lines) {
            LinearLayout row = padRow();
            for (int i = 0; i < chars.length(); i++) {
                String value = chars.substring(i, i + 1);
                if (shifted) value = value.toUpperCase(Locale.ROOT);
                final String key = value;
                row.addView(button(key, () -> append(key)), weight());
            }
        }
        LinearLayout bottom = padRow();
        bottom.addView(button(numbers ? "ABC" : "123", () -> { numbers = !numbers; drawPad(); }), weight());
        Button shift = button("⇧", () -> { shifted = !shifted; numbers = false; drawPad(); });
        shift.setContentDescription("Shift");
        shift.setSelected(shifted);
        bottom.addView(shift, weight());
        bottom.addView(button("Space", () -> append(" ")), weighted(1.4f));
        Button del = button("⌫", this::delete);
        del.setContentDescription("Delete");
        bottom.addView(del, weight());
        bottom.addView(button("Search", this::submit), weighted(1.5f));
    }

    private LinearLayout padRow() {
        LinearLayout row = new LinearLayout(getContext());
        addView(row, new LayoutParams(-1, 0, 1));
        return row;
    }

    private void append(String text) {
        if (draft.length() + text.length() > 96) return;
        draft += text;
        if (shifted && !numbers) { shifted = false; drawPad(); } else updateDraft();
    }

    private void updateDraft() { draftView.setText(draft); }

    private void delete() {
        if (!draft.isEmpty()) draft = draft.substring(0, draft.offsetByCodePoints(draft.length(), -1));
        updateDraft();
    }

    private void submit() { query = draft.trim(); browse(); }

    boolean handleKey(KeyEvent event) {
        if (!editing || event.getAction() != KeyEvent.ACTION_DOWN) return false;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: submit(); return true;
            case KeyEvent.KEYCODE_DEL: delete(); return true;
            case KeyEvent.KEYCODE_ESCAPE: case KeyEvent.KEYCODE_BACK: browse(); return true;
            default:
                int cp = event.getUnicodeChar();
                if (cp <= 0 || !Character.isValidCodePoint(cp) || Character.isISOControl(cp)) return false;
                append(new String(Character.toChars(cp)));
                return true;
        }
    }

    private void clearViews() {
        generation++;
        if (altMenu != null) altMenu.dismiss();
        if (adapter != null) { adapter.changeCursor(null); adapter = null; }
        removeAllViews();
    }

    void release() { editing = false; clearViews(); }

    private LinearLayout bar() {
        LinearLayout bar = new LinearLayout(getContext());
        bar.setGravity(Gravity.CENTER_VERTICAL);
        addView(bar, new LayoutParams(-1, dp(38)));
        return bar;
    }

    private TextView label(String text, int size) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(palette.text);
        view.setIncludeFontPadding(false);
        return view;
    }

    private Button button(String text, Runnable click) {
        Button button = new Button(getContext(), null, android.R.attr.borderlessButtonStyle);
        StateListDrawable states = new StateListDrawable();
        GradientDrawable pressed = new GradientDrawable();
        pressed.setCornerRadius(dp(8));
        pressed.setColor(palette.pressed);
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{android.R.attr.state_focused}, pressed);
        states.addState(new int[]{}, new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        button.setBackground(states);
        button.setText(text);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(palette.accent);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setSingleLine();
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinimumHeight(0);
        button.setMinHeight(0);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setEllipsize(TextUtils.TruncateAt.END);
        if (click != null) button.setOnClickListener(v -> click.run());
        return button;
    }

    private LayoutParams weight() { return weighted(1f); }
    private LayoutParams weighted(float value) { return new LayoutParams(0, -1, value); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
