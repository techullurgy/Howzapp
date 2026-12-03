package com.techullurgy.howzapp.core.ui.videoeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrimRangeTest {

    @Test
    fun `the initial range is the whole video or its first allowed part`() {
        assertEquals(TrimRange(0, 12_000), TrimRange.initial(12_000, maxDurationMs = 30_000))
        assertEquals(TrimRange(0, 30_000), TrimRange.initial(95_000, maxDurationMs = 30_000))
    }

    @Test
    fun `moving the start keeps the length within the limits`() {
        val range = TrimRange(10_000, 20_000)
        assertEquals(TrimRange(0, 20_000), range.withStart(-5_000, minMs = 1_000, maxMs = 30_000))
        assertEquals(TrimRange(19_000, 20_000), range.withStart(25_000, minMs = 1_000, maxMs = 30_000))
        assertEquals(TrimRange(15_000, 20_000), range.withStart(2_000, minMs = 1_000, maxMs = 5_000))
    }

    @Test
    fun `moving the end stays inside the video and the limits`() {
        val range = TrimRange(10_000, 20_000)
        assertEquals(TrimRange(10_000, 40_000), range.withEnd(90_000, videoDurationMs = 60_000, minMs = 1_000, maxMs = 30_000))
        assertEquals(TrimRange(10_000, 25_000), range.withEnd(90_000, videoDurationMs = 25_000, minMs = 1_000, maxMs = 30_000))
        assertEquals(TrimRange(10_000, 11_000), range.withEnd(0, videoDurationMs = 60_000, minMs = 1_000, maxMs = 30_000))
    }

    @Test
    fun `shifting keeps the length and stays inside the video`() {
        val range = TrimRange(10_000, 20_000)
        assertEquals(TrimRange(15_000, 25_000), range.shiftedBy(5_000, videoDurationMs = 60_000))
        assertEquals(TrimRange(50_000, 60_000), range.shiftedBy(90_000, videoDurationMs = 60_000))
        assertEquals(TrimRange(0, 10_000), range.shiftedBy(-90_000, videoDurationMs = 60_000))
    }

    @Test
    fun `a range covering the video needs no trimming`() {
        assertTrue(TrimRange(0, 20_000).coversWhole(20_000))
        assertFalse(TrimRange(0, 19_000).coversWhole(20_000))
    }
}
