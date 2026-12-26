package com.pcdeck.control

import org.json.JSONArray
import org.json.JSONObject

enum class ButtonMode { HOLD, TOGGLE, TURBO }

data class ControlButton(
    val id: String,
    val label: String,
    val key: String,
    val x: Float,
    val y: Float,
    val size: Float = 72f,
    val alpha: Float = 0.7f,
    val mode: ButtonMode = ButtonMode.HOLD,
    val turboHz: Int = 10
)

data class ControlProfile(
    val name: String,
    val joystickRadius: Float = 120f,
    val deadZone: Float = 0.15f,
    val sensitivity: Float = 1.0f,
    val autoSprint: Boolean = true,
    val trackpadSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val haptic: Boolean = true,
    val buttons: List<ControlButton> = emptyList(),
    val wheelKeys: List<String> = listOf("I", "M", "F5", "Esc", "Tab", "Enter")
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("name", name)
        o.put("joystickRadius", joystickRadius)
        o.put("deadZone", deadZone)
        o.put("sensitivity", sensitivity)
        o.put("autoSprint", autoSprint)
        o.put("trackpadSensitivity", trackpadSensitivity)
        o.put("invertY", invertY)
        o.put("gyroEnabled", gyroEnabled)
        o.put("gyroSensitivity", gyroSensitivity)
        o.put("haptic", haptic)
        val arr = JSONArray()
        for (b in buttons) {
            val bo = JSONObject()
            bo.put("id", b.id)
            bo.put("label", b.label)
            bo.put("key", b.key)
            bo.put("x", b.x)
            bo.put("y", b.y)
            bo.put("size", b.size)
            bo.put("alpha", b.alpha)
            bo.put("mode", b.mode.name)
            bo.put("turboHz", b.turboHz)
            arr.put(bo)
        }
        o.put("buttons", arr)
        o.put("wheelKeys", JSONArray(wheelKeys))
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): ControlProfile {
            val buttons = mutableListOf<ControlButton>()
            val arr = o.optJSONArray("buttons")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val bo = arr.optJSONObject(i) ?: continue
                    buttons.add(
                        ControlButton(
                            id = bo.optString("id", "btn$i"),
                            label = bo.optString("label", bo.optString("key", "BTN")),
                            key = bo.optString("key", "Space"),
                            x = bo.optDouble("x", 0.8).toFloat(),
                            y = bo.optDouble("y", 0.7).toFloat(),
                            size = bo.optDouble("size", 72.0).toFloat(),
                            alpha = bo.optDouble("alpha", 0.7).toFloat(),
                            mode = try { ButtonMode.valueOf(bo.optString("mode", "HOLD")) } catch (_: Exception) { ButtonMode.HOLD },
                            turboHz = bo.optInt("turboHz", 10)
                        )
                    )
                }
            }
            val wheel = mutableListOf<String>()
            val warr = o.optJSONArray("wheelKeys")
            if (warr != null) for (i in 0 until warr.length()) wheel.add(warr.optString(i))
            return ControlProfile(
                name = o.optString("name", "Profile"),
                joystickRadius = o.optDouble("joystickRadius", 120.0).toFloat(),
                deadZone = o.optDouble("deadZone", 0.15).toFloat(),
                sensitivity = o.optDouble("sensitivity", 1.0).toFloat(),
                autoSprint = o.optBoolean("autoSprint", true),
                trackpadSensitivity = o.optDouble("trackpadSensitivity", 1.0).toFloat(),
                invertY = o.optBoolean("invertY", false),
                gyroEnabled = o.optBoolean("gyroEnabled", false),
                gyroSensitivity = o.optDouble("gyroSensitivity", 1.0).toFloat(),
                haptic = o.optBoolean("haptic", true),
                buttons = buttons,
                wheelKeys = if (wheel.isEmpty()) listOf("I", "M", "F5", "Esc", "Tab", "Enter") else wheel
            )
        }

        fun preset(name: String): ControlProfile = when (name) {
            "fps" -> ControlProfile(
                name = "FPS Shooter",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.62f),
                    ControlButton("crouch", "C", "KeyC", 0.88f, 0.78f),
                    ControlButton("reload", "R", "KeyR", 0.78f, 0.55f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.72f),
                    ControlButton("sprint", "Shift", "ShiftLeft", 0.68f, 0.82f),
                    ControlButton("aim", "RMB", "MouseRight", 0.93f, 0.45f),
                    ControlButton("fire", "LMB", "MouseLeft", 0.93f, 0.28f)
                )
            )
            "rpg" -> ControlProfile(
                name = "RPG / Open world",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.62f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.55f),
                    ControlButton("map", "M", "KeyM", 0.78f, 0.72f),
                    ControlButton("inventory", "I", "KeyI", 0.68f, 0.62f),
                    ControlButton("sprint", "Shift", "ShiftLeft", 0.68f, 0.82f),
                    ControlButton("attack", "LMB", "MouseLeft", 0.93f, 0.35f)
                )
            )
            "strategy" -> ControlProfile(
                name = "Strategy",
                buttons = listOf(
                    ControlButton("select", "LMB", "MouseLeft", 0.88f, 0.45f),
                    ControlButton("cancel", "Esc", "Escape", 0.78f, 0.55f),
                    ControlButton("pause", "Space", "Space", 0.88f, 0.65f),
                    ControlButton("speed", "Tab", "Tab", 0.78f, 0.72f),
                    ControlButton("camera", "RMB", "MouseRight", 0.93f, 0.35f)
                )
            )
            "platformer" -> ControlProfile(
                name = "Platformer",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.55f),
                    ControlButton("dash", "Shift", "ShiftLeft", 0.78f, 0.65f),
                    ControlButton("attack", "X", "KeyX", 0.88f, 0.72f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.82f)
                )
            )
            "racing" -> ControlProfile(
                name = "Racing",
                buttons = listOf(
                    ControlButton("gas", "W", "KeyW", 0.88f, 0.45f),
                    ControlButton("brake", "S", "KeyS", 0.88f, 0.65f),
                    ControlButton("handbrake", "Space", "Space", 0.78f, 0.55f),
                    ControlButton("nitro", "Shift", "ShiftLeft", 0.78f, 0.72f),
                    ControlButton("camera", "C", "KeyC", 0.68f, 0.62f)
                )
            )
            else -> ControlProfile(name = "Default")
        }
    }
}

object KeyMapper {
    fun toJsCode(key: String): String = when (key) {
        "Space" -> "Space"
        "ShiftLeft", "Shift" -> "ShiftLeft"
        "ShiftRight" -> "ShiftRight"
        "CtrlLeft", "Ctrl" -> "ControlLeft"
        "AltLeft", "Alt" -> "AltLeft"
        "Escape", "Esc" -> "Escape"
        "Enter" -> "Enter"
        "Tab" -> "Tab"
        "MouseLeft" -> "MouseLeft"
        "MouseRight" -> "MouseRight"
        else -> if (key.length == 1) "Key${key.uppercase()}" else key
    }

    fun toJsKey(key: String): String = when (key) {
        "Space" -> " "
        "ShiftLeft", "ShiftRight", "Shift" -> "Shift"
        "CtrlLeft", "Ctrl" -> "Control"
        "AltLeft", "Alt" -> "Alt"
        "Escape", "Esc" -> "Escape"
        "Enter" -> "Enter"
        "Tab" -> "Tab"
        "MouseLeft" -> "MouseLeft"
        "MouseRight" -> "MouseRight"
        else -> if (key.startsWith("Key") && key.length == 4) key[3].toString() else key
    }

    fun dispatchJs(webViewJs: (String) -> Unit, key: String, type: String) {
        val code = toJsCode(key)
        val k = toJsKey(key)
        val js = """
            (function(){
              var e = new KeyboardEvent('$type', {code:'$code', key:'$k', bubbles:true, cancelable:true});
              window.dispatchEvent(e);
              document.dispatchEvent(e);
              var ae = document.activeElement;
              if (ae && ae.dispatchEvent) ae.dispatchEvent(e);
            })();
        """.trimIndent()
        webViewJs(js)
    }

    fun comboJs(webViewJs: (String) -> Unit, keys: List<String>) {
        val parts = keys.map { "'${toJsCode(it)}'" }.joinToString(",")
        val js = """
            (function(){
              var codes = [$parts];
              codes.forEach(function(c){
                var e = new KeyboardEvent('keydown', {code:c, key:c, bubbles:true, cancelable:true});
                window.dispatchEvent(e); document.dispatchEvent(e);
              });
              codes.slice().reverse().forEach(function(c){
                var e = new KeyboardEvent('keyup', {code:c, key:c, bubbles:true, cancelable:true});
                window.dispatchEvent(e); document.dispatchEvent(e);
              });
            })();
        """.trimIndent()
        webViewJs(js)
    }
}
