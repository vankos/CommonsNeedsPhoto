package com.example.commonsneedsphoto.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MapRotationTest {

    @Test
    fun normalizationKeepsOneFullTurn() {
        assertEquals(0f, normalizeOrientation(0f), 0.001f)
        assertEquals(90f, normalizeOrientation(90f), 0.001f)
        assertEquals(0f, normalizeOrientation(360f), 0.001f)
        assertEquals(90f, normalizeOrientation(450f), 0.001f)
        assertEquals(5f, normalizeOrientation(725f), 0.001f)
    }

    @Test
    fun normalizationTurnsNegativeAnglesForward() {
        assertEquals(270f, normalizeOrientation(-90f), 0.001f)
        assertEquals(0f, normalizeOrientation(-360f), 0.001f)
        assertEquals(355f, normalizeOrientation(-365f), 0.001f)
    }

    @Test
    fun shortestDeltaStaysWithinHalfATurn() {
        assertEquals(0f, shortestAngleDelta(0f, 0f), 0.001f)
        assertEquals(10f, shortestAngleDelta(0f, 10f), 0.001f)
        assertEquals(-10f, shortestAngleDelta(0f, 350f), 0.001f)
        assertEquals(20f, shortestAngleDelta(350f, 10f), 0.001f)
        assertEquals(-20f, shortestAngleDelta(10f, 350f), 0.001f)
        assertEquals(180f, shortestAngleDelta(0f, 180f), 0.001f)
    }
}
