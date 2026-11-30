package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Typeface;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Offline, ordered Unicode sequences. A tile always commits the exact catalog string. */
final class EmojiCatalog {
    private static EmojiCatalog instance;
    final List<String> all = new ArrayList<>();
    final List<List<String>> groups = new ArrayList<>();
    final Map<String, String> names = new LinkedHashMap<>();
    final Typeface font;
    final EmojiVariants variants;
    final EmojiSearch search;

    static synchronized EmojiCatalog get(Context context) {
        if (instance == null) instance = new EmojiCatalog(context);
        return instance;
    }

    private EmojiCatalog(Context context) {
        String[] categories = context.getResources().getStringArray(R.array.km_tools_category_names);
        int count = categories.length;
        Map<String, String> categoryByValue = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) groups.add(new ArrayList<>());
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("emoji/catalog.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] item = line.split("\t", 3);
                all.add(item[1]);
                groups.get(Integer.parseInt(item[0])).add(item[1]);
                names.put(item[1], item[2]);
                categoryByValue.put(item[1], categories[Integer.parseInt(item[0])]);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read packaged emoji catalog", e);
        }
        variants = new EmojiVariants(names);
        Map<String, String> annotations = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("emoji/keywords.tsv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", 2);
                if (fields.length == 2) annotations.put(fields[0], fields[1]);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read packaged emoji keywords", e);
        }
        search = new EmojiSearch(names, categoryByValue, annotations, variants);
        all.retainAll(variants.bases());
        for (List<String> group : groups) group.retainAll(all);
        font = Typeface.createFromAsset(context.getAssets(), "emoji/NotoColorEmoji.ttf");
    }
}
