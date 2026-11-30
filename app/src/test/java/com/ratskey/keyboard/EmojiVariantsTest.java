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
    @Test public void keepsStandaloneModifiersAndUnmatchedVariants() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("🏽", "medium skin tone");
        names.put("👍🏽", "thumbs up: medium skin tone");
        assertEquals(Arrays.asList("🏽", "👍🏽"), new EmojiVariants(names).bases());
    }
}
