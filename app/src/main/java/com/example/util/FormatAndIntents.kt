package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.OfferItem
import com.example.data.model.OrderLineItem
import com.example.data.model.TimeOfferItem
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object FormatAndJson {
    private val numberFmt = NumberFormat.getIntegerInstance(Locale.US)
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    private val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val arDateFmt = SimpleDateFormat("EEEE d MMMM", Locale.forLanguageTag("ar"))

    fun formatPrice(amount: Int): String = numberFmt.format(amount)

    fun formatPriceYr(amount: Int): String = "${formatPrice(amount)} YR"

    fun formatTime(timestamp: Long): String = timeFmt.format(Date(timestamp))

    fun todayKey(): String = dateKeyFmt.format(Date())

    fun dateKey(timestamp: Long): String = dateKeyFmt.format(Date(timestamp))

    fun formatArabicDate(timestamp: Long = System.currentTimeMillis()): String = arDateFmt.format(Date(timestamp))

    fun parseOrderItems(json: String): List<OrderLineItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                OrderLineItem(
                    name = obj.optString("name"),
                    price = obj.optInt("price", 0),
                    quantity = obj.optInt("qty", 1).coerceAtLeast(1)
                )
            }
        }.getOrElse { emptyList() }
    }

    fun serializeOrderItems(items: List<OrderLineItem>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject()
                    .put("name", it.name)
                    .put("price", it.price)
                    .put("qty", it.quantity)
            )
        }
        return arr.toString()
    }

    fun parseOffers(json: String): List<OfferItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = o.optString("title").trim()
                if (title.isEmpty()) null else OfferItem(title, o.optString("text").trim())
            }
        }.getOrElse { emptyList() }
    }

    fun serializeOffers(offers: List<OfferItem>): String {
        val arr = JSONArray()
        offers.forEach { arr.put(JSONObject().put("title", it.title).put("text", it.text)) }
        return arr.toString()
    }

    fun parseTimeOffers(json: String): List<TimeOfferItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = o.optString("title").trim()
                if (title.isEmpty()) null else TimeOfferItem(
                    fromHour = o.optInt("from", 0),
                    toHour = o.optInt("to", 24),
                    title = title,
                    text = o.optString("text").trim()
                )
            }
        }.getOrElse { emptyList() }
    }

    fun serializeTimeOffers(offers: List<TimeOfferItem>): String {
        val arr = JSONArray()
        offers.forEach {
            arr.put(
                JSONObject()
                    .put("from", it.fromHour)
                    .put("to", it.toHour)
                    .put("title", it.title)
                    .put("text", it.text)
            )
        }
        return arr.toString()
    }

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return r * c
    }

    fun estimateEtaMinutes(km: Double): Int = max(1, ((km / 25.0) * 60.0).roundToInt())

    fun normalizeDigits(input: String): String {
        val map = mapOf(
            '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
            '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
            '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
            '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9'
        )
        return buildString(input.length) {
            input.forEach { append(map[it] ?: it) }
        }
    }
}

object ExternalIntents {
    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        launchSafe(context, intent, "لا يوجد تطبيق هاتف متاح")
    }

    fun openWhatsApp(context: Context, whatsappNumber: String, text: String) {
        val clean = whatsappNumber.filter { it.isDigit() }
        val encoded = Uri.encode(text)
        val uri = if (clean.isNotEmpty()) {
            Uri.parse("https://wa.me/$clean?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        launchSafe(context, Intent(Intent.ACTION_VIEW, uri), "تعذر فتح واتساب")
    }

    fun sendSms(context: Context, phone: String, text: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", text)
        }
        launchSafe(context, intent, "لا يوجد تطبيق رسائل متاح")
    }

    fun openMapDirections(context: Context, lat: Double?, lng: Double?, address: String) {
        val dest = if (lat != null && lng != null) "$lat,$lng" else address
        val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(dest)}&travelmode=driving")
        launchSafe(context, Intent(Intent.ACTION_VIEW, uri), "تعذر فتح الخريطة")
    }

    fun sendEmailDraft(context: Context, toEmail: String, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(toEmail)}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        launchSafe(context, intent, "لا يوجد تطبيق بريد إلكتروني متاح")
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        launchSafe(context, Intent.createChooser(intent, title), "تعذر فتح قائمة المشاركة")
    }

    fun openUrl(context: Context, url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        launchSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(clean)), "تعذر فتح الرابط")
    }

    private fun launchSafe(context: Context, intent: Intent, fallbackMsg: String) {
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
        }
    }
}
