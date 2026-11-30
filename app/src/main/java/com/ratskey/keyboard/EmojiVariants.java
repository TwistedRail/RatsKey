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
    private static final Pattern TONE_DESCRIPTOR = Pattern.compile(TONE);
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
            String stem = withoutToneDescriptors(name);
            String base = name.equals(stem) ? value : byName.get(stem);
            if (base == null) base = value;
            base = neutralBase(base, names, byName);
            base = relationshipBase(value, name, base, byName);
            baseByValue.put(value, base);
            List<String> group = groups.get(base);
            if (group == null) { group = new ArrayList<>(); groups.put(base, group); }
            group.add(value);
        }
    }

    private static String withoutToneDescriptors(String name) {
        int colon = name.indexOf(": ");
        if (colon < 0) return name;
        StringBuilder result = new StringBuilder(name.substring(0, colon));
        boolean first = true;
        for (String descriptor : name.substring(colon + 2).split(", ")) {
            if (TONE_DESCRIPTOR.matcher(descriptor).matches()) continue;
            result.append(first ? ": " : ", ").append(descriptor);
            first = false;
        }
        return result.toString();
    }

    private static String relationshipBase(String value, String name, String fallback, Map<String, String> byName) {
        String family = null;
        if (name.startsWith("couple with heart:") && value.contains("\u200d❤️\u200d")) family = "couple with heart";
        else if (name.startsWith("kiss:") && value.contains("\u200d❤️\u200d💋\u200d")) family = "kiss";
        else if (name.startsWith("family:") && value.contains("\u200d")) family = "family";
        else if (name.equals("men holding hands") || name.startsWith("men holding hands:")
                || name.equals("women holding hands") || name.startsWith("women holding hands:")
                || name.equals("woman and man holding hands") || name.startsWith("woman and man holding hands:")) family = "people holding hands";
        String candidate = family == null ? null : byName.get(family);
        return candidate == null ? fallback : candidate;
    }

    private static String neutralBase(String value, Map<String, String> names, Map<String, String> byName) {
        String name = names.get(value);
        if (name == null || !(name.startsWith("man ") || name.startsWith("woman "))) return value;
        String stem = name.substring(name.indexOf(' ') + 1);
        String neutral = value.replace("\u200d\u2640\ufe0f", "").replace("\u200d\u2642\ufe0f", "");
        if (neutral.equals(value) && (value.startsWith("👨\u200d") || value.startsWith("👩\u200d"))) {
            neutral = "🧑" + value.substring(2);
        }
        if (neutral.equals(value)) return value;
        for (String candidateName : new String[]{"person " + stem, stem}) {
            String candidate = byName.get(candidateName);
            if (candidate != null && candidate.replace("\ufe0f", "").equals(neutral.replace("\ufe0f", ""))) {
                return candidate;
            }
        }
        return value;
    }

    List<String> bases() { return new ArrayList<>(groups.keySet()); }
    String base(String value) { String base = baseByValue.get(value); return base == null ? value : base; }
    List<String> of(String value) {
        List<String> group = groups.get(base(value));
        return group == null ? Collections.singletonList(value) : Collections.unmodifiableList(group);
    }
}
