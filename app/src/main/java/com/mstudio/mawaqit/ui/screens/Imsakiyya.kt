package com.mstudio.mawaqit.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.data.Hijri
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Ramadan
import com.mstudio.mawaqit.data.Store
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * The Ramadan imsakiyya as one image the user can send on WhatsApp or post as a story.
 * Drawn from the same prayer times the app shows for his city.
 */
object Imsakiyya {

    private const val W = 1080
    private const val H = 1920

    fun share(context: Context) {
        val f = build(context) ?: return
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, "ابعت الإمساكية").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
        }
    }

    fun build(context: Context): File? = try {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, W.toFloat(), H.toFloat(),
                intArrayOf(Color.parseColor("#07130F"), Color.parseColor("#0B231B"), Color.parseColor("#07130F")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val amiri = try {
            ResourcesCompat.getFont(context, R.font.amiri_bold)
        } catch (t: Throwable) {
            null
        } ?: Typeface.DEFAULT_BOLD

        val gold = Color.parseColor("#D9B76C")
        val green = Color.parseColor("#3FA97F")
        val white = Color.parseColor("#EEF3F8")
        val dim = Color.parseColor("#95A3B4")

        fun paint(size: Float, color: Int, align: Paint.Align = Paint.Align.RIGHT, tf: Typeface? = null): Paint =
            Paint().apply {
                isAntiAlias = true
                textSize = size
                this.color = color
                textAlign = align
                typeface = tf ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

        // header
        canvas.drawText("إمساكية رمضان", W - 60f, 150f, paint(78f, gold, Paint.Align.RIGHT, amiri))
        canvas.drawText("١٤٤٨ هـ", W - 60f, 215f, paint(46f, white, Paint.Align.RIGHT, amiri))
        canvas.drawText(Store.cityLabel, W - 60f, 275f, paint(38f, dim))
        canvas.drawText("مواقيت", 60f, 150f, paint(38f, green, Paint.Align.LEFT))

        canvas.drawLine(60f, 320f, W - 60f, 320f, Paint().apply { color = Color.parseColor("#26FFFFFF"); strokeWidth = 2f })

        // table header
        val cols = floatArrayOf(W - 90f, W - 260f, W - 470f, W - 660f, W - 860f)
        val head = paint(34f, green)
        canvas.drawText("اليوم", cols[0], 385f, head)
        canvas.drawText("التاريخ", cols[1], 385f, head)
        canvas.drawText("الإمساك", cols[2], 385f, head)
        canvas.drawText("الفجر", cols[3], 385f, head)
        canvas.drawText("المغرب", cols[4], 385f, head)

        val rowPaint = paint(32f, white)
        val rowDim = paint(30f, dim)
        val rowGold = paint(32f, gold)
        val days = Ramadan.totalDays()
        val startY = 440f
        val step = (H - startY - 130f) / days

        for (i in 1..days) {
            val date: LocalDate = Ramadan.start.plusDays((i - 1).toLong())
            val y = startY + (i - 1) * step
            if (i % 2 == 0) {
                canvas.drawRoundRect(
                    RectF(50f, y - step * 0.78f, W - 50f, y + step * 0.22f), 16f, 16f,
                    Paint().apply { color = Color.parseColor("#0DFFFFFF") }
                )
            }
            canvas.drawText(arabicDigits(i.toString()), cols[0], y, rowGold)
            val hijriDay = Hijri.parts(date).first
            val weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ar-EG"))
            canvas.drawText("$hijriDay $weekday", cols[1], y, rowDim)
            canvas.drawText(PrayerTimes.format12(Ramadan.imsakHour(date)), cols[2], y, rowPaint)
            canvas.drawText(PrayerTimes.format12(Ramadan.times(date).fajr), cols[3], y, rowPaint)
            canvas.drawText(PrayerTimes.format12(Ramadan.iftarHour(date)), cols[4], y, rowPaint)
        }

        canvas.drawText("مواقيت — مواقيت الصلاة والأذكار والقرآن", W / 2f, H - 60f, paint(30f, dim, Paint.Align.CENTER))

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "mawaqit-imsakiyya-1448.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        file
    } catch (t: Throwable) {
        null
    }

    private fun arabicDigits(s: String): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return s.map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
    }
}
