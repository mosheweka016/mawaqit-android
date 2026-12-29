package com.mstudio.mawaqit

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

/**
 * Plain-View crash screen. It runs in its own process (":crash") so it survives
 * the death of the main process, and it uses no Compose and no custom resources
 * so it can render even when the crash is caused by the UI stack itself.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = try {
            File(filesDir, "crash-last.txt").readText()
        } catch (t: Throwable) {
            "مفيش تفاصيل متسجلة."
        }

        val pad = dp(16)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#070B11"))
        root.setPadding(pad, pad, pad, pad)

        val title = TextView(this)
        title.text = "حصل خطأ والتطبيق قفل"
        title.setTextColor(Color.parseColor("#D9B76C"))
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        title.typeface = Typeface.DEFAULT_BOLD
        root.addView(title)

        val hint = TextView(this)
        hint.text = "صوّر الشاشة دي وابعتها، أو اضغط «مشاركة»."
        hint.setTextColor(Color.parseColor("#9AA6B2"))
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        hint.setPadding(0, dp(6), 0, dp(12))
        root.addView(hint)

        val scroll = ScrollView(this)
        val body = TextView(this)
        body.text = report
        body.setTextColor(Color.parseColor("#E8EDF3"))
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        body.typeface = Typeface.MONOSPACE
        body.setTextIsSelectable(true)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.END
        row.setPadding(0, dp(12), 0, 0)

        val share = Button(this)
        share.text = "مشاركة"
        share.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND)
            send.type = "text/plain"
            send.putExtra(Intent.EXTRA_SUBJECT, "تقرير خطأ — مواقيت")
            send.putExtra(Intent.EXTRA_TEXT, report)
            startActivity(Intent.createChooser(send, "مشاركة التقرير"))
        }
        row.addView(share)

        val support = Button(this)
        support.text = "الدعم الفني"
        support.setOnClickListener {
            try {
                startActivity(com.mstudio.mawaqit.data.Support.whatsappIntent(this))
            } catch (t: Throwable) {
            }
        }
        row.addView(support)

        val close = Button(this)
        close.text = "إغلاق"
        close.setOnClickListener { finish() }
        row.addView(close)

        root.addView(row)
        setContentView(root)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
