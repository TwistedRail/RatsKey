package com.ratskey.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.inputmethodservice.Keyboard;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Replaces the visible keys while browsing. Each entry is committed as one complete string. */
final class KeyboardPicker extends LinearLayout {
    interface Actions {
        boolean onInsert(String text);
        boolean canRecordEmojiRecent();
        void onClose();
        void onAddEmote();
        View createQueryKeyboard(PickerQueryKeyboard.TextSink append, Runnable delete, Runnable submit);
    }

    private final KeyboardPalette palette;
    private final GridView grid;
    private final Button searchButton;
    private final LinearLayout header;
    private final LinearLayout recentRow;
    private final EmojiRecents recents;
    private final android.content.SharedPreferences recentPrefs;
    private LinearLayout emojiQueryPanel;
    private String emojiQuery = "", emojiDraft = "";
    private final View gridArea;
    private final Button emoteTab;
    private final Button emojiTab;
    private final Button unicodeTab;
    private final Actions actions;
    private UnicodePanel unicodePanel;
    private boolean unicode;
    private final ImageButton categoryButton;
    private final ImageButton addButton;
    private final String[] categoryNames;
    private final EmojiCatalog catalog;
    private final List<String> legacyEmotes = new ArrayList<>();
    private boolean emotes;
    private int group = -1;
    private PopupMenu categoryMenu;
    private PopupMenu variantMenu;

    KeyboardPicker(Context context, Actions actions) {
        super(context);
        this.actions = actions;
        palette = KeyboardPalette.active(context);
        categoryNames = getResources().getStringArray(R.array.km_tools_category_names);
        catalog = EmojiCatalog.get(context);
        recentPrefs = context.getSharedPreferences("emoji_recents", Context.MODE_PRIVATE);
        recents = EmojiRecents.restore(24, recentPrefs.getString("values", ""));
        readLegacyEmotes(R.xml.kbd_emo1);
        readLegacyEmotes(R.xml.kbd_emo2);
        setOrientation(VERTICAL);
        setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        setBackground(GradientPaint.background(palette.deck,palette.deckGradient));
        setPadding(dp(4), 0, dp(4), 0);
        header = new LinearLayout(context);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));

        ImageButton back = icon(R.drawable.km_picker_keyboard, getResources().getString(R.string.km_tools_back));
        header.addView(back, new LayoutParams(dp(48), dp(48)));
        back.setOnClickListener(v -> actions.onClose());
        emoteTab = tab(R.string.km_picker_emotes);
        emojiTab = tab(R.string.km_tools_emoji);
        header.addView(emoteTab, new LayoutParams(0, dp(44), 1.25f));
        header.addView(emojiTab, new LayoutParams(0, dp(44), 1));
        unicodeTab = tab(R.string.km_picker_unicode);
        header.addView(unicodeTab, new LayoutParams(0, dp(44), 1));
        unicodeTab.setOnClickListener(v -> showUnicode());
        emoteTab.setOnClickListener(v -> showEmotes());
        emojiTab.setOnClickListener(v -> showEmoji());
        addButton = icon(R.drawable.km_picker_add, getResources().getString(R.string.km_picker_add));
        addButton.setOnClickListener(v -> actions.onAddEmote());
        header.addView(addButton, new LayoutParams(dp(48), dp(48)));
        categoryButton = icon(R.drawable.km_tools_categories, "");
        categoryButton.setOnClickListener(v -> chooseCategory());
        header.addView(categoryButton, new LayoutParams(dp(48), dp(48)));

        searchButton = tab(R.string.km_tools_emoji);
        searchButton.setText("Search emoji");
        searchButton.setBackgroundTintList(null);
        searchButton.setBackground(surface(palette.key));
        searchButton.setTextColor(palette.accent);
        searchButton.setOnClickListener(v -> editEmojiQuery());
        addView(searchButton, new LayoutParams(-1, dp(36)));
        recentRow = new LinearLayout(context);
        recentRow.setGravity(Gravity.CENTER_VERTICAL);
        addView(recentRow, new LayoutParams(-1, dp(42)));
        grid = new GridView(context);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setGravity(Gravity.CENTER);
        grid.setPadding(dp(2), dp(2), dp(2), dp(4));
        grid.setHorizontalSpacing(dp(3));
        grid.setVerticalSpacing(dp(3));
        grid.setOnItemClickListener((parent, item, position, id) ->
                select((String) parent.getItemAtPosition(position), !emotes));
        grid.setOnItemLongClickListener((parent, item, position, id) -> !emotes &&
                showVariants(item, (String) parent.getItemAtPosition(position)));
        gridArea = PickerScrollBar.beside(grid, palette);
        addView(gridArea, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        refresh();
    }

    private boolean showVariants(View anchor, String base) {
        List<String> variants = catalog.variants.of(base);
        if (variants.size() < 2) return false;
        variantMenu = new PopupMenu(getContext(), anchor);
        for (int i = 0; i < variants.size(); i++) {
            String value = variants.get(i);
            variantMenu.getMenu().add(0, i, i, value + "  " + catalog.names.get(value));
        }
        variantMenu.setOnMenuItemClickListener(option -> {
            select(variants.get(option.getItemId()), true);
            return true;
        });
        variantMenu.setOnDismissListener(menu -> variantMenu = null);
        variantMenu.show();
        return true;
    }

    private void readLegacyEmotes(int layout) {
        // Resolve android:keyLabel exactly as the original Keyboard and sendLabel path do.
        for (Keyboard.Key key : new Keyboard(getContext(), layout).getKeys()) {
            if (key.codes != null && key.codes.length > 0 && key.codes[0] <= -300
                    && key.codes[0] > -400 && key.label != null) {
                legacyEmotes.add(key.label.toString());
            }
        }
    }

    void showEmotes() {
        unicode = false;
        emotes = true;
        refresh();
    }

    void showEmoji() {
        unicode = false;
        emotes = false;
        refresh();
    }

    void showUnicode() {
        unicode = true;
        emotes = false;
        if (unicodePanel == null) {
            unicodePanel = new UnicodePanel(getContext(), palette, actions, editing ->
                    header.setVisibility(editing ? GONE : VISIBLE));
            addView(unicodePanel, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        }
        refresh();
    }

    void endSession() {
        if (categoryMenu != null) categoryMenu.dismiss();
        if (variantMenu != null) variantMenu.dismiss();
        if (unicodePanel != null) unicodePanel.endSession();
        if (emojiQueryPanel != null) { removeView(emojiQueryPanel); emojiQueryPanel = null; }
        emojiQuery = "";
        emojiDraft = "";
        header.setVisibility(VISIBLE);
    }

    boolean handleUnicodeKey(KeyEvent event) {
        return unicode && unicodePanel != null && unicodePanel.handleKey(event);
    }

    void refresh() {
        header.setVisibility(VISIBLE);
        if (emojiQueryPanel != null) {
            removeView(emojiQueryPanel);
            emojiQueryPanel = null;
        }
        searchButton.setVisibility(emotes || unicode ? GONE : VISIBLE);
        refreshRecents();
        searchButton.setText(emojiQuery.isEmpty() ? "Search emoji" : emojiQuery + "  ▾");
        styleTab(unicodeTab, unicode);
        styleTab(emoteTab, emotes);
        styleTab(emojiTab, !emotes && !unicode);
        addButton.setVisibility(emotes ? VISIBLE : GONE);
        categoryButton.setVisibility(emotes || unicode ? GONE : VISIBLE);
        gridArea.setVisibility(unicode ? GONE : VISIBLE);
        if (unicodePanel != null) {
            unicodePanel.setVisibility(unicode ? VISIBLE : GONE);
            if (unicode) {
                unicodePanel.browse();
                return;
            }
            unicodePanel.release();
        }
        String category = group < 0 ? getResources().getString(R.string.km_picker_all) : categoryNames[group];
        describe(categoryButton, getResources().getString(R.string.km_tools_categories, category));
        List<String> entries;
        if (emotes) {
            LinkedHashSet<String> unique = new LinkedHashSet<>(CustomEmoteActivity.savedEmotes(getContext()));
            unique.addAll(legacyEmotes);
            entries = new ArrayList<>(unique);
        } else {
            entries = emojiQuery.isEmpty()
                    ? (group < 0 ? catalog.all : catalog.groups.get(group))
                    : catalog.search.find(emojiQuery);
        }
        grid.setColumnWidth(dp(emotes ? 96 : 46));
        grid.setAdapter(new EntryAdapter(entries, emotes));
        grid.setSelection(0);
    }

    private void select(String value, boolean emoji) {
        if (actions.onInsert(value) && emoji && actions.canRecordEmojiRecent()) {
            recents.add(value);
            saveRecents();
            refreshRecents();
        }
    }

    private void saveRecents() {
        recentPrefs.edit().putString("values", recents.serialize()).apply();
    }

    private void refreshRecents() {
        recentRow.removeAllViews();
        boolean show = emojiQueryPanel == null && !emotes && !unicode && actions.canRecordEmojiRecent() && !recents.values().isEmpty();
        recentRow.setVisibility(show ? VISIBLE : GONE);
        if (!show) return;
        Button clear = new Button(getContext());
        clear.setText("Clear recents");
        clear.setTextSize(10);
        clear.setOnClickListener(v -> { recents.clear(); saveRecents(); refreshRecents(); });
        recentRow.addView(clear, new LayoutParams(-2, -1));
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(getContext());
        recentRow.addView(scroll, new LayoutParams(0, -1, 1));
        LinearLayout tiles = new LinearLayout(getContext());
        scroll.addView(tiles);
        for (String value : recents.values()) {
            if (!catalog.names.containsKey(value)) continue;
            TextView tile = new TextView(getContext());
            tile.setGravity(Gravity.CENTER);
            tile.setTypeface(catalog.font);
            tile.setTextSize(24);
            tile.setText(value);
            tile.setContentDescription(catalog.names.get(value));
            tile.setOnClickListener(v -> select(value, true));
            tiles.addView(tile, new LayoutParams(dp(42), -1));
        }
    }

    private void editEmojiQuery() {
        if (emojiQueryPanel != null) return;
        emojiDraft = emojiQuery;
        header.setVisibility(GONE);
        gridArea.setVisibility(GONE);
        searchButton.setVisibility(GONE);
        recentRow.setVisibility(GONE);
        emojiQueryPanel = new LinearLayout(getContext());
        emojiQueryPanel.setOrientation(VERTICAL);
        addView(emojiQueryPanel, new LayoutParams(-1, 0, 1));
        PickerSearchBar bar = new PickerSearchBar(getContext(), palette, "Emoji search", actions::onClose);
        emojiQueryPanel.addView(bar, new LayoutParams(-1, dp(48)));
        Runnable update = () -> {
            bar.query(emojiDraft);
            bar.clearResults();
            if (emojiDraft.trim().isEmpty()) return;
            List<String> matches = catalog.search.find(emojiDraft);
            for (int i = 0; i < Math.min(80, matches.size()); i++) {
                String value = matches.get(i);
                TextView tile = bar.result(value, catalog.names.get(value), () -> select(value, true));
                tile.setTypeface(catalog.font);
                tile.setOnLongClickListener(v -> showVariants(v, value));
            }
        };
        Runnable submit = () -> { emojiQuery = emojiDraft.trim(); refresh(); };
        View keys = actions.createQueryKeyboard(value -> {
            if (emojiDraft.length() + value.length() <= 96) emojiDraft += value;
            update.run();
        }, () -> {
            if (!emojiDraft.isEmpty()) emojiDraft = emojiDraft.substring(0, emojiDraft.offsetByCodePoints(emojiDraft.length(), -1));
            update.run();
        }, submit);
        update.run();
        emojiQueryPanel.addView(keys, new LayoutParams(-1, 0, 1));
    }

    private void chooseCategory() {
        categoryMenu = new PopupMenu(getContext(), categoryButton);
        categoryMenu.getMenu().add(1, 0, 0, R.string.km_picker_all);
        for (int i = 0; i < categoryNames.length; i++) {
            categoryMenu.getMenu().add(1, i + 1, i + 1, categoryNames[i]);
        }
        categoryMenu.getMenu().setGroupCheckable(1, true, true);
        categoryMenu.getMenu().findItem(group + 1).setChecked(true);
        categoryMenu.setOnMenuItemClickListener(item -> {
            group = item.getItemId() - 1;
            emojiQuery = "";
            refresh();
            return true;
        });
        categoryMenu.setOnDismissListener(menu -> categoryMenu = null);
        categoryMenu.show();
    }

    private Button tab(int label) {
        Button button = new Button(getContext());
        button.setText(label);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setAllCaps(false);
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(3), 0, dp(3), 0);
        return button;
    }

    private void styleTab(Button tab, boolean selected) {
        tab.setSelected(selected);
        tab.setTextColor(selected ? palette.accent : palette.text);
        tab.setBackground(surface(selected ? palette.key : palette.deck));
    }

    private ImageButton icon(int drawable, String description) {
        ImageButton button = new ImageButton(getContext());
        button.setImageResource(drawable);
        button.setColorFilter(palette.accent);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(surface(palette.deck));
        describe(button, description);
        return button;
    }

    private void describe(View view, String text) {
        view.setContentDescription(text);
        if (Build.VERSION.SDK_INT >= 26) view.setTooltipText(text);
    }

    private RippleDrawable surface(int base) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(base);
        bg.setCornerRadius(dp(8));
        return new RippleDrawable(ColorStateList.valueOf(palette.pressed), bg, null);
    }

    private final class EntryAdapter extends BaseAdapter {
        private final List<String> entries;
        private final boolean textEmotes;
        EntryAdapter(List<String> entries, boolean textEmotes) {
            this.entries = entries;
            this.textEmotes = textEmotes;
        }
        @Override public int getCount() { return entries.size(); }
        @Override public String getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View recycled, ViewGroup parent) {
            TextView tile = (TextView) recycled;
            if (tile == null) {
                tile = new TextView(getContext());
                tile.setLayoutParams(new AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(2), 0, dp(2), 0);
                tile.setIncludeFontPadding(false);
                tile.setSingleLine(true);
                tile.setEllipsize(TextUtils.TruncateAt.END);
                tile.setTextColor(palette.text);
                tile.setTextSize(textEmotes ? 16 : 24);
                tile.setTextDirection(TEXT_DIRECTION_LTR);
                tile.setBackground(surface(textEmotes ? palette.key : palette.deck));
            }
            String value = entries.get(position);
            tile.setTypeface(textEmotes ? Typeface.DEFAULT : catalog.font);
            tile.setContentDescription(textEmotes ? value : catalog.names.get(value));
            tile.setText(value);
            return tile;
        }
    }

    @Override protected void onDetachedFromWindow() {
        if (categoryMenu != null) categoryMenu.dismiss();
        if (variantMenu != null) variantMenu.dismiss();
        if (unicodePanel != null) unicodePanel.release();
        super.onDetachedFromWindow();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
