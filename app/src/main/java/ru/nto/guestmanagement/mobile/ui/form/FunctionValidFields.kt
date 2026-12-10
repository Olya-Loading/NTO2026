package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.uuuu")
    .withResolverStyle(ResolverStyle.STRICT)

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
    .withResolverStyle(ResolverStyle.STRICT)


private val API_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:00")

fun parseDate(text: String): LocalDate? {
    return try {
        LocalDate.parse(text.trim(), DATE_FORMAT)
    } catch (e: Exception) {
        null
    }
}

fun parseTime(text: String): LocalTime? {
    return try {
        LocalTime.parse(text.trim(), TIME_FORMAT)
    } catch (e: Exception) {
        null
    }
}
fun formatForApi(date: LocalDate, time: LocalTime): String {
    return LocalDateTime.of(date, time).format(API_FORMAT)
}