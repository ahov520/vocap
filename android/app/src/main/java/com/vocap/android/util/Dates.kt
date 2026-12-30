package com.vocap.android.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun today(): String = LocalDate.now(zone).toString() // yyyy-MM-dd

    fun ymd(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toString()

    fun todayDisplay(): String {
        val d = LocalDate.now(zone)
        return "${d.monthValue}/${d.dayOfMonth}"
    }

    fun weekLabel(date: String): String {
        return try {
            val d = LocalDate.parse(date)
            when (d.dayOfWeek.value) {
                1 -> "周一"; 2 -> "周二"; 3 -> "周三"; 4 -> "周四"; 5 -> "周五"; 6 -> "周六"; else -> "周日"
            }
        } catch (e: Exception) {
            ""
        }
    }

    fun weekLetter(date: String): String {
        return try {
            val d = LocalDate.parse(date)
            "一二三四五六日".substring(d.dayOfWeek.value - 1, d.dayOfWeek.value)
        } catch (e: Exception) {
            ""
        }
    }

    fun dayOfMonth(date: String): Int = try {
        LocalDate.parse(date).dayOfMonth
    } catch (e: Exception) {
        0
    }

    fun endOfToday(): Long {
        val d = LocalDate.now(zone)
        return d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    }

    /** 从今天往回数 n 天（不含今天），返回 yyyy-MM-dd 列表，按时间升序。 */
    fun lastDates(n: Int): List<String> {
        val today = LocalDate.now(zone)
        return (n - 1 downTo 0).map { today.minusDays(it.toLong()).toString() }
    }

    fun plusDays(date: String, days: Long): String = LocalDate.parse(date).plusDays(days).toString()

    fun prevDay(date: String): String = LocalDate.parse(date).minusDays(1).toString()

    fun formatSeconds(totalSec: Int): String {
        val m = totalSec / 60
        return if (m < 60) "${m}分钟" else "${m / 60}小时${m % 60}分"
    }
}
