package com.ratskey.keyboard;
import org.junit.Test;
import static org.junit.Assert.*;
public class RadialSelectionTest {
    @Test public void centerAndTargetsAndCancellation() {
        RadialSelection ring = new RadialSelection(100, 100, 60, 9);
        assertEquals(0, ring.select(100, 100));
        for (int i = 1; i < 9; i++) assertEquals(i, ring.select(ring.x(i), ring.y(i)));
        assertEquals(-1, ring.select(300, 300));
    }
}
