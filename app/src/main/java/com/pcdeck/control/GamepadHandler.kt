package com.pcdeck.control

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent

object GamepadHandler {

    fun listGamepads(): List<InputDevice> {
        val out = mutableListOf<InputDevice>()
        for (id in InputDevice.getDeviceIds()) {
            val d = InputDevice.getDevice(id) ?: continue
            if (d.sources and InputDevice.SOURCE_GAMEPAD != 0 ||
                d.sources and InputDevice.SOURCE_JOYSTICK != 0
            ) out.add(d)
        }
        return out
    }

    fun describe(device: InputDevice): String {
        val name = device.name
        val vendor = device.vendorId
        val product = device.productId
        return "$name (vendor=$vendor, product=$product)"
    }

    fun keyToControl(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "Space"
        KeyEvent.KEYCODE_BUTTON_B -> "KeyE"
        KeyEvent.KEYCODE_BUTTON_X -> "KeyR"
        KeyEvent.KEYCODE_BUTTON_Y -> "KeyF"
        KeyEvent.KEYCODE_BUTTON_L1 -> "KeyQ"
        KeyEvent.KEYCODE_BUTTON_R1 -> "KeyE"
        KeyEvent.KEYCODE_BUTTON_L2 -> "ShiftLeft"
        KeyEvent.KEYCODE_BUTTON_R2 -> "Space"
        KeyEvent.KEYCODE_BUTTON_START -> "Enter"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Tab"
        KeyEvent.KEYCODE_DPAD_UP -> "ArrowUp"
        KeyEvent.KEYCODE_DPAD_DOWN -> "ArrowDown"
        KeyEvent.KEYCODE_DPAD_LEFT -> "ArrowLeft"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "ArrowRight"
        else -> null
    }

    fun axisToMove(event: MotionEvent): Pair<Float, Float> {
        val x = event.getAxisValue(MotionEvent.AXIS_X)
        val y = event.getAxisValue(MotionEvent.AXIS_Y)
        return Pair(x, y)
    }

    fun isGamepadEvent(event: MotionEvent): Boolean {
        val src = event.source
        return src and InputDevice.SOURCE_GAMEPAD != 0 || src and InputDevice.SOURCE_JOYSTICK != 0
    }
}
