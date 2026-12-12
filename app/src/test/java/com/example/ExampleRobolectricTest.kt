package com.example

import com.example.data.SavedScreenRepository
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pure JVM sequential naming verification tests for imported HTML screens
 * (kept free of remote Robolectric runtime jar downloads for offline environments).
 */
class ExampleRobolectricTest {

    @Test
    fun savedScreenNumbering_incrementsSequentiallyAndAvoidsDuplicatesAfterDelete() {
        assertEquals(1, SavedScreenRepository.nextSequentialNumber(emptyList(), storedCounter = 1))
        assertEquals(2, SavedScreenRepository.nextSequentialNumber(listOf(1), storedCounter = 2))
        assertEquals(3, SavedScreenRepository.nextSequentialNumber(listOf(1, 2), storedCounter = 3))
        // Deleting middle screen (2) yields Screen 4 next instead of duplicating Screen 3
        assertEquals(4, SavedScreenRepository.nextSequentialNumber(listOf(1, 3), storedCounter = 4))
        // Deleting all screens resets sequence cleanly back to Screen 1
        assertEquals(1, SavedScreenRepository.nextSequentialNumber(emptyList(), storedCounter = 4))
        assertEquals("Screen 2", SavedScreenRepository.formatScreenLabel(2))
    }
}
