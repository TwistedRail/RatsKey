package com.ratskey.keyboard;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class EmojiRecentsTest {
    @Test public void movesExistingEntryToFrontAndPreservesExactVariant() {
        EmojiRecents recents = new EmojiRecents(3);
        recents.add("👍🏽"); recents.add("😀"); recents.add("👍🏽");
        assertEquals(Arrays.asList("👍🏽", "😀"), recents.values());
        recents.add("🤝"); recents.add("👍");
        assertEquals(Arrays.asList("👍", "🤝", "👍🏽"), recents.values());
        assertEquals(recents.values(), EmojiRecents.restore(3, recents.serialize()).values());
        recents.clear(); assertTrue(recents.values().isEmpty());
    }
}
