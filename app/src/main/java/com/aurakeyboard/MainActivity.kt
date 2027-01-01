package com.aurakeyboard

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Settings screen. UI is built programmatically (no fragile layout-id wiring)
 * on top of Material components. Every control writes to the shared
 * [SharedPreferences] store immediately — the running IME picks the change
 * up through its OnSharedPreferenceChangeListener without a restart.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var statusText: TextView
    private lateinit var pinnedListText: TextView
    private lateinit var snippetInput: TextInputEditText
    private val fxControls = mutableListOf<View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs.get(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        val title = TextView(this).apply {
            text = "Aura Клавиатура"
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
        }
        root.addView(title)
        root.addView(TextView(this).apply {
            text = "Лёгкая офлайн-клавиатура на Canvas: кольца, пружинки, трекпад, " +
                "режим одной руки и игровой режим без лишней нагрузки. Разрешение " +
                "INTERNET не запрашивается — всё хранится только на устройстве."
            setPadding(0, dp(6), 0, dp(4))
        })

        buildStatusCard(root)
        buildTestFieldCard(root)
        buildEffectsSection(root)
        buildGameSection(root)
        buildAppearanceSection(root)
        buildConvenienceSection(root)
        buildClipboardSection(root)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        refreshPinnedList()
    }

    // ------------------------------------------------------------------ cards

    private fun sectionCard(parent: LinearLayout, title: String): LinearLayout {
        val card = MaterialCardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
            useCompatPadding = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(12), 0, 0) }
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val header = TextView(this).apply {
            text = title
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        }
        inner.addView(header)
        card.addView(inner)
        parent.addView(card)
        return inner
    }

    private fun buildStatusCard(root: LinearLayout) {
        val inner = sectionCard(root, "Статус")
        statusText = TextView(this).apply { textSize = 15f }
        inner.addView(statusText)
        val btnEnable = MaterialButton(this).apply {
            text = "Включить в системе"
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }
        val btnSelect = MaterialButton(this).apply {
            text = "Выбрать клавиатурой по умолчанию"
            setOnClickListener {
                try {
                    val imm = getSystemService(InputMethodManager::class.java)
                    imm?.showInputMethodPicker()
                } catch (_: Exception) {
                    try {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    } catch (_: Exception) {
                    }
                }
            }
        }
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(10), 0, 0) }
        btnEnable.layoutParams = lp
        btnSelect.layoutParams = LinearLayout.LayoutParams(lp).apply { topMargin = dp(8) }
        inner.addView(btnEnable)
        inner.addView(btnSelect)
    }

    private fun buildTestFieldCard(root: LinearLayout) {
        val inner = sectionCard(root, "Живой тест")
        inner.addView(TextView(this).apply {
            text = "Печатайте сюда: эффекты, вибрация, темы и игровой режим применяются к клавиатуре мгновенно. Удерживайте клавишу — появятся альтернативные символы, свайп по пробелу двигает курсор, свайп вверх по пробелу меняет язык."
        })
        val layout = TextInputLayout(this).apply {
            hint = "Тестовое поле"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(10), 0, 0) }
        }
        val edit = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 3
            setText("Привет! ")
            setSelection(text?.length ?: 0)
        }
        layout.addView(edit)
        inner.addView(layout)
    }

    private fun buildEffectsSection(root: LinearLayout) {
        val inner = sectionCard(root, "Эффекты и анимации")
        switchRow(
            inner, "Эффекты и анимации",
            "Главный переключатель всех визуальных эффектов",
            Prefs.fxEnabled(prefs)
        ) { v ->
            setBool(Prefs.FX_ENABLED, v)
            applyFxEnabledState(v)
        }
        switchRow(inner, "Кольцевые волны (Ripple)", "Кольца из точки касания", Prefs.fxRipple(prefs), fx = true) {
            setBool(Prefs.FX_RIPPLE, it)
        }
        sliderRow(inner, "Количество колец", Prefs.rippleCount(prefs), 1, 3, fx = true, format = { "$it" }) {
            setInt(Prefs.RIPPLE_COUNT, it)
        }
        sliderRow(inner, "Длительность волны", Prefs.rippleDurationMs(prefs), 250, 900, fx = true, format = { "$it мс" }) {
            setInt(Prefs.RIPPLE_DURATION_MS, it)
        }
        sliderRow(inner, "Толщина кольца", Prefs.rippleThicknessDp(prefs), 2, 10, fx = true, format = { "$it dp" }) {
            setInt(Prefs.RIPPLE_THICKNESS_DP, it)
        }
        sliderRow(inner, "Максимальный радиус", Prefs.rippleRadiusDp(prefs), 30, 150, fx = true, format = { "$it dp" }) {
            setInt(Prefs.RIPPLE_RADIUS_DP, it)
        }
        spinnerRow(
            inner, "Цвет колец и подсветки",
            arrayOf("Акцентный", "Градиент", "Радуга"),
            Prefs.rippleColorMode(prefs), fx = true
        ) { setInt(Prefs.RIPPLE_COLOR_MODE, it) }
        switchRow(inner, "Плавающее превью клавиши", "Пружинный вылет символа над клавишей", Prefs.fxPopup(prefs), fx = true) {
            setBool(Prefs.FX_POPUP, it)
        }
        switchRow(inner, "Пружинный отклик клавиши", "Лёгкое вдавливание и отскок кнопки", Prefs.fxBounce(prefs), fx = true) {
            setBool(Prefs.FX_BOUNCE, it)
        }
        switchRow(inner, "Подсветка клавиши (Glow)", "Мягкое свечение нажатой клавиши", Prefs.fxGlow(prefs), fx = true) {
            setBool(Prefs.FX_GLOW, it)
        }
        switchRow(inner, "Шлейф жестов", "Затухающая линия при свайпах", Prefs.fxTrail(prefs), fx = true) {
            setBool(Prefs.FX_TRAIL, it)
        }
        applyFxEnabledState(Prefs.fxEnabled(prefs))
    }

    private fun buildGameSection(root: LinearLayout) {
        val inner = sectionCard(root, "Игровой режим и производительность")
        inner.addView(TextView(this).apply {
            text = "Игровой режим: компактная высота, облегчённые эффекты и ввод сразу по нажатию (ACTION_DOWN) — минимум задержки для чата в играх."
        })
        switchRow(inner, "Игровой режим", "Ручное включение (также кнопка «Игра» на тулбаре)", Prefs.gameManual(prefs)) {
            setBool(Prefs.GAME_MODE_MANUAL, it)
        }
        switchRow(inner, "Автоопределение", "Landscape или полноэкранное поле без извлечённого вида", Prefs.gameAuto(prefs)) {
            setBool(Prefs.GAME_AUTO, it)
        }
        switchRow(inner, "Срабатывание по нажатию", "Коммит символа на ACTION_DOWN вместо отпускания", Prefs.gameInstantDown(prefs)) {
            setBool(Prefs.GAME_INSTANT_DOWN, it)
        }
        switchRow(inner, "Облегчённые эффекты в игре", "Одно быстрое кольцо, без превью и шлейфа", Prefs.gameLightEffects(prefs)) {
            setBool(Prefs.GAME_LIGHT_EFFECTS, it)
        }
        switchRow(inner, "Экономия батареи", "Снижать эффекты при включённом режиме экономии энергии", Prefs.reduceOnPowersave(prefs)) {
            setBool(Prefs.REDUCE_ON_POWERSAVE, it)
        }
    }

    private fun buildAppearanceSection(root: LinearLayout) {
        val inner = sectionCard(root, "Внешний вид и геометрия")
        spinnerRow(inner, "Тема", Themes.NAMES, Prefs.theme(prefs)) { setInt(Prefs.THEME, it) }
        spinnerRow(inner, "Акцентный цвет", Accents.NAMES, Prefs.accent(prefs)) { setInt(Prefs.ACCENT, it) }
        sliderRow(inner, "Высота клавиатуры", Prefs.heightScale(prefs), 80, 130, format = { "$it%" }) {
            setInt(Prefs.HEIGHT_SCALE, it)
        }
        sliderRow(inner, "Размер шрифта", Prefs.fontScale(prefs), 80, 140, format = { "$it%" }) {
            setInt(Prefs.FONT_SCALE, it)
        }
        sliderRow(inner, "Скругление клавиш", Prefs.cornerDp(prefs), 0, 24, format = { "$it dp" }) {
            setInt(Prefs.CORNER_DP, it)
        }
        sliderRow(inner, "Отступы между клавишами", Prefs.gapDp(prefs), 2, 10, format = { "$it dp" }) {
            setInt(Prefs.GAP_DP, it)
        }
        switchRow(inner, "Верхний ряд цифр", "Отдельный ряд 1234567890 над буквами", Prefs.numberRow(prefs)) {
            setBool(Prefs.NUMBER_ROW, it)
        }
    }

    private fun buildConvenienceSection(root: LinearLayout) {
        val inner = sectionCard(root, "Удобство и жесты")
        switchRow(inner, "Жесты", "Свайп по пробелу — курсор, влево от ⌫ — удаление слов", Prefs.gestures(prefs)) {
            setBool(Prefs.GESTURES, it)
        }
        switchRow(inner, "Свайп вверх по пробелу — язык", "RU ↔ EN без кнопки глобуса", Prefs.spaceSwipeLang(prefs)) {
            setBool(Prefs.SPACE_SWIPE_LANG, it)
        }
        switchRow(inner, "Двойной пробел = точка", "Два пробела подряд превращаются в «. »", Prefs.doubleSpacePeriod(prefs)) {
            setBool(Prefs.DOUBLE_SPACE_PERIOD, it)
        }
        switchRow(inner, "Автопробел после . ! ?", "Пробел сразу после точки, восклицания и вопроса", Prefs.autoSpacePunct(prefs)) {
            setBool(Prefs.AUTO_SPACE_PUNCT, it)
        }
        switchRow(inner, "Виброотклик", null, Prefs.vibration(prefs)) {
            setBool(Prefs.VIBRATION, it)
        }
        spinnerRow(
            inner, "Сила вибрации",
            arrayOf("Слабая", "Средняя", "Сильная"),
            (Prefs.vibrationStrength(prefs) - 1).coerceIn(0, 2)
        ) { setInt(Prefs.VIBRATION_STRENGTH, it + 1) }
        switchRow(inner, "Панель инструментов", "Буфер, трекпад, одна рука, игра, эффекты, настройки", Prefs.toolbar(prefs)) {
            setBool(Prefs.TOOLBAR, it)
        }
        switchRow(inner, "История буфера обмена", "Хранить скопированные тексты локально (без паролей)", Prefs.clipboard(prefs)) {
            setBool(Prefs.CLIPBOARD, it)
        }
    }

    private fun buildClipboardSection(root: LinearLayout) {
        val inner = sectionCard(root, "Буфер обмена и сниппеты")
        inner.addView(TextView(this).apply {
            text = "Последние скопированные тексты появляются на панели клавиатуры (кнопка «Буфер»). Пароли и помеченные системой чувствительные данные не сохраняются. Долгое нажатие на чип закрепляет фразу."
        })
        val layout = TextInputLayout(this).apply {
            hint = "Новая закреплённая фраза"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(12), 0, 0) }
        }
        snippetInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        layout.addView(snippetInput)
        inner.addView(layout)
        val btnAdd = MaterialButton(this).apply {
            text = "Закрепить фразу"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(8), 0, 0) }
            setOnClickListener {
                val text = snippetInput.text?.toString().orEmpty()
                if (text.isNotBlank()) {
                    ClipboardStore.addPinned(this@MainActivity, text)
                    snippetInput.text?.clear()
                    refreshPinnedList()
                }
            }
        }
        inner.addView(btnAdd)
        pinnedListText = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(10), 0, 0)
        }
        inner.addView(pinnedListText)
        val btnClear = MaterialButton(this).apply {
            text = "Очистить историю буфера"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(8), 0, 0) }
            setOnClickListener {
                ClipboardStore.clearHistory(this@MainActivity)
            }
        }
        inner.addView(btnClear)
    }

    // ------------------------------------------------------------------ helpers

    private fun switchRow(
        parent: LinearLayout,
        title: String,
        desc: String?,
        initial: Boolean,
        fx: Boolean = false,
        onChange: (Boolean) -> Unit
    ): SwitchMaterial {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(4), 0, dp(4)) }
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(this).apply {
            text = title
            textSize = 15f
        })
        if (desc != null) {
            texts.addView(TextView(this).apply {
                text = desc
                textSize = 12.5f
            })
        }
        val sw = SwitchMaterial(this).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        row.addView(texts)
        row.addView(sw)
        parent.addView(row)
        if (fx) fxControls.add(sw)
        return sw
    }

    private fun sliderRow(
        parent: LinearLayout,
        title: String,
        initial: Int,
        min: Int,
        max: Int,
        fx: Boolean = false,
        format: (Int) -> String,
        onChange: (Int) -> Unit
    ) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(6), 0, dp(2)) }
        }
        val valueLabel = TextView(this).apply {
            text = format(initial)
            textSize = 13f
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val headTitle = TextView(this).apply {
            text = title
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        head.addView(headTitle)
        head.addView(valueLabel)
        val seek = SeekBar(this).apply {
            this.min = min
            this.max = max
            progress = initial.coerceIn(min, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        valueLabel.text = format(progress)
                        onChange(progress)
                    }
                }

                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        container.addView(head)
        container.addView(seek)
        parent.addView(container)
        if (fx) {
            fxControls.add(seek)
            fxControls.add(container)
        }
    }

    private fun spinnerRow(
        parent: LinearLayout,
        title: String,
        options: Array<String>,
        selected: Int,
        fx: Boolean = false,
        onChange: (Int) -> Unit
    ) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(6), 0, dp(2)) }
        }
        container.addView(TextView(this).apply {
            text = title
            textSize = 15f
        })
        val spinner = Spinner(this).apply {
            val adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                options.toMutableList()
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            this.adapter = adapter
            setSelection(selected.coerceIn(0, options.size - 1))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, position: Int, id: Long) {
                    onChange(position)
                }

                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        container.addView(spinner)
        parent.addView(container)
        if (fx) {
            fxControls.add(spinner)
            fxControls.add(container)
        }
    }

    private fun applyFxEnabledState(enabled: Boolean) {
        for (v in fxControls) {
            v.isEnabled = enabled
            if (v is LinearLayout) v.alpha = if (enabled) 1f else 0.45f
        }
    }

    private fun refreshStatus() {
        val imm = getSystemService(InputMethodManager::class.java)
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        val default = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val selected = default != null && default.contains(packageName)
        statusText.text = buildString {
            append("Включена в системе: ")
            append(if (enabled) "да" else "нет")
            append("\nВыбрана по умолчанию: ")
            append(if (selected) "да" else "нет")
            if (!enabled) append("\nСначала включите клавиатуру, затем выберите её в списке методов ввода.")
            if (enabled && !selected) append("\nОсталось выбрать Aura клавиатурой по умолчанию.")
            if (selected) append("\nВсё готово: открывайте любое текстовое поле.")
        }
    }

    private fun refreshPinnedList() {
        val pinned = ClipboardStore.pinned(this)
        pinnedListText.text = if (pinned.isEmpty()) {
            "Закреплённых фраз пока нет."
        } else {
            pinned.joinToString(separator = "\n", prefix = "Закреплённые:\n• ") { it }
        }
    }

    private fun setBool(key: String, v: Boolean) = prefs.edit().putBoolean(key, v).apply()
    private fun setInt(key: String, v: Int) = prefs.edit().putInt(key, v).apply()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
