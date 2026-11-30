package com.ratskey.keyboard;

import org.junit.Test;
import java.util.LinkedHashMap;
import java.util.Arrays;
import static org.junit.Assert.*;

public class EmojiSearchTest {
    @Test public void searchesNamesAliasesCategoriesAndExactCodePoints() {
        LinkedHashMap<String,String> names = new LinkedHashMap<>();
        names.put("👍", "thumbs up");
        names.put("👍🏽", "thumbs up: medium skin tone");
        names.put("😀", "grinning face");
        LinkedHashMap<String,String> categories = new LinkedHashMap<>();
        categories.put("👍", "People & Body");
        categories.put("👍🏽", "People & Body");
        categories.put("😀", "Smileys & Emotion");
        LinkedHashMap<String,String> keywords = new LinkedHashMap<>();
        keywords.put("😀", "cheerful | grin");
        EmojiSearch search = new EmojiSearch(names, categories, keywords, new EmojiVariants(names));
        assertEquals(Arrays.asList("😀"), search.find("cheerful"));
        assertEquals(Arrays.asList("👍"), search.find("medium skin tone"));
        assertEquals(Arrays.asList("👍"), search.find("U+1F44D U+1F3FD"));
        assertEquals(Arrays.asList("👍"), search.find("approve"));
        assertEquals(Arrays.asList("😀"), search.find("emotion"));
    }
}
