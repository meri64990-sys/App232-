package com.aurakeyboard

/** Key categories used by the touch/draw hot path (plain ints, no boxing). */
object KeyType {
    const val CHAR = 0
    const val SHIFT = 1
    const val BACKSPACE = 2
    const val SPACE = 3
    const val ENTER = 4
    const val GLOBE = 5
    const val MODE = 6
    const val SPACER = 7
}

/** Immutable key definition; turned into a live [Key] during geometry precompute. */
class KeyDef(
    val code: Int,          // Unicode code point for CHAR, negative sentinel otherwise
    val label: String,
    val type: Int,
    val weight: Float
)

/**
 * Layout tables. Building a layout allocates small arrays, but this happens
 * only on layout/settings/size changes — never while drawing or touching.
 */
object Layouts {
    const val EN = 0
    const val RU = 1
    const val NUMBERS = 2
    const val SYMBOLS = 3

    private fun ch(c: Char, w: Float = 1f) = KeyDef(c.code, c.toString(), KeyType.CHAR, w)
    private fun row(vararg defs: KeyDef): Array<KeyDef> = arrayOf(*defs)
    private fun wordRow(s: String): Array<KeyDef> =
        Array<KeyDef>(s.length) { i -> ch(s[i]) }

    fun build(layout: Int, numberRow: Boolean, enterLabel: String): Array<Array<KeyDef>> {
        val rows = ArrayList<Array<KeyDef>>()
        if (numberRow && (layout == EN || layout == RU)) {
            rows.add(wordRow("1234567890"))
        }
        when (layout) {
            EN -> {
                rows.add(wordRow("qwertyuiop"))
                val r2 = ArrayList<KeyDef>()
                r2.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                for (c in "asdfghjkl") r2.add(ch(c))
                r2.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                rows.add(r2.toTypedArray())
                rows.add(
                    row(
                        KeyDef(0, "", KeyType.SHIFT, 1.5f),
                        ch('z'), ch('x'), ch('c'), ch('v'), ch('b'), ch('n'), ch('m'),
                        KeyDef(0, "", KeyType.BACKSPACE, 1.5f)
                    )
                )
            }
            RU -> {
                rows.add(wordRow("йцукенгшщзхъ"))
                val r2 = ArrayList<KeyDef>()
                r2.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                for (c in "фывапролджэ") r2.add(ch(c))
                r2.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                rows.add(r2.toTypedArray())
                rows.add(
                    row(
                        KeyDef(0, "", KeyType.SHIFT, 1.5f),
                        ch('я'), ch('ч'), ch('с'), ch('м'), ch('и'), ch('т'), ch('ь'), ch('б'), ch('ю'),
                        KeyDef(0, "", KeyType.BACKSPACE, 1.5f)
                    )
                )
            }
            NUMBERS -> {
                rows.add(wordRow("1234567890"))
                rows.add(
                    row(
                        ch('-'), ch('/'), ch(':'), ch(';'), ch('('), ch(')'), ch('@'), ch('"'), ch('\'')
                    )
                )
                val r3 = ArrayList<KeyDef>()
                r3.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                for (c in "%&*+,.:?!") r3.add(ch(c))
                r3.add(KeyDef(0, "", KeyType.BACKSPACE, 1.5f))
                rows.add(r3.toTypedArray())
            }
            else -> { // SYMBOLS
                rows.add(wordRow("~`|•√π÷×¶∆"))
                rows.add(wordRow("£¥€₹™©®°+_"))
                val r3 = ArrayList<KeyDef>()
                r3.add(KeyDef(0, "", KeyType.SPACER, 0.5f))
                for (c in "=\\<>[]{}") r3.add(ch(c))
                r3.add(KeyDef(0, "", KeyType.BACKSPACE, 1.5f))
                rows.add(r3.toTypedArray())
            }
        }
        // Shared bottom action row.
        val modeLabel = when (layout) {
            NUMBERS -> "=\\<"
            SYMBOLS -> "ABC"
            else -> "123"
        }
        rows.add(
            row(
                KeyDef(0, modeLabel, KeyType.MODE, 1.35f),
                KeyDef(0, "", KeyType.GLOBE, 1.0f),
                KeyDef(0, "", KeyType.SPACE, 4.6f),
                KeyDef(0, enterLabel, KeyType.ENTER, 1.35f)
            )
        )
        return rows.toTypedArray()
    }

    /** Shift-modified code point for digits/symbols on the number page. */
    fun shiftedCode(code: Int): Int = when (code) {
        '1'.code -> '!'.code
        '2'.code -> '@'.code
        '3'.code -> '#'.code
        '4'.code -> '$'.code
        '5'.code -> '%'.code
        '6'.code -> '^'.code
        '7'.code -> '&'.code
        '8'.code -> '*'.code
        '9'.code -> '('.code
        '0'.code -> ')'.code
        '-'.code -> '_'.code
        '='.code -> '+'.code
        ','.code -> ';'.code
        '.'.code -> ':'.code
        '/'.code -> '?'.code
        else -> code
    }

    fun isLetterCode(code: Int): Boolean =
        (code in 'a'.code..'z'.code) || (code in 'A'.code..'Z'.code) ||
            (code in 0x430..0x44F) || (code in 0x410..0x42F) || code == 0x451 || code == 0x401

    /**
     * Long-press alternatives for a character code, or null if none.
     * Called only when the popup opens (not in the hot path).
     */
    fun alternatives(code: Int): String? {
        // Uppercase variant is offered implicitly by Shift; here we return
        // accent/symbol families per base character.
        val accents: String? = when (code) {
            'a'.code -> "àáâãäåæ"
            'e'.code -> "èéêë€"
            'i'.code -> "ìíîï"
            'o'.code -> "òóôõöøœ"
            'u'.code -> "ùúûü"
            'y'.code -> "ýÿ"
            'n'.code -> "ñ"
            'c'.code -> "ç"
            's'.code -> "ß$"
            '1'.code -> "!¡¹"
            '2'.code -> "@²"
            '3'.code -> "#³"
            '4'.code -> "$¢"
            '5'.code -> "%‰"
            '6'.code -> "^"
            '7'.code -> "&"
            '8'.code -> "*°"
            '9'.code -> "("
            '0'.code -> ")"
            '.'.code -> "…"
            ','.code -> "«»"
            '?'.code -> "¿"
            '!'.code -> "¡"
            '"'.code -> "«»„“”"
            '\''.code -> "‘’‚`"
            ':'.code -> "؛"
            ';'.code -> "·"
            '-'.code -> "—–−"
            '/'.code -> "\\|"
            '('.code -> "[{<"
            ')'.code -> "] } >".replace(" ", "")
            '@'.code -> "«@»"
            0x435.code -> "ё" // е -> ё (RU)
            0x44E.code -> ".," // ю -> . ,
            0x431.code -> ",." // б -> , .
            0x44B.code -> "ъ" // ы -> ъ
            else -> null
        }
        return accents
    }
}
