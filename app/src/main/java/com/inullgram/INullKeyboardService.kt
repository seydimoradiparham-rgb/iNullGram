package com.inullgram

import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.caverock.androidsvg.SVG

class INullKeyboardService : InputMethodService() {
    private var persian = false
    private var shifted = false
    private var capsLock = false
    private var symbols = false
    private var symbolsAlt = false
    private var emojiMode = false
    private var emojiCategory = 0

    private val hapticsEnabled: Boolean
        get() = getSharedPreferences("inull_keyboard", MODE_PRIVATE)
            .getBoolean("haptics_enabled", true)

    private val inputClass: Int
        get() = currentInputEditorInfo?.inputType?.and(InputType.TYPE_MASK_CLASS)
            ?: InputType.TYPE_CLASS_TEXT

    private val numericInput: Boolean
        get() = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE

    private val emailOrUriInput: Boolean
        get() {
            if (inputClass != InputType.TYPE_CLASS_TEXT) return false
            val variation = (currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
            return variation in setOf(
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_URI
            )
        }

    private val passwordInput: Boolean
        get() {
            val type = currentInputEditorInfo?.inputType ?: return false
            val variation = type and InputType.TYPE_MASK_VARIATION
            return (inputClass == InputType.TYPE_CLASS_TEXT &&
                variation in setOf(
                    InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                )) || (inputClass == InputType.TYPE_CLASS_NUMBER &&
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        }

    private val dark: Boolean
        get() = when (getSharedPreferences("inull_keyboard", MODE_PRIVATE)
            .getString("keyboard_theme", "system")) {
            "dark" -> true
            "light" -> false
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }

    private val keyboardBackground: Int
        get() = if (dark) Color.rgb(28, 28, 30) else Color.rgb(210, 212, 217)

    private val keyBackground: Int
        get() = if (dark) Color.rgb(87, 87, 90) else Color.rgb(255, 255, 255)

    private val specialBackground: Int
        get() = if (dark) Color.rgb(57, 57, 60) else Color.rgb(174, 178, 188)

    private val primaryText: Int
        get() = if (dark) Color.WHITE else Color.rgb(24, 25, 29)

    private val secondaryText: Int
        get() = if (dark) Color.rgb(205, 205, 210) else Color.rgb(65, 67, 74)

    override fun onCreateInputView(): View {
        persian = getSharedPreferences("inull_keyboard", MODE_PRIVATE)
            .getBoolean("persian_layout", false)
        return buildKeyboard()
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        persian = getSharedPreferences("inull_keyboard", MODE_PRIVATE)
            .getBoolean("persian_layout", false)
        capsLock = (info.inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0
        shifted = capsLock || shouldAutoCapitalize(info)
        symbols = false
        symbolsAlt = false
        emojiMode = false
        setInputView(buildKeyboard())
    }

    private fun shouldAutoCapitalize(info: EditorInfo): Boolean {
        if ((info.inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        val flags = info.inputType
        val capFlags = flags and (InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS)
        if (capFlags == 0) return false
        if (capFlags and (InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0) return true
        val before = currentInputConnection?.getTextBeforeCursor(8, 0)?.toString().orEmpty()
        return before.isBlank() || before.trimEnd().lastOrNull() in setOf('.', '!', '?', '؟', '۔', '\n')
    }

    private fun buildKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(5), dp(4), dp(7))
            setBackgroundColor(keyboardBackground)
        }

        if (emojiMode) {
            val emojiScroll = android.widget.ScrollView(this).apply {
                isFillViewport = true
                isVerticalScrollBarEnabled = false
                setBackgroundColor(keyboardBackground)
            }
            val emojiContent = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(4), dp(5), dp(4), dp(8))
            }
            addEmojiPanel(emojiContent)
            emojiScroll.addView(emojiContent, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            return emojiScroll
        }

        if (!passwordInput && !numericInput && !emailOrUriInput) {
            addSuggestions(root)
        }

        val rows = when {
            numericInput -> listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("00", "0", "⌫")
            )
            symbols && symbolsAlt -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆"),
                listOf("ABC", "[", "]", "{", "}", "§", "⌫")
            )
            symbols -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"),
                listOf("1/2", "*", ":", ";", "!", "?", "⌫")
            )
            persian -> listOf(
                listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "چ"),
                listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"),
                listOf("ظ", "ط", "ز", "ر", "ذ", "د", "ئ", "و", "پ", "⌫")
            )
            else -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫")
            )
        }

        rows.forEachIndexed { index, labels ->
            addLetterRow(root, labels, index)
        }
        addBottomRow(root)
        addFooter(root)
        return root
    }

    private fun addSuggestions(root: LinearLayout) {
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(5))
        }
        val suggestions = buildSuggestions()
        suggestions.forEachIndexed { index, word ->
            val item = TextView(this).apply {
                text = word
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(primaryText)
                isEnabled = word.isNotBlank() && word != currentTypedWord()
                alpha = if (isEnabled) 1f else 0.42f
                setOnClickListener { if (isEnabled) commitSuggestion(word) }
            }
            strip.addView(item, LinearLayout.LayoutParams(0, dp(34), 1f))
            if (index < 2) {
                val divider = View(this).apply {
                    setBackgroundColor(if (dark) Color.DKGRAY else Color.rgb(185, 187, 193))
                }
                strip.addView(divider, LinearLayout.LayoutParams(dp(1), dp(25)))
            }
        }
        root.addView(strip)
    }

    private fun addLetterRow(root: LinearLayout, labels: List<String>, rowIndex: Int) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            // Persian keys are authored in reading order: first key belongs on the right.
            layoutDirection = if (persian) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val inset = when (rowIndex) {
            1 -> if (numericInput) 0 else dp(15)
            2 -> 0
            else -> 0
        }
        line.setPadding(inset, 0, inset, 0)

        labels.forEach { label ->
            val special = label in setOf("⇧", "⌫", "ABC", "1/2")
            val weight = if (special) 1.45f else 1f
            line.addView(
                makeKey(label, special),
                LinearLayout.LayoutParams(0, dp(if (numericInput) 41 else 48), weight).apply {
                    setMargins(dp(2), dp(3), dp(2), dp(3))
                }
            )
        }
        root.addView(
            line,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (numericInput) 47 else 54))
        )
    }

    private fun addBottomRow(root: LinearLayout) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val keys = if (numericInput) {
            listOf(
                Triple("☺", 0.82f, true),
                Triple(",", 0.62f, true),
                Triple("space", 3.25f, false),
                Triple(".", 0.62f, true),
                Triple("return", 1.35f, true)
            )
        } else {
            listOf(
                Triple(if (symbols) "ABC" else if (persian) "۱۲۳" else "123", 1.15f, true),
                Triple("☺", 0.78f, true),
                Triple(if (emailOrUriInput) "@" else if (persian) "،" else ",", 0.62f, true),
                Triple("space", 3.45f, false),
                Triple(".", 0.62f, true),
                Triple("return", 1.35f, true)
            )
        }
        keys.forEach { (label, weight, special) ->
            line.addView(
                makeKey(label, special),
                LinearLayout.LayoutParams(0, dp(49), weight).apply {
                    setMargins(dp(2), dp(3), dp(2), dp(3))
                }
            )
        }
        root.addView(
            line,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        )
    }

    private fun toggleLanguage() {
        persian = !persian
        getSharedPreferences("inull_keyboard", MODE_PRIVATE).edit()
            .putBoolean("persian_layout", persian).apply()
        symbols = false
        symbolsAlt = false
        shifted = false
        capsLock = false
        refreshKeyboard()
    }

    private fun addFooter(root: LinearLayout) {
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), dp(12), 0)
        }
        val globe = TextView(this).apply {
            gravity = Gravity.CENTER
            setSvgIcon(this, "globe", 24)
            contentDescription = "Switch language"
            setOnClickListener { toggleLanguage() }
            setOnLongClickListener {
                val manager = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                manager.showInputMethodPicker()
                true
            }
        }
        val spacer = View(this)
        footer.addView(globe, LinearLayout.LayoutParams(dp(44), dp(42)))

        fun addCursorButton(iconName: String, keyCode: Int, description: String) {
            val control = TextView(this).apply {
                gravity = Gravity.CENTER
                setSvgIcon(this, iconName, 19)
                contentDescription = description
                setOnClickListener {
                    val connection = currentInputConnection
                    connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                    connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                }
            }
            footer.addView(control, LinearLayout.LayoutParams(dp(34), dp(42)))
        }
        addCursorButton("cursor-left", KeyEvent.KEYCODE_DPAD_LEFT, "Move cursor left")
        addCursorButton("cursor-right", KeyEvent.KEYCODE_DPAD_RIGHT, "Move cursor right")
        footer.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clipText = if (clipboard.hasPrimaryClip() &&
            (clipboard.primaryClipDescription?.hasMimeType("text/plain") == true ||
                clipboard.primaryClipDescription?.hasMimeType("text/html") == true)
        ) clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty() else ""

        if (clipText.isNotBlank()) {
            val paste = TextView(this).apply {
                gravity = Gravity.CENTER
                setSvgIcon(this, "paste", 21)
                contentDescription = "Paste copied text"
                setOnClickListener {
                    currentInputConnection?.commitText(clipText, 1)
                    refreshKeyboard()
                }
            }
            footer.addView(paste, LinearLayout.LayoutParams(dp(42), dp(42)))
        }

        val hide = TextView(this).apply {
            gravity = Gravity.CENTER
            setSvgIcon(this, "hide", 22)
            contentDescription = "Hide keyboard"
            setOnClickListener { requestHideSelf(0) }
        }
        footer.addView(hide, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(footer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
        ))
    }

    private fun addEmojiPanel(root: LinearLayout) {
        val title = TextView(this).apply {
            text = "iNull Emoji"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(primaryText)
        }
        root.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(34)
        ))

        val categories = listOf("Smileys", "Hearts", "Nature", "Food", "Symbols", "Recent")
        val categoryBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        categories.forEachIndexed { index, name ->
            val tab = TextView(this).apply {
                text = name
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (emojiCategory == index) Color.WHITE else secondaryText)
                background = GradientDrawable().apply {
                    setColor(if (emojiCategory == index) Color.rgb(36, 139, 218) else Color.TRANSPARENT)
                    cornerRadius = dp(12).toFloat()
                }
                setPadding(dp(8), dp(7), dp(8), dp(7))
                setOnClickListener {
                    emojiCategory = index
                    refreshKeyboard()
                }
            }
            categoryBar.addView(tab, LinearLayout.LayoutParams(0, dp(34), 1f))
        }
        root.addView(categoryBar)

        val groups = listOf(
            listOf("😀","😃","😄","😁","😆","😅","😂","🤣","😊","😇","🙂","🙃","😉","😍","🥰","😘","😋","😎","🤔","🤗","😭","😴","🥳","🤩","😌","😏","😬","🤯"),
            listOf("❤️","🩷","🧡","💛","💚","💙","🩵","💜","🖤","🤍","🤎","💔","❣️","💕","💞","💓","💗","💖","💘","💝","💟","♥️","💌","💋"),
            listOf("🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐸","🐵","🐧","🐦","🦋","🌸","🌹","🌻","🌈","⭐","🌙","☀️","🍀","🌍","🔥","🌊"),
            listOf("🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🫐","🍒","🍑","🥭","🍍","🥝","🍅","🥑","🍕","🍔","🍟","🌮","🍣","🍩","🍪","🎂","🍫","☕","🧋","🥤"),
            listOf("✨","⭐","🌟","💫","⚡","🔥","🎉","🎈","🎁","🏆","🎵","🎧","📱","💻","⌚","📷","🚀","✈️","🚗","❤️‍🔥","✅","❌","❓","❗","💯","♻️","🔔","🔒")
        )
        val recent = getSharedPreferences("inull_keyboard", MODE_PRIVATE)
            .getString("recent_emojis", "").orEmpty()
            .split("|").filter { it.isNotBlank() }
        val selected = if (emojiCategory == 5) recent else groups[emojiCategory]
        if (emojiCategory == 5 && recent.isNotEmpty()) {
            val clearRecent = TextView(this).apply {
                text = "Clear recent"
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(36, 139, 218))
                setPadding(dp(8), dp(5), dp(8), dp(5))
                setOnClickListener {
                    getSharedPreferences("inull_keyboard", MODE_PRIVATE).edit()
                        .remove("recent_emojis").apply()
                    refreshKeyboard()
                }
            }
            root.addView(clearRecent, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(30)
            ))
        }
        if (selected.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "Your recent emojis will appear here"
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(secondaryText)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(110)))
        }
        selected.chunked(7).forEach { row ->
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            row.forEach { emoji ->
                val key = TextView(this).apply {
                    text = emoji
                    textSize = 24f
                    gravity = Gravity.CENTER
                    setOnClickListener {
                        val updatedRecent = (listOf(emoji) + recent.filterNot { it == emoji }).take(24)
                        getSharedPreferences("inull_keyboard", MODE_PRIVATE).edit()
                            .putString("recent_emojis", updatedRecent.joinToString("|")).apply()
                        currentInputConnection?.commitText(emoji, 1)
                        if (emojiCategory == 5) refreshKeyboard()
                    }
                }
                line.addView(key, LinearLayout.LayoutParams(0, dp(43), 1f))
            }
            repeat(7 - row.size) {
                line.addView(View(this), LinearLayout.LayoutParams(0, dp(43), 1f))
            }
            root.addView(line)
        }

        val back = makeKey("ABC", true).apply {
            setOnClickListener {
                emojiMode = false
                refreshKeyboard()
            }
        }
        root.addView(back, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(40)
        ).apply { setMargins(dp(3), dp(4), dp(3), dp(1)) })
    }

    private fun returnActionLabel(): String {
        return when (currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_GO -> "go"
            EditorInfo.IME_ACTION_SEARCH -> "search"
            EditorInfo.IME_ACTION_SEND -> "send"
            EditorInfo.IME_ACTION_NEXT -> "next"
            EditorInfo.IME_ACTION_DONE -> "done"
            EditorInfo.IME_ACTION_PREVIOUS -> "previous"
            else -> "return"
        }
    }

    private fun makeKey(label: String, special: Boolean): TextView = TextView(this).apply {
        text = when (label) {
            "space" -> if (persian) "فارسی" else "English"
            "," -> if (persian) "،" else ","
            "return" -> returnActionLabel()
            "⇧" -> if (shifted || capsLock) "⬆" else "⇧"
            else -> if ((shifted || capsLock) && !persian && label.length == 1) label.uppercase() else label
        }
        textSize = when (label) {
            "space" -> 15f
            "return" -> if (returnActionLabel() == "return") 14f else 11f
            "☺" -> 23f
            else -> 21f
        }
        setTextColor(if (label == "return" && returnActionLabel() != "return") Color.rgb(36, 139, 218) else primaryText)
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        when (label) {
            "⇧" -> setSvgIcon(this, "shift", 23)
            "⌫" -> setSvgIcon(this, "backspace", 22)
            "☺" -> setSvgIcon(this, "emoji", 23)
            "return" -> if (returnActionLabel() == "return") setSvgIcon(this, "return", 21)
        }
        val keyShape = GradientDrawable().apply {
            setColor(if (special) specialBackground else keyBackground)
            cornerRadius = dp(7).toFloat()
            setStroke(dp(1), if (dark) Color.rgb(72, 72, 76) else Color.rgb(198, 200, 205))
        }
        background = RippleDrawable(
            ColorStateList.valueOf(if (dark) Color.argb(48, 255, 255, 255) else Color.argb(38, 0, 0, 0)),
            keyShape,
            keyShape.constantState?.newDrawable()
        )
        elevation = dp(if (special) 0 else 1).toFloat()
        isHapticFeedbackEnabled = hapticsEnabled

        if (label == "⇧") {
            setOnLongClickListener {
                capsLock = !capsLock
                shifted = capsLock
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                refreshKeyboard()
                true
            }
        }

        if (label == "⌫") {
            setOnLongClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                deletePreviousWord()
                true
            }
        }

        setOnClickListener {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            when (label) {
                "🌐" -> toggleLanguage()
                "⇧" -> {
                    if (capsLock) {
                        capsLock = false
                        shifted = false
                    } else {
                        shifted = !shifted
                    }
                    refreshKeyboard()
                }
                "⌫" -> {
                    currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0)
                    refreshKeyboard()
                }
                "return" -> sendEnter()
                "space" -> {
                    currentInputConnection?.commitText(" ", 1)
                    if (!capsLock && shouldAutoCapitalize(currentInputEditorInfo ?: return@setOnClickListener)) {
                        shifted = true
                    }
                    refreshKeyboard()
                }
                "123", "۱۲۳" -> {
                    symbols = true
                    refreshKeyboard()
                }
                "ABC" -> {
                    symbols = false
                    symbolsAlt = false
                    refreshKeyboard()
                }
                "1/2" -> {
                    symbolsAlt = !symbolsAlt
                    refreshKeyboard()
                }
                "☺" -> {
                    emojiMode = true
                    refreshKeyboard()
                }
                ",", "،", ".", "?", "!", "@", "#", "$", "%", "&", "-", "+", "(", ")", "/", "*", ":", ";", "~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆", "[", "]", "{", "}", "§" -> {
                    currentInputConnection?.commitText(label, 1)
                    if (!capsLock && label in setOf(".", "!", "?", "؟", "۔")) shifted = true
                    refreshKeyboard()
                }
                else -> {
                    val value = if ((shifted || capsLock) && !persian) label.uppercase() else label
                    currentInputConnection?.commitText(value, 1)
                    if (shifted && !capsLock && !persian) shifted = false
                    refreshKeyboard()
                }
            }
        }
    }


    private fun buildSuggestions(): List<String> {
        val beforeCursor = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val currentWord = beforeCursor.takeLastWhile { it.isLetter() }
        if (currentWord.isBlank()) {
            val previousWord = beforeCursor.trimEnd().takeLastWhile { it.isLetter() }
            if (previousWord.isNotBlank()) {
                val nextWords = if (persian) {
                    when (previousWord) {
                        "سلام" -> listOf("خوبی؟", "چطوری؟", "دوست")
                        "من" -> listOf("هم", "می‌خوام", "هستم")
                        "خیلی" -> listOf("خوبه", "زیاد", "ممنونم")
                        "چه" -> listOf("خبر؟", "کار", "جوری")
                        "ممنون" -> listOf("ممنونم", "از", "خیلی")
                        else -> emptyList()
                    }
                } else {
                    when (previousWord.lowercase()) {
                        "how" -> listOf("are", "is", "do")
                        "thank" -> listOf("you", "you!")
                        "see" -> listOf("you", "that", "this")
                        "good" -> listOf("morning", "idea", "job")
                        "i" -> listOf("am", "can", "will")
                        "have" -> listOf("a", "been", "to")
                        "are" -> listOf("you", "we", "they")
                        else -> emptyList()
                    }
                }
                if (nextWords.isNotEmpty()) return nextWords
            }
            return if (persian) listOf("من", "سلام", "ممنون") else listOf("I", "The", "You")
        }

        val dictionary = if (persian) {
            listOf(
                "سلام", "سلامتی", "سلامت", "سلامتیت", "من", "ممنون", "ممنونم",
                "میشه", "می‌شود", "میتونم", "می‌تونم", "برای", "باشه", "باش",
                "خوب", "خوبه", "خوبم", "هستم", "هست", "این", "اون", "چطوری",
                "چطور", "چی", "چرا", "کجا", "الان", "بعد", "امروز", "فردا",
                "لطفا", "لطفاً", "آره", "نه", "حتما", "حتماً", "درسته", "عالی"
            )
        } else {
            listOf(
                "hello", "help", "here", "he", "hey", "hello", "the", "there",
                "their", "this", "that", "thanks", "thank", "you", "your", "yes",
                "yeah", "good", "great", "going", "have", "how", "what", "when",
                "where", "which", "who", "why", "will", "with", "would", "want",
                "was", "were", "can", "could", "come", "cool", "create", "check",
                "please", "people", "because", "about", "after", "again", "all",
                "and", "are", "as", "at", "back", "best", "better", "but", "by",
                "day", "do", "does", "done", "even", "every", "feel", "find",
                "for", "from", "get", "give", "go", "going", "great", "had",
                "has", "hello", "her", "him", "his", "home", "hope", "if", "in",
                "into", "it", "its", "just", "know", "like", "look", "love",
                "make", "many", "maybe", "more", "most", "much", "my", "new",
                "not", "now", "of", "on", "one", "only", "or", "our", "out",
                "over", "really", "right", "see", "some", "still", "take",
                "than", "then", "think", "time", "too", "up", "use", "very",
                "way", "we", "well", "what", "when", "where", "which", "who",
                "work", "world", "would", "write"
            )
        }
        val matches = dictionary.filter {
            it.startsWith(currentWord, ignoreCase = !persian) && !it.equals(currentWord, ignoreCase = !persian)
        }.distinct().take(3)
        return if (matches.isEmpty()) listOf(currentWord, "", "") else matches
    }

    private fun currentTypedWord(): String {
        val beforeCursor = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        return beforeCursor.takeLastWhile { it.isLetter() }
    }

    private fun commitSuggestion(suggestion: String) {
        if (suggestion.isBlank() || suggestion == currentTypedWord()) return
        val connection = currentInputConnection ?: return
        val beforeCursor = connection.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        val currentWord = beforeCursor.takeLastWhile { it.isLetter() }
        if (currentWord.isNotEmpty()) {
            connection.deleteSurroundingText(currentWord.length, 0)
        }
        connection.commitText("$suggestion ", 1)
        refreshKeyboard()
    }

    private fun setSvgIcon(view: TextView, name: String, sizeDp: Int) {
        try {
            val source = assets.open("icons/$name.svg").bufferedReader().use { it.readText() }
            val iconColor = if (dark) "#FFFFFF" else "#24252A"
            val themedSource = source.replace("#24252A", iconColor)
            val sizePx = dp(sizeDp).coerceAtLeast(1)
            val picture = SVG.getFromString(themedSource).renderToPicture(sizePx, sizePx)

            // PictureDrawable has no reliable intrinsic size in TextView compound slots.
            // Rasterize at display density so Android always measures and draws the icon.
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawPicture(picture)
            val drawable = BitmapDrawable(resources, bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)

            view.text = ""
            view.compoundDrawablePadding = dp(2)
            view.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
            view.contentDescription = name
        } catch (_: Exception) {
            // Keep the text fallback if an SVG cannot be parsed or loaded.
        }
    }

    private fun sendEnter() {
        val connection = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_UNSPECIFIED

        if (action != EditorInfo.IME_ACTION_UNSPECIFIED &&
            action != EditorInfo.IME_ACTION_NONE
        ) {
            connection.performEditorAction(action)
        } else {
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun deletePreviousWord() {
        val connection = currentInputConnection ?: return
        val beforeCursor = connection.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        if (beforeCursor.isEmpty()) return

        var deleteCount = 0
        var index = beforeCursor.length - 1
        while (index >= 0 && beforeCursor[index].isWhitespace()) {
            deleteCount++
            index--
        }
        while (index >= 0 && !beforeCursor[index].isWhitespace()) {
            deleteCount++
            index--
        }
        if (deleteCount == 0) deleteCount = 1
        connection.deleteSurroundingText(deleteCount, 0)
        refreshKeyboard()
    }

    private fun refreshKeyboard() {
        setInputView(buildKeyboard())
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
