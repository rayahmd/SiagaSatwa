package id.siagasatwa.core.data.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Kode tampilan SS-YYMMDD-NNNN. */
object DisplayCode {
    fun generate(timeMillis: Long, sequenceOfDay: Int): String =
        "SS-" + SimpleDateFormat("yyMMdd", Locale.US).format(Date(timeMillis)) + "-" + String.format(Locale.US, "%04d", sequenceOfDay)

    fun startOfDay(timeMillis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
