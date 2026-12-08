package com.example.hebrewreader

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "מקריא בעברית"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val steps = TextView(this).apply {
            text = "איך מפעילים:\n\n" +
                "1. לוחצים על הכפתור למטה, ובהגדרות הנגישות בוחרים \"מקריא בעברית\" ומפעילים אותו.\n\n" +
                "2. פותחים את וואטסאפ ולוחצים על הודעה.\n\n" +
                "3. מופיע כפתור רמקול כחול בצד המסך. לוחצים עליו וההודעה מוקראת בעברית.\n\n" +
                "4. לחיצה נוספת על הכפתור בזמן ההקראה עוצרת אותה."
            textSize = 18f
            setPadding(0, pad, 0, pad)
        }

        val open = Button(this).apply {
            text = "פתח הגדרות נגישות"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val ttsSettings = Button(this).apply {
            text = "הגדרות מנוע הקראה (קול עברי)"
            setOnClickListener {
                startActivity(Intent("com.android.settings.TTS_SETTINGS"))
            }
        }

        root.addView(title)
        root.addView(steps)
        root.addView(open)
        root.addView(ttsSettings)
        setContentView(root)
    }
}
