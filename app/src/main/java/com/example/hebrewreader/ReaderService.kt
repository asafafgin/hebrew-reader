package com.example.hebrewreader

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import java.util.Locale

/**
 * שירות נגישות: כשלוחצים על הודעה (למשל בוואטסאפ) מופיע כפתור רמקול צף.
 * לחיצה על הכפתור מקריאה את הטקסט בעברית.
 */
class ReaderService : AccessibilityService(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var button: ImageView? = null
    private var pendingText: String = ""
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hideButton() }
    private var speaking = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("he", "IL"))
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.packageName == packageName) return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_VIEW_CLICKED &&
            type != AccessibilityEvent.TYPE_VIEW_LONG_CLICKED
        ) return

        val text = extractText(event)
        if (text.isBlank()) return

        pendingText = text
        showButton()
    }

    private fun extractText(event: AccessibilityEvent): String {
        val parts = mutableListOf<String>()
        val source = event.source
        if (source != null) {
            collectText(source, parts, 0)
            source.recycle()
        }
        if (parts.isEmpty()) {
            event.text?.forEach { t ->
                if (!t.isNullOrBlank()) parts.add(t.toString())
            }
        }
        return parts.joinToString("\n").trim()
    }

    private fun collectText(node: AccessibilityNodeInfo, out: MutableList<String>, depth: Int) {
        if (depth > 6) return
        val t = node.text
        if (!t.isNullOrBlank()) {
            out.add(t.toString())
        } else {
            val d = node.contentDescription
            if (!d.isNullOrBlank() && node.childCount == 0) out.add(d.toString())
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectText(child, out, depth + 1)
            child.recycle()
        }
    }

    private fun showButton() {
        handler.removeCallbacks(hideRunnable)
        if (button == null) {
            val size = (56 * resources.displayMetrics.density).toInt()
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1E88E5"))
            }
            val view = ImageView(this).apply {
                setImageResource(R.drawable.ic_speaker)
                background = bg
                val pad = (12 * resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)
                elevation = 12f
                contentDescription = "הקרא"
                setOnClickListener { onButtonClicked() }
            }
            val params = WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                x = (16 * resources.displayMetrics.density).toInt()
            }
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view, params)
            button = view
        }
        button?.alpha = 1f
        handler.postDelayed(hideRunnable, 8000)
    }

    private fun onButtonClicked() {
        if (speaking) {
            tts?.stop()
            speaking = false
            hideButton()
            return
        }
        if (!ttsReady) {
            // ננסה שוב לאתחל את ההגדרה העברית
            val r = tts?.setLanguage(Locale("he", "IL"))
            ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        }
        speaking = true
        handler.removeCallbacks(hideRunnable)
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                handler.post { speaking = false; hideButton() }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handler.post { speaking = false; hideButton() }
            }
        })
        tts?.speak(pendingText, TextToSpeech.QUEUE_FLUSH, Bundle(), "read")
    }

    private fun hideButton() {
        handler.removeCallbacks(hideRunnable)
        button?.let {
            try {
                (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
            } catch (_: Exception) {
            }
        }
        button = null
    }

    override fun onInterrupt() {
        tts?.stop()
        speaking = false
    }

    override fun onDestroy() {
        hideButton()
        tts?.shutdown()
        super.onDestroy()
    }
}
