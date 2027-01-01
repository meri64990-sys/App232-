package com.aurakeyboard

import android.content.BroadcastReceiver
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.inputmethodservice.InputMethodService
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodSubtype

/**
 * Aura Keyboard IME service.
 *
 * Responsibilities are deliberately thin — all rendering/touch lives in
 * [KeyboardView]; this service only translates editor events into view state
 * and view callbacks into [InputConnection] operations:
 *  - IME action labels (Search/Done/Send/…), password-field detection;
 *  - optional game-mode auto-detection (landscape / NO_EXTRACT_UI);
 *  - clipboard monitoring with sensitive-clip filtering;
 *  - live settings propagation via [SharedPreferences] listener;
 *  - power-save notifications pushed into the view (no polling).
 */
class AuraInputMethodService : InputMethodService(), KeyboardView.Listener {

    private lateinit var prefs: SharedPreferences
    private var keyboardView: KeyboardView? = null

    /** Reused character buffer for commits — zero allocation per typed char. */
    private val commitBuffer = StringBuilder(2)
    private val extractedRequest = ExtractedTextRequest()

    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE
    private var noEnterAction: Boolean = false
    private var isMultiline: Boolean = false
    private var isPasswordEditor: Boolean = false

    private val prefsListener = object : SharedPreferences.OnSharedPreferenceChangeListener {
        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
            // Any setting (incl. toolbar-internal toggles written by the view
            // itself) is applied to the live keyboard immediately.
            keyboardView?.applySettings()
        }
    }

    private val clipListener = object : android.content.ClipboardManager.OnPrimaryClipChangedListener {
        override fun onPrimaryClipChanged() {
            onClipboardChanged()
        }
    }

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pm = getSystemService(PowerManager::class.java) ?: return
            keyboardView?.setPowerSaveMode(pm.isPowerSaveMode)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        val cm = getSystemService(android.content.ClipboardManager::class.java)
        cm?.addPrimaryClipChangedListener(clipListener)
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(powerSaveReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(powerSaveReceiver, filter)
        }
    }

    override fun onCreateInputView(): View {
        val view = KeyboardView(this)
        view.listener = this
        val pm = getSystemService(PowerManager::class.java)
        view.setPowerSaveMode(pm?.isPowerSaveMode == true)
        view.setAutoGameMode(computeAutoGame(null))
        keyboardView = view
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        updateEditorState(attribute)
    }

    override fun onStartInputView(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(attribute, restarting)
        updateEditorState(attribute)
    }

    override fun onCurrentInputMethodSubtypeChanged(subtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(subtype)
        val locale = subtype?.locale ?: ""
        val layout = if (locale.startsWith("ru")) Layouts.RU else Layouts.EN
        keyboardView?.setInitialLetterLayout(layout)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        keyboardView?.resetState()
    }

    override fun onDestroy() {
        try {
            prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        } catch (_: Throwable) {
        }
        try {
            getSystemService(android.content.ClipboardManager::class.java)
                ?.removePrimaryClipChangedListener(clipListener)
        } catch (_: Throwable) {
        }
        try {
            unregisterReceiver(powerSaveReceiver)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    // ---- editor state ----------------------------------------------------

    private fun updateEditorState(info: EditorInfo?) {
        val view = keyboardView ?: return
        currentImeAction = EditorInfo.IME_ACTION_NONE
        noEnterAction = false
        isMultiline = false
        isPasswordEditor = false
        var enterLabel = "Enter"
        if (info != null) {
            val options = info.imeOptions
            noEnterAction = options and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
            isMultiline = info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
            currentImeAction = options and EditorInfo.IME_MASK_ACTION
            val variation = info.inputType and InputType.TYPE_MASK_VARIATION
            isPasswordEditor = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            enterLabel = when {
                noEnterAction || isMultiline -> "Enter"
                currentImeAction == EditorInfo.IME_ACTION_SEARCH -> "Поиск"
                currentImeAction == EditorInfo.IME_ACTION_SEND -> "Отправка"
                currentImeAction == EditorInfo.IME_ACTION_DONE -> "Готово"
                currentImeAction == EditorInfo.IME_ACTION_GO -> "Перейти"
                currentImeAction == EditorInfo.IME_ACTION_NEXT -> "Далее"
                currentImeAction == EditorInfo.IME_ACTION_PREVIOUS -> "Назад"
                else -> "Enter"
            }
        }
        view.setEnterLabel(enterLabel)
        view.setEditorContext(isPasswordEditor)
        view.setAutoGameMode(computeAutoGame(info))
    }

    private fun computeAutoGame(info: EditorInfo?): Boolean {
        if (!Prefs.gameAuto(prefs)) return false
        val landscape =
            resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val noExtract = (info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_EXTRACT_UI != 0
        return landscape || noExtract
    }

    // ---- clipboard ---------------------------------------------------------

    private fun onClipboardChanged() {
        if (!Prefs.clipboard(prefs)) return
        if (isPasswordEditor) return // never record anything typed/copied in password fields
        val cm = getSystemService(android.content.ClipboardManager::class.java) ?: return
        val clip = cm.primaryClip ?: return
        val desc = cm.primaryClipDescription ?: return
        if (!desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN)) return
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                val extras = desc.extras
                if (extras != null && extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) return
            } catch (_: Throwable) {
                // Older OEM builds may not populate extras; mime/variation checks above still apply.
            }
        }
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(this)?.toString() ?: return
        if (text.isBlank() || text.length > 1000) return
        ClipboardStore.addHistory(this, text)
        keyboardView?.refreshClipboardPanel()
    }

    // ---- KeyboardView.Listener ----------------------------------------------

    override fun commitCodePoint(cp: Int) {
        val ic = currentInputConnection ?: return
        commitBuffer.setLength(0)
        commitBuffer.appendCodePoint(cp)
        ic.commitText(commitBuffer, 1)
    }

    override fun commitText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    override fun deleteOnce() {
        val ic = currentInputConnection ?: return
        ic.deleteSurroundingText(1, 0)
    }

    override fun deleteWord() {
        val ic = currentInputConnection ?: return
        // Collapse a selection first so word math operates on plain text before the cursor.
        try {
            val et = ic.getExtractedText(extractedRequest, 0)
            if (et != null && et.selectionEnd > et.selectionStart) {
                ic.setSelection(et.selectionStart, et.selectionStart)
            }
        } catch (_: Exception) {
        }
        val before = try {
            ic.getTextBeforeCursor(256, 0)?.toString()
        } catch (_: Exception) {
            null
        }
        if (before.isNullOrEmpty()) {
            ic.deleteSurroundingText(1, 0)
            return
        }
        var i = before.length
        while (i > 0 && before[i - 1].isWhitespace()) i--
        while (i > 0 && !before[i - 1].isWhitespace()) i--
        val count = before.length - i
        if (count > 0) ic.deleteSurroundingText(count, 0) else ic.deleteSurroundingText(1, 0)
    }

    override fun performEnter() {
        val ic = currentInputConnection ?: return
        if (!noEnterAction && !isMultiline && currentImeAction != EditorInfo.IME_ACTION_NONE) {
            try {
                if (ic.performEditorAction(currentImeAction)) return
            } catch (_: Exception) {
            }
        }
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0, 0))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER, 0, 0))
    }

    override fun currentSelectionStart(): Int {
        val ic = currentInputConnection ?: return -1
        return try {
            ic.getExtractedText(extractedRequest, 0)?.selectionStart ?: -1
        } catch (_: Exception) {
            -1
        }
    }

    override fun setSelection(pos: Int): Boolean {
        val ic = currentInputConnection ?: return false
        return try {
            ic.setSelection(pos, pos)
        } catch (_: Exception) {
            false
        }
    }

    override fun sendDpad(keyCode: Int, extendSelection: Boolean) {
        val ic = currentInputConnection ?: return
        val meta = if (extendSelection) KeyEvent.META_SHIFT_ON else 0
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    override fun openSettings() {
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    override fun clipboardHistory(): List<String> = ClipboardStore.history(this)

    override fun pinnedSnippets(): List<String> = ClipboardStore.pinned(this)

    override fun togglePinned(text: String) {
        ClipboardStore.togglePinned(this, text)
        keyboardView?.refreshClipboardPanel()
    }
}
