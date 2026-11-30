package com.ratskey.keyboard;
import org.junit.Test;
import static org.junit.Assert.*;
public class ThemeGradientTest {
    @Test public void roundTripsIndependentStopsAndGeometry() {
        ThemeGradient gradient = ThemeGradient.solid(0xff112233).mode(ThemeGradient.RADIAL).continuous(true)
                .geometry(125, 20, 80, 110).color(1,0x88445566).add().color(1,0xffabcdef).position(1,36);
        ThemeGradient restored=ThemeGradient.decode(gradient.encode(),0);
        assertEquals(gradient,restored); assertArrayEquals(new int[]{0,36,100},restored.positions);
        assertEquals(0x88445566,restored.colors[2]);
        assertEquals(gradient,gradient.reverse().reverse());
    }
    @Test public void removesStopsAndRejectsMalformedStoredData() {
        ThemeGradient g=ThemeGradient.solid(5).mode(ThemeGradient.LINEAR).add();
        assertEquals(2,g.remove(1).colors.length); assertEquals(3,g.colors.length);
        assertEquals(ThemeGradient.solid(9),ThemeGradient.decode("broken",9));
        assertEquals(0, g.position(1,-1).positions[1]);
    }
}
