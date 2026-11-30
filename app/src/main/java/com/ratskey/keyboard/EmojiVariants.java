package com.ratskey.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Groups only documented skin-tone suffixes with an exact, unambiguous catalog name. */
final class EmojiVariants {
    private static final String TONE = "(?:light|medium-light|medium|medium-dark|dark) skin tone";
    private static final Pattern SUFFIX = Pattern.compile(": " + TONE + "(?:, " + TONE + ")*$");
    private final Map<String, List<String>> groups = new LinkedHashMap<>();
    private final Map<String, String> baseByValue = new LinkedHashMap<>();

    EmojiVariants(Map<String, String> names) {
        Map<String, String> byName = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : names.entrySet()) {
            String name = entry.getValue();
            if (byName.containsKey(name)) byName.put(name, null);
            else byName.put(name, entry.getKey());
        }
        for (Map.Entry<String, String> entry : names.entrySet()) {
            String value = entry.getKey();
            String name = entry.getValue();
            String stem = SUFFIX.matcher(name).replaceFirst("");
            String base = name.equals(stem) ? value : byName.get(stem);
            if (base == null) base = value;
            baseByValue.put(value, base);
            groups.computeIfAbsent(base, k -> new ArrayList<>()).add(value);
        }
    }

    List<String> bases() { return new ArrayList<>(groups.keySet()); }
    String base(String value) { return baseByValue.getOrDefault(value, value); }
    List<String> of(String value) {
        return groups.getOrDefault(base(value), Collections.singletonList(value));
    }
}
