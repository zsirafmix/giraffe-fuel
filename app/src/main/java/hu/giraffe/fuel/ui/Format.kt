package hu.giraffe.fuel.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hu = Locale("hu", "HU")

fun fmtFt(value: Long): String = "%,d Ft".format(hu, value).replace(',', ' ')
fun fmtKm(value: Long): String = "%,d km".format(hu, value).replace(',', ' ')
fun fmtNum(value: Double, decimals: Int = 2): String =
    "%,.${decimals}f".format(hu, value).replace(',', ' ').replace('.', ',')
fun fmtDate(ms: Long): String = SimpleDateFormat("yyyy. MM. dd.", hu).format(Date(ms))
fun fmtDateTime(ms: Long): String = SimpleDateFormat("yyyy. MM. dd. HH:mm", hu).format(Date(ms))
fun fmtMonth(key: String): String {
    val parts = key.split("-")
    if (parts.size != 2) return key
    val months = listOf("jan.", "feb.", "márc.", "ápr.", "máj.", "jún.", "júl.", "aug.", "szept.", "okt.", "nov.", "dec.")
    val m = parts[1].toIntOrNull()?.minus(1) ?: return key
    return "${parts[0].takeLast(2)} ${months.getOrElse(m) { key }}"
}

/** Felhasználói számbevitel: tizedesvessző és szóköz ezres elválasztó is elfogadott. */
fun parseUserDouble(text: String): Double? =
    text.trim().replace(" ", "").replace("\u00A0", "").replace(",", ".").toDoubleOrNull()

fun parseUserLong(text: String): Long? =
    text.trim().replace(" ", "").replace("\u00A0", "").toLongOrNull()
        ?: parseUserDouble(text)?.let { Math.round(it) }
