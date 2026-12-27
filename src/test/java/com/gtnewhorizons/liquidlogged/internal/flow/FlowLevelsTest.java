package com.gtnewhorizons.liquidlogged.internal.flow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlowLevelsTest {

    @Test
    void lavaLosesTwoLevelsOutsideTheNether() {
        assertEquals(4, FlowLevels.fromSide(2, FlowLevels.step(true, false)));
        assertEquals(3, FlowLevels.fromSide(2, FlowLevels.step(true, true)));
        assertEquals(3, FlowLevels.fromSide(2, FlowLevels.step(false, false)));
        assertEquals(1, FlowLevels.fromSide(10, 2));
    }

    @Test
    void onlyVanillaUsesTheFallingBit() {
        assertTrue(FlowLevels.stronger(2, 8, true));
        assertFalse(FlowLevels.stronger(2, 8, false));
        assertTrue(FlowLevels.stronger(10, 7, false));
        assertFalse(FlowLevels.stronger(0, 8, true));
        assertFalse(FlowLevels.stronger(0, 1, false));
    }

    @Test
    void classicStopsAtItsConfiguredLimit() {
        assertEquals(4, FlowLevels.classic(3, 5));
        assertEquals(-1, FlowLevels.classic(4, 5));
        assertEquals(15, FlowLevels.classic(14, 16));
        assertEquals(-1, FlowLevels.classic(15, 16));
    }
}
