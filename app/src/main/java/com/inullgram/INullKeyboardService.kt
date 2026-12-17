package com.inullgram

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable

class INullKeyboardService : InputMethodService() {
    private var persian = false
    private var shifted = false
    private var symbols = false

    override fun onCreateInputView(): View = buildKeyboard()

    private fun buildKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5, 8, 5, 8)
            setBackgroundColor(Color.rgb(224, 228, 234))
        }
        val rows = if (symbols) listOf(
            "1 2 3 4 5 6 7 8 9 0",
            "@ # $ % & - + ( ) /",
            "ABC * : ; ! ? ⌫",
            "🌐 ، ␠ . ↵"
        ) else if (persian) listOf(
            "ض ص ث ق ف غ ع ه خ ح ج چ",
            "ش س ی ب ل ا ت ن م ک گ",
            "ظ ط ز ر ذ د ئ و پ",
            "۱۲۳ 🌐 ، ␠ . ⌫ ↵"
        ) else listOf(
            "q w e r t y u i o p",
            "a s d f g h j k l",
            "⇧ z x c v b n m ⌫",
            "?123 🌐 , ␠ . ↵"
        )
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.split(" ").filter { it.isNotEmpty() }.forEach { label ->
                val weight = if (label == "␠") 5f else if (label in listOf("⇧", "⌫", "↵", "?123", "۱۲۳", "🌐")) 1.5f else 1f
                line.addView(makeKey(label), LinearLayout.LayoutParams(0, dp(45), weight).apply {
                    setMargins(2, 3, 2, 3)
                })
            }
            root.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(51)))
        }
        return root
    }

    private fun makeKey(label: String): TextView = TextView(this).apply {
        text = when (label) { "␠" -> if (persian) "فارسی" else "English"; "⇧" -> if (shifted) "⬆" else "⇧"; else -> label }
        textSize = if (label == "␠") 14f else 18f
        setTextColor(Color.rgb(35, 39, 45))
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        background = GradientDrawable().apply {
            setColor(if (label in listOf("⇧", "⌫", "↵", "?123", "۱۲۳", "🌐", ",", "،", ".")) Color.rgb(190, 199, 211) else Color.WHITE)
            cornerRadius = dp(7).toFloat()
        }
        isHapticFeedbackEnabled = true
        setOnClickListener {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            when (label) {
                "🌐" -> { persian = !persian; symbols = false; shifted = false; setInputView(buildKeyboard()) }
                "⇧" -> { shifted = !shifted; setInputView(buildKeyboard()) }
                "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                "↵" -> {\n                    currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))\n                    currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER))\n                }
                "␠" -> currentInputConnection?.commitText(" ", 1)
                "?123", "۱۲۳" -> { symbols = !symbols; setInputView(buildKeyboard()) }
                "ABC" -> { symbols = false; setInputView(buildKeyboard()) }
                ",", "،", "." -> currentInputConnection?.commitText(label, 1)
                else -> {\n                    currentInputConnection?.commitText(if (shifted) label.uppercase() else label, 1)\n                    if (shifted) { shifted = false; setInputView(buildKeyboard()) }\n                }
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
