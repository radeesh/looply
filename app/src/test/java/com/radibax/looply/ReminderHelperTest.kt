package com.radibax.looply

import com.radibax.looply.receiver.ReminderHelper
import com.radibax.looply.ui.components.formatOrdinal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ReminderHelperTest {

    @Test
    fun testCalculateNextTrigger_Monthly_Simple() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        // Request monthly trigger on the 15th at 9:00
        val nextTrigger = ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 15, now)
        
        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.JANUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(15, resultCalendar.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, resultCalendar.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_NextMonth() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 20, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        // Request monthly trigger on the 15th (already passed this month)
        val nextTrigger = ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 15, now)
        
        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.FEBRUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(15, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_Clamping() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 31, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        // Request monthly trigger on the 31st. Next month is Feb 2024 (leap year).
        // Feb has 29 days in 2024.
        val nextTrigger = ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 31, now)
        
        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.FEBRUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(29, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Quarterly() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        // Request quarterly trigger on the 1st
        // Jan is month 0. 3 - (0 % 3) = 3 -> April
        val nextTrigger = ReminderHelper.calculateNextTrigger("Quarterly", 8, 0, 1, now)
        
        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.APRIL, resultCalendar.get(Calendar.MONTH))
        assertEquals(1, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_SemiAnnual() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.FEBRUARY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        // Request semi-annual trigger on the 1st
        // Feb is month 1. 6 - (1 % 6) = 5 -> July
        val nextTrigger = ReminderHelper.calculateNextTrigger("Semi-Annual", 8, 0, 1, now)
        
        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.JULY, resultCalendar.get(Calendar.MONTH))
        assertEquals(1, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Quarterly_CurrentQuarterUpcoming() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        val nextTrigger = ReminderHelper.calculateNextTrigger("Quarterly", 9, 0, 15, now)

        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.JANUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(15, resultCalendar.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, resultCalendar.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testCalculateNextTrigger_Quarterly_ClampingFromEndOfMonth() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 31, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        val nextTrigger = ReminderHelper.calculateNextTrigger("Quarterly", 9, 0, 31, now)

        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.APRIL, resultCalendar.get(Calendar.MONTH))
        assertEquals(30, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_SemiAnnual_CurrentHalfUpcoming() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        val nextTrigger = ReminderHelper.calculateNextTrigger("Semi-Annual", 9, 0, 15, now)

        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(Calendar.JANUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(15, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_SemiAnnual_WrapsYear() {
        val calendar = Calendar.getInstance().apply {
            set(2024, Calendar.JULY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis

        val nextTrigger = ReminderHelper.calculateNextTrigger("Semi-Annual", 8, 0, 1, now)

        val resultCalendar = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        assertEquals(2025, resultCalendar.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, resultCalendar.get(Calendar.MONTH))
        assertEquals(1, resultCalendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Daily_TodayAndTomorrow() {
        val morning = Calendar.getInstance().apply {
            set(2024, Calendar.MAY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val laterToday = Calendar.getInstance().apply {
            timeInMillis = ReminderHelper.calculateNextTrigger("Daily", 9, 30, null, morning)
        }
        assertEquals(10, laterToday.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, laterToday.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, laterToday.get(Calendar.MINUTE))

        val tomorrow = Calendar.getInstance().apply {
            timeInMillis = ReminderHelper.calculateNextTrigger("Daily", 7, 0, null, morning)
        }
        assertEquals(11, tomorrow.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, tomorrow.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testCalculateNextTrigger_Weekly() {
        // 2024-05-08 is a Wednesday
        val wednesday = Calendar.getInstance().apply {
            set(2024, Calendar.MAY, 8, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val upcomingFriday = Calendar.getInstance().apply {
            timeInMillis = ReminderHelper.calculateNextTrigger("Weekly", 9, 0, null, wednesday, Calendar.FRIDAY)
        }
        assertEquals(10, upcomingFriday.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.FRIDAY, upcomingFriday.get(Calendar.DAY_OF_WEEK))

        val nextMonday = Calendar.getInstance().apply {
            timeInMillis = ReminderHelper.calculateNextTrigger("Weekly", 9, 0, null, wednesday, Calendar.MONDAY)
        }
        assertEquals(13, nextMonday.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.MONDAY, nextMonday.get(Calendar.DAY_OF_WEEK))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_NonLeapFebClamping() {
        val now = calendarMillis(2025, Calendar.JANUARY, 31, 10, 0)
        val result = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 31, now))
        assertEquals(2025, result.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, result.get(Calendar.MONTH))
        assertEquals(28, result.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_May31ToJune30() {
        val now = calendarMillis(2024, Calendar.MAY, 31, 10, 0)
        val result = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 31, now))
        assertEquals(Calendar.JUNE, result.get(Calendar.MONTH))
        assertEquals(30, result.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_YearWrap() {
        val now = calendarMillis(2024, Calendar.DECEMBER, 20, 8, 0)
        val result = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 15, now))
        assertEquals(2025, result.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, result.get(Calendar.MONTH))
        assertEquals(15, result.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Monthly_NullAndOutOfRangeDay() {
        val now = calendarMillis(2024, Calendar.JUNE, 10, 8, 0)

        val nullDay = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, null, now))
        assertEquals(Calendar.JULY, nullDay.get(Calendar.MONTH))
        assertEquals(1, nullDay.get(Calendar.DAY_OF_MONTH))

        val zeroDay = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 0, now))
        assertEquals(Calendar.JULY, zeroDay.get(Calendar.MONTH))
        assertEquals(1, zeroDay.get(Calendar.DAY_OF_MONTH))

        val overDay = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 9, 0, 45, now))
        assertEquals(Calendar.JUNE, overDay.get(Calendar.MONTH))
        assertEquals(30, overDay.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_Quarterly_MidQuarterAndYearWrap() {
        // Feb 10, target 15 -> Jan 15 already passed, so next quarter is Apr 15
        val febNow = calendarMillis(2024, Calendar.FEBRUARY, 10, 8, 0)
        val aprResult = calendarOf(ReminderHelper.calculateNextTrigger("Quarterly", 9, 0, 15, febNow))
        assertEquals(Calendar.APRIL, aprResult.get(Calendar.MONTH))
        assertEquals(15, aprResult.get(Calendar.DAY_OF_MONTH))

        // May 15 at exact trigger time -> advances to July 15
        val mayExact = calendarMillis(2024, Calendar.MAY, 15, 9, 0)
        val julResult = calendarOf(ReminderHelper.calculateNextTrigger("Quarterly", 9, 0, 15, mayExact))
        assertEquals(Calendar.JULY, julResult.get(Calendar.MONTH))
        assertEquals(15, julResult.get(Calendar.DAY_OF_MONTH))

        // Nov 10, target 1 -> wraps to Jan 1 next year
        val novNow = calendarMillis(2024, Calendar.NOVEMBER, 10, 8, 0)
        val janNextYear = calendarOf(ReminderHelper.calculateNextTrigger("Quarterly", 8, 0, 1, novNow))
        assertEquals(2025, janNextYear.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, janNextYear.get(Calendar.MONTH))
        assertEquals(1, janNextYear.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_SemiAnnual_SecondHalfUpcomingAndWrap() {
        val julUpcoming = calendarMillis(2024, Calendar.JULY, 10, 8, 0)
        val julResult = calendarOf(ReminderHelper.calculateNextTrigger("Semi-Annual", 9, 0, 15, julUpcoming))
        assertEquals(2024, julResult.get(Calendar.YEAR))
        assertEquals(Calendar.JULY, julResult.get(Calendar.MONTH))
        assertEquals(15, julResult.get(Calendar.DAY_OF_MONTH))

        val augPassed = calendarMillis(2024, Calendar.AUGUST, 10, 8, 0)
        val janNextYear = calendarOf(ReminderHelper.calculateNextTrigger("Semi-Annual", 9, 0, 15, augPassed))
        assertEquals(2025, janNextYear.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, janNextYear.get(Calendar.MONTH))
        assertEquals(15, janNextYear.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testCalculateNextTrigger_ExactBoundaryAndClearsSubMinutes() {
        val exact = calendarMillis(2024, Calendar.MAY, 10, 8, 0)
        val daily = calendarOf(ReminderHelper.calculateNextTrigger("Daily", 8, 0, null, exact))
        assertEquals(11, daily.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, daily.get(Calendar.SECOND))
        assertEquals(0, daily.get(Calendar.MILLISECOND))

        val monthly = calendarOf(ReminderHelper.calculateNextTrigger("Monthly", 8, 0, 10, exact))
        assertEquals(Calendar.JUNE, monthly.get(Calendar.MONTH))
        assertEquals(10, monthly.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, monthly.get(Calendar.SECOND))
        assertEquals(0, monthly.get(Calendar.MILLISECOND))
    }

    @Test
    fun testCalculateNextTrigger_Weekly_SameDayBoundariesAndNullDay() {
        // 2024-05-08 is a Wednesday
        val wedMorning = calendarMillis(2024, Calendar.MAY, 8, 8, 0)

        val sameDayLater = calendarOf(
            ReminderHelper.calculateNextTrigger("Weekly", 9, 0, null, wedMorning, Calendar.WEDNESDAY)
        )
        assertEquals(8, sameDayLater.get(Calendar.DAY_OF_MONTH))

        val sameDayExact = calendarOf(
            ReminderHelper.calculateNextTrigger("Weekly", 8, 0, null, wedMorning, Calendar.WEDNESDAY)
        )
        assertEquals(15, sameDayExact.get(Calendar.DAY_OF_MONTH))

        val nullDay = calendarOf(
            ReminderHelper.calculateNextTrigger("Weekly", 7, 0, null, wedMorning, null)
        )
        assertEquals(15, nullDay.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.WEDNESDAY, nullDay.get(Calendar.DAY_OF_WEEK))
    }

    @Test
    fun testFormatOrdinal() {
        assertEquals("0th", formatOrdinal(0))
        assertEquals("1st", formatOrdinal(1))
        assertEquals("2nd", formatOrdinal(2))
        assertEquals("3rd", formatOrdinal(3))
        assertEquals("4th", formatOrdinal(4))
        assertEquals("10th", formatOrdinal(10))
        assertEquals("11th", formatOrdinal(11))
        assertEquals("12th", formatOrdinal(12))
        assertEquals("13th", formatOrdinal(13))
        assertEquals("14th", formatOrdinal(14))
        assertEquals("20th", formatOrdinal(20))
        assertEquals("21st", formatOrdinal(21))
        assertEquals("22nd", formatOrdinal(22))
        assertEquals("23rd", formatOrdinal(23))
        assertEquals("24th", formatOrdinal(24))
        assertEquals("31st", formatOrdinal(31))
        assertEquals("101st", formatOrdinal(101))
        assertEquals("111th", formatOrdinal(111))
        assertEquals("112th", formatOrdinal(112))
        assertEquals("113th", formatOrdinal(113))
        assertEquals("121st", formatOrdinal(121))
    }

    private fun calendarMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun calendarOf(timeInMillis: Long): Calendar {
        return Calendar.getInstance().apply {
            this.timeInMillis = timeInMillis
        }
    }
}
