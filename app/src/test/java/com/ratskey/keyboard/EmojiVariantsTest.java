package com.ratskey.keyboard;

import org.junit.Test;
import java.util.Arrays;
import java.util.LinkedHashMap;
import static org.junit.Assert.*;

public class EmojiVariantsTest {
    @Test public void groupsOnlyNamedVariantsAndPreservesExactSequences() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("👍", "thumbs up");
        names.put("👍🏽", "thumbs up: medium skin tone");
        names.put("🤝", "handshake");
        names.put("🫱🏻‍🫲🏿", "handshake: light skin tone, dark skin tone");
        names.put("👨‍👩‍👧", "family: man, woman, girl");
        names.put("👨‍👩‍👦", "family: man, woman, boy");
        EmojiVariants variants = new EmojiVariants(names);
        assertEquals(Arrays.asList("👍", "🤝", "👨‍👩‍👧", "👨‍👩‍👦"), variants.bases());
        assertEquals(Arrays.asList("👍", "👍🏽"), variants.of("👍"));
        assertEquals(Arrays.asList("🤝", "🫱🏻‍🫲🏿"), variants.of("🤝"));
    }
    @Test public void groupsOnlyStructuralGenderVariants() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("🏃", "person running");
        names.put("🏃‍♀️", "woman running");
        names.put("🏃🏽‍♀️", "woman running: medium skin tone");
        names.put("🧑‍⚕️", "health worker");
        names.put("👨‍⚕️", "man health worker");
        names.put("👨‍🍳", "man health worker impostor");
        EmojiVariants variants = new EmojiVariants(names);
        assertEquals(Arrays.asList("🏃", "🏃‍♀️", "🏃🏽‍♀️"), variants.of("🏃"));
        assertEquals(Arrays.asList("🧑‍⚕️", "👨‍⚕️"), variants.of("🧑‍⚕️"));
        assertEquals("👨‍🍳", variants.base("👨‍🍳"));
    }
    @Test public void everyPackagedEntryIsReachableExactlyOnce() throws Exception {
        java.nio.file.Path file = java.nio.file.Paths.get("src/main/assets/emoji/catalog.tsv");
        if (!java.nio.file.Files.exists(file)) file = java.nio.file.Paths.get("app/src/main/assets/emoji/catalog.tsv");
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        for (String line : java.nio.file.Files.readAllLines(file, java.nio.charset.StandardCharsets.UTF_8)) {
            String[] fields = line.split("\t", 3);
            names.put(fields[1], fields[2]);
        }
        EmojiVariants variants = new EmojiVariants(names);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (String base : variants.bases()) {
            assertTrue(variants.of(base).contains(base));
            if (base.codePointCount(0, base.length()) > 1) {
                assertFalse("Tone variant exposed in grid: " + names.get(base),
                        base.codePoints().anyMatch(cp -> cp >= 0x1f3fb && cp <= 0x1f3ff));
            }
            for (String value : variants.of(base)) assertTrue(seen.add(value));
        }
        assertEquals(names.keySet(), seen);
    }
    @Test public void mixedToneCouplesAndKissesShareOneBaseTile() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("💑", "couple with heart");
        names.put("👩🏻‍❤️‍👩🏿", "couple with heart: woman, woman, light skin tone, dark skin tone");
        names.put("💏", "kiss");
        names.put("🧑🏽‍❤️‍💋‍🧑🏼", "kiss: person, person, medium skin tone, medium-light skin tone");
        EmojiVariants variants = new EmojiVariants(names);
        assertEquals(Arrays.asList("💑", "💏"), variants.bases());
        assertEquals(Arrays.asList("💑", "👩🏻‍❤️‍👩🏿"), variants.of("💑"));
        assertEquals(Arrays.asList("💏", "🧑🏽‍❤️‍💋‍🧑🏼"), variants.of("💏"));
    }
    @Test public void keepsStandaloneModifiersAndUnmatchedVariants() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("🏽", "medium skin tone");
        names.put("👍🏽", "thumbs up: medium skin tone");
        assertEquals(Arrays.asList("🏽", "👍🏽"), new EmojiVariants(names).bases());
    }
}
