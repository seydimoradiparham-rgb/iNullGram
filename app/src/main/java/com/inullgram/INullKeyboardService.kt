package com.inullgram

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

class INullKeyboardService : InputMethodService() {
    private var persian = false
    private var shifted = false
    private var symbols = false

    override fun onCreateInputView(): View = buildKeyboard()

    private fun buildKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setBackgroundColor(Color.rgb(224, 228, 234))
        }

        val rows = when {
            symbols -> listOf(
                "1 2 3 4 5 6 7 8 9 0",
                "@ # $ % & - + ( ) /",
                "ABC * : ; ! ? ⌫",
                "🌐 ، ␠ . ↵"
            )
            persian -> listOf(
                "ض ص ث ق ف غ ع ه خ ح ج چ",
                "ش س ی ب ل ا ت ن م ک گ",
                "ظ ط ز ر ذ د ئ و پ",
                "۱۲۳ 🌐 ، ␠ . ⌫ ↵"
            )
            else -> listOf(
                if (shifted) "Q W E R T Y U I O P" else "q w e r t y u i o p",
                if (shifted) "A S D F G H J K L" else "a s d f g h j k l",
                "⇧ z x c v b n m ⌫",
                "?123 🌐 , ␠ . ↵"
            )
        }

        rows.forEach { row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.split(" ").filter(String::isNotEmpty).forEach { label ->
                val weight = when (label) {
                    "␠" -> 5f
                    "⇧", "⌫", "↵", "?123", "۱۲۳", "🌐", "ABC" -> 1.45f
                    else -> 1f
                }
                line.addView(
                    makeKey(label),
                    LinearLayout.LayoutParams(0, dp(45), weight).apply {
                        setMargins(dp(2), dp(3), dp(2), dp(3))
                    }
                )
            }
            root.addView(
                line,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(51))
            )
        }
        return root
    }

    private fun makeKey(label: String): TextView = TextView(this).apply {
        text = when (label) {
            "␠" -> if (persian) "فارسی" else "English"
            "⇧" -> if (shifted) "⬆" else "⇧"
            else -> label
        }
        textSize = if (label == "␠") 14f else 18f
        setTextColor(Color.rgb(35, 39, 45))
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        background = GradientDrawable().apply {
            val special = label in setOf(
                "⇧", "⌫", "↵", "?123", "۱۲۳", "🌐", ",", "،", ".", "ABC"
            )
            setColor(if (special) Color.rgb(190, 199, 211) else Color.WHITE)
            cornerRadius = dp(7).toFloat()
        }
        isHapticFeedbackEnabled = true

        setOnClickListener {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            when (label) {
                "🌐" -> {
                    persian = !persian
                    symbols = false
                    shifted = false
                    setInputView(buildKeyboard())
                }
                "⇧" -> {
                    shifted = !shifted
                    setInputView(buildKeyboard())
                }
                "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                "↵" -> {
                    currentInputConnection?.sendKeyEvent(
                        KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)
                    )
                    currentInputConnection?.sendKeyEvent(
                        KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)
                    )
                }
                "␠" -> currentInputConnection?.commitText(" ", 1)
                "?123", "۱۲۳" -> {
                    symbols = true
                    setInputView(buildKeyboard())
                }
                "ABC" -> {
                    symbols = false
                    setInputView(buildKeyboard())
                }
                ",", "،", "." -> currentInputConnection?.commitText(label, 1)
                else -> {
                    currentInputConnection?.commitText(
                        if (shifted && !persian) label.uppercase() else label.lowercase(),
                        1
                    )
                    if (shifted && !persian) {
                        shifted = false
                        setInputView(buildKeyboard())
                    }
                }
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
