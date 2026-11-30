package com.ratskey.keyboard;

import java.util.ArrayList;
import java.util.List;

/** Bounded exact sequence history, populated only by successful explicit emoji selections. */
final class EmojiRecents {
    private final int limit;
    private final List<String> entries = new ArrayList<>();
    EmojiRecents(int limit) { this.limit = limit; }
    void add(String value) {
        if (value == null || value.isEmpty() || value.indexOf('\n') >= 0) return;
        entries.remove(value);
        entries.add(0, value);
        while (entries.size() > limit) entries.remove(entries.size() - 1);
    }
    List<String> values() { return new ArrayList<>(entries); }
    void clear() { entries.clear(); }
    String serialize() { return androidFreeJoin(entries); }
    private static String androidFreeJoin(List<String> list) {
        StringBuilder out = new StringBuilder();
        for (String s : list) { if (out.length() > 0) out.append('\n'); out.append(s); }
        return out.toString();
    }
    static EmojiRecents restore(int limit, String text) {
        EmojiRecents result = new EmojiRecents(limit);
        String[] values = text.split("\\n");
        for (int i = values.length - 1; i >= 0; i--) result.add(values[i]);
        return result;
    }
}
