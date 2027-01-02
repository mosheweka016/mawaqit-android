package com.mstudio.mawaqit.data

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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.mstudio.mawaqit.R
import java.io.File
import java.io.FileOutputStream

/**
 * Turns an ayah into a picture he can send to anyone: the text in the mushaf face on a dark card,
 * with the surah and ayah under it and the app name at the bottom.
 */
object AyahShare {

    private const val W = 1080
    private const val H = 1350

    fun render(context: Context, ayah: AyahRef): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                intArrayOf(Color.parseColor("#0B1219"), Color.parseColor("#13202B")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#2A3B4A")
        }
        canvas.drawRoundRect(RectF(48f, 48f, W - 48f, H - 48f), 40f, 40f, frame)

        val quran = ResourcesCompat.getFont(context, R.font.scheherazade_regular) ?: Typeface.DEFAULT
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quran
            textSize = if (ayah.text.length > 320) 52f else 62f
            color = Color.parseColor("#F2F5F8")
        }
        val layout = StaticLayout.Builder
            .obtain(ayah.text, 0, ayah.text.length, text, W - 240)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(android.text.TextDirectionHeuristics.RTL)
            .setLineSpacing(18f, 1f)
            .setIncludePad(true)
            .build()
        canvas.save()
        canvas.translate(120f, (H - layout.height) / 2f - 40f)
        layout.draw(canvas)
        canvas.restore()

        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
            textSize = 44f
            color = Color.parseColor("#D9B76C")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("سورة ${ayah.surahName} · آية ${ayah.ayah}", W / 2f, H - 220f, label)

        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 34f
            color = Color.parseColor("#9AA6B2")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("مواقيت", W / 2f, H - 140f, mark)
        return bmp
    }

    /** Saves the picture and opens the system share sheet with it. */
    fun share(context: Context, ayah: AyahRef) {
        val bmp = render(context, ayah)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "ayah-${ayah.surah}-${ayah.ayah}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "﴿${ayah.text}﴾\nسورة ${ayah.surahName} · آية ${ayah.ayah}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "شارك الآية").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
