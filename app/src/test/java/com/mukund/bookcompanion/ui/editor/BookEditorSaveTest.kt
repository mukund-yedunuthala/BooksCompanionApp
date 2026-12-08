package com.mukund.bookcompanion.ui.editor

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The editor must not leave the screen until the database write has finished. */
@OptIn(ExperimentalCoroutinesApi::class)
class BookEditorSaveTest {

    @Test
    fun onDone_waitsForTheWriteToFinish() = runTest {
        val write = launch { delay(100) }
        var done = false

        afterCompletion(write) { done = true }

        advanceTimeBy(50)
        assertFalse(done)

        advanceUntilIdle()
        assertTrue(done)
    }
}
