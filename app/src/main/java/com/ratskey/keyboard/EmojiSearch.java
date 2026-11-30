package com.ratskey.keyboard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Offline search index with exact sequence code-point matching and stable catalog ordering. */
final class EmojiSearch {
    private static final Map<String, String> ALIASES = aliases();
    private final List<Row> rows = new ArrayList<>();
    private final EmojiVariants variants;

    EmojiSearch(Map<String, String> names, Map<String, String> categories, Map<String, String> annotations, EmojiVariants variants) {
        this.variants = variants;
        for (Map.Entry<String, String> entry : names.entrySet()) {
            String value = entry.getKey();
            String name = entry.getValue();
            String baseName = names.get(variants.base(value));
            String alias = ALIASES.get(baseName);
            String terms = annotations.get(value);
            String keywords = name + " " + categories.get(value) + " " + (alias == null ? "" : alias)
                    + " " + (terms == null ? "" : terms);
            StringBuilder code = new StringBuilder();
            for (int i = 0; i < value.length();) {
                int cp = value.codePointAt(i);
                if (code.length() > 0) code.append(' ');
                code.append(Integer.toHexString(cp));
                i += Character.charCount(cp);
            }
            rows.add(new Row(value, keywords.toLowerCase(Locale.ROOT), code.toString()));
        }
    }

    List<String> find(String query) {
        String normalized = query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String code = normalized.replace("u+", "").replace("0x", "");
        String[] words = normalized.split(" ");
        LinkedHashSet<String> found = new LinkedHashSet<>();
        for (Row row : rows) {
            boolean match = row.value.equals(query) || row.code.equals(code);
            if (!match) {
                match = true;
                for (String word : words) {
                    if (!row.keywords.contains(word)) { match = false; break; }
                }
            }
            if (match) found.add(variants.base(row.value));
        }
        return new ArrayList<>(found);
    }

    private static final class Row {
        final String value, keywords, code;
        Row(String value, String keywords, String code) {
            this.value = value; this.keywords = keywords; this.code = code;
        }
    }

    private static Map<String, String> aliases() {
        Map<String, String> map = new java.util.HashMap<>();
        map.put("thumbs up", "approve like yes okay ok");
        map.put("thumbs down", "disapprove dislike no");
        map.put("face with tears of joy", "lol laugh laughter funny");
        map.put("red heart", "love favorite like");
        map.put("grinning face", "happy smile");
        return map;
    }
}
