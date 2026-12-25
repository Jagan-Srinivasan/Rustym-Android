package com.rustym.mobile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun newerPatchWins() {
        assertTrue(Updater.isNewer("v1.1.3", "1.1.2"))
        assertTrue(Updater.isNewer("1.1.3", "v1.1.2"))
    }

    @Test fun sameVersionIsNotNewer() {
        assertFalse(Updater.isNewer("v1.1.2", "1.1.2"))
        assertFalse(Updater.isNewer("1.1.2", "v1.1.2"))
    }

    @Test fun olderVersionIsNotNewer() {
        assertFalse(Updater.isNewer("v1.0.9", "1.1.0"))
        assertFalse(Updater.isNewer("v1.1.1", "1.1.2"))
    }

    @Test fun majorAndMinorCompare() {
        assertTrue(Updater.isNewer("v2.0.0", "1.9.9"))
        assertTrue(Updater.isNewer("v1.2", "1.1.9"))
        assertFalse(Updater.isNewer("v1.1", "1.1.1"))
    }
}
