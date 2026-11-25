package com.aday.app

import com.aday.app.model.TimeSlotUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeSlotUtilsTest {

    @Test
    fun newestFirstIndexMappingIsReversed() {
        assertEquals(0, TimeSlotUtils.toNewestFirstListIndex(47))
        assertEquals(47, TimeSlotUtils.toNewestFirstListIndex(0))
        assertEquals(19, TimeSlotUtils.toNewestFirstListIndex(28))
    }

    @Test
    fun slotRangeLabelsFormatCorrectly() {
        assertEquals("00:00 - 00:30", TimeSlotUtils.slotRangeLabel(0))
        assertEquals("14:00 - 14:30", TimeSlotUtils.slotRangeLabel(28))
        assertEquals("23:30 - 24:00", TimeSlotUtils.slotRangeLabel(47))
    }

    @Test
    fun durationFormatsMinutesAndSeconds() {
        assertEquals("00:00", TimeSlotUtils.formatDuration(0L))
        assertEquals("00:34", TimeSlotUtils.formatDuration(34_000L))
        assertEquals("02:05", TimeSlotUtils.formatDuration(125_000L))
    }
}
