package com.example.jaasremote.data.protocol.bluetooth

import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.RemoteCommand

/**
 * Valid, USB HID 1.11 / HID Usage Tables 1.12 compliant report descriptor and encoder.
 *
 * Combines three top-level Application Collections for Xiaomi Mi Box 4K / Android TV compatibility:
 *  - Report ID 1: Mouse (3 buttons + relative X, Y, Wheel) -> 4 bytes
 *  - Report ID 2: Keyboard (modifier byte + reserved + 6-key rollover array) -> 8 bytes
 *  - Report ID 3: Consumer Control (16-bit usage for Home, Back, Menu, Volume, Media, Power) -> 2 bytes LE
 */
object BluetoothHidReports {

    const val REPORT_ID_MOUSE: Int = 1
    const val REPORT_ID_KEYBOARD: Int = 2
    const val REPORT_ID_CONSUMER: Int = 3

    const val MOUSE_REPORT_SIZE = 4
    const val KEYBOARD_REPORT_SIZE = 8
    const val CONSUMER_REPORT_SIZE = 2

    val COMBINED_DESCRIPTOR: ByteArray = intArrayOf(
        // === Mouse (Report ID 1) ===
        0x05, 0x01,       // Usage Page (Generic Desktop Controls)
        0x09, 0x02,       // Usage (Mouse)
        0xA1, 0x01,       // Collection (Application)
        0x85, REPORT_ID_MOUSE, // Report ID (1)
        0x09, 0x01,       //   Usage (Pointer)
        0xA1, 0x00,       //   Collection (Physical)
        0x05, 0x09,       //     Usage Page (Button)
        0x19, 0x01,       //     Usage Minimum (Button 1 - Left)
        0x29, 0x03,       //     Usage Maximum (Button 3 - Middle)
        0x15, 0x00,       //     Logical Minimum (0)
        0x25, 0x01,       //     Logical Maximum (1)
        0x95, 0x03,       //     Report Count (3)
        0x75, 0x01,       //     Report Size (1)
        0x81, 0x02,       //     Input (Data, Variable, Absolute)
        0x95, 0x01,       //     Report Count (1)
        0x75, 0x05,       //     Report Size (5)
        0x81, 0x03,       //     Input (Constant, Variable, Absolute) - padding
        0x05, 0x01,       //     Usage Page (Generic Desktop Controls)
        0x09, 0x30,       //     Usage (X)
        0x09, 0x31,       //     Usage (Y)
        0x09, 0x38,       //     Usage (Wheel)
        0x15, 0x81,       //     Logical Minimum (-127)
        0x25, 0x7F,       //     Logical Maximum (127)
        0x75, 0x08,       //     Report Size (8)
        0x95, 0x03,       //     Report Count (3)
        0x81, 0x06,       //     Input (Data, Variable, Relative)
        0xC0,             //   End Collection (Physical)
        0xC0,             // End Collection (Application)

        // === Keyboard (Report ID 2) ===
        0x05, 0x01,       // Usage Page (Generic Desktop Controls)
        0x09, 0x06,       // Usage (Keyboard)
        0xA1, 0x01,       // Collection (Application)
        0x85, REPORT_ID_KEYBOARD, // Report ID (2)
        0x05, 0x07,       //   Usage Page (Keyboard/Keypad)
        0x19, 0xE0,       //   Usage Minimum (LeftControl)
        0x29, 0xE7,       //   Usage Maximum (Right GUI)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x01,       //   Logical Maximum (1)
        0x75, 0x01,       //   Report Size (1)
        0x95, 0x08,       //   Report Count (8)
        0x81, 0x02,       //   Input (Data, Variable, Absolute) - modifiers
        0x95, 0x01,       //   Report Count (1)
        0x75, 0x08,       //   Report Size (8)
        0x81, 0x03,       //   Input (Constant, Variable, Absolute) - reserved
        0x95, 0x06,       //   Report Count (6)
        0x75, 0x08,       //   Report Size (8)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x65,       //   Logical Maximum (101)
        0x05, 0x07,       //   Usage Page (Keyboard/Keypad)
        0x19, 0x00,       //   Usage Minimum (0)
        0x29, 0x65,       //   Usage Maximum (101)
        0x81, 0x00,       //   Input (Data, Array, Absolute) - keycodes
        0xC0,             // End Collection (Application)

        // === Consumer Control (Report ID 3) ===
        0x05, 0x0C,       // Usage Page (Consumer)
        0x09, 0x01,       // Usage (Consumer Control)
        0xA1, 0x01,       // Collection (Application)
        0x85, REPORT_ID_CONSUMER, // Report ID (3)
        0x15, 0x00,       //   Logical Minimum (0)
        0x26, 0xFF, 0x02, //   Logical Maximum (0x02FF)
        0x19, 0x00,       //   Usage Minimum (0x0000)
        0x2A, 0xFF, 0x02, //   Usage Maximum (0x02FF)
        0x75, 0x10,       //   Report Size (16)
        0x95, 0x01,       //   Report Count (1)
        0x81, 0x00,       //   Input (Data, Array, Absolute)
        0xC0,             // End Collection (Application)
    ).map { it.toByte() }.toByteArray()

    // --- Standard USB HID Keyboard Usage IDs (Usage Page 0x07) ---
    const val KEY_NONE = 0x00
    const val KEY_ENTER = 0x28
    const val KEY_ESCAPE = 0x29
    const val KEY_BACKSPACE = 0x2A
    const val KEY_TAB = 0x2B
    const val KEY_SPACE = 0x2C
    const val KEY_RIGHT = 0x4F
    const val KEY_LEFT = 0x50
    const val KEY_DOWN = 0x51
    const val KEY_UP = 0x52
    const val KEY_DELETE = 0x4C
    const val KEY_INSERT = 0x49
    const val KEY_PRINT_SCREEN = 0x46
    const val KEY_HOME = 0x4A
    const val KEY_END = 0x4D
    const val KEY_PAGE_UP = 0x4B
    const val KEY_PAGE_DOWN = 0x4E
    const val KEY_F1 = 0x3A
    const val KEY_F2 = 0x3B
    const val KEY_F3 = 0x3C
    const val KEY_F4 = 0x3D
    const val KEY_F5 = 0x3E
    const val KEY_F6 = 0x3F
    const val KEY_F7 = 0x40
    const val KEY_F8 = 0x41
    const val KEY_F9 = 0x42
    const val KEY_F10 = 0x43
    const val KEY_F11 = 0x44
    const val KEY_F12 = 0x45

    // --- Standard USB HID Consumer Control Usage IDs (Usage Page 0x0C) ---
    const val CONSUMER_NONE = 0x0000
    const val CONSUMER_POWER = 0x0030
    const val CONSUMER_MENU = 0x0040
    const val CONSUMER_MENU_PICK = 0x0041
    const val CONSUMER_MENU_UP = 0x0042
    const val CONSUMER_MENU_DOWN = 0x0043
    const val CONSUMER_MENU_LEFT = 0x0044
    const val CONSUMER_MENU_RIGHT = 0x0045
    const val CONSUMER_PLAY = 0x00B0
    const val CONSUMER_PAUSE = 0x00B1
    const val CONSUMER_FAST_FORWARD = 0x00B3
    const val CONSUMER_REWIND = 0x00B4
    const val CONSUMER_NEXT_TRACK = 0x00B5
    const val CONSUMER_PREV_TRACK = 0x00B6
    const val CONSUMER_STOP = 0x00B7
    const val CONSUMER_PLAY_PAUSE = 0x00CD
    const val CONSUMER_VOICE_COMMAND = 0x00CF
    const val CONSUMER_MUTE = 0x00E2
    const val CONSUMER_VOLUME_UP = 0x00E9
    const val CONSUMER_VOLUME_DOWN = 0x00EA
    const val CONSUMER_AC_HOME = 0x0223
    const val CONSUMER_AC_BACK = 0x0224

    /** Sealed representation of a single encoded HID input report. */
    data class HidReport(val reportId: Int, val data: ByteArray) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is HidReport) return false
            return reportId == other.reportId && data.contentEquals(other.data)
        }

        override fun hashCode(): Int = 31 * reportId + data.contentHashCode()
    }

    /** Encodes a 4-byte mouse report with buttons masked to valid bits and deltas clamped to -127..127. */
    fun encodeMouseReport(
        buttons: Int = HidMouseButton.NONE,
        dx: Int = 0,
        dy: Int = 0,
        wheel: Int = 0,
    ): ByteArray {
        val maskedButtons = buttons and (HidMouseButton.LEFT or HidMouseButton.RIGHT or HidMouseButton.MIDDLE)
        val clampedDx = dx.coerceIn(-127, 127)
        val clampedDy = dy.coerceIn(-127, 127)
        val clampedWheel = wheel.coerceIn(-127, 127)
        return byteArrayOf(
            maskedButtons.toByte(),
            clampedDx.toByte(),
            clampedDy.toByte(),
            clampedWheel.toByte(),
        )
    }

    /** Encodes an 8-byte boot-compatible keyboard report with optional modifiers and up to 6 key usages. */
    fun encodeKeyboardReport(
        modifiers: Int = HidKeyModifier.NONE,
        keyUsage: Int = KEY_NONE,
    ): ByteArray {
        return byteArrayOf(
            (modifiers and 0xFF).toByte(),
            0x00,
            (keyUsage and 0xFF).toByte(),
            0x00,
            0x00,
            0x00,
            0x00,
            0x00,
        )
    }

    val KEYBOARD_RELEASE: ByteArray = ByteArray(KEYBOARD_REPORT_SIZE)

    /** Encodes a 2-byte little-endian Consumer Control usage report. */
    fun encodeConsumerReport(usage: Int): ByteArray {
        val safe = usage.coerceIn(0, 0x02FF)
        return byteArrayOf(
            (safe and 0xFF).toByte(),
            ((safe shr 8) and 0xFF).toByte(),
        )
    }

    val CONSUMER_RELEASE: ByteArray = ByteArray(CONSUMER_REPORT_SIZE)

    /** Encodes a logical [RemoteCommand] to the appropriate HID press report for Android TV / MIBOX4. */
    fun encodeCommandPress(command: RemoteCommand): HidReport? = when (command) {
        // Navigation via standard Keyboard Arrows + Enter (universally mapped to DPAD on Android TV)
        RemoteCommand.UP -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_UP))
        RemoteCommand.DOWN -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_DOWN))
        RemoteCommand.LEFT -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_LEFT))
        RemoteCommand.RIGHT -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_RIGHT))
        RemoteCommand.OK -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_ENTER))

        // TV system & media via Consumer Control (Usage Page 0x0C)
        RemoteCommand.BACK -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_AC_BACK))
        RemoteCommand.HOME -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_AC_HOME))
        RemoteCommand.MENU -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_MENU))
        RemoteCommand.POWER -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_POWER))
        RemoteCommand.VOLUME_UP -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_VOLUME_UP))
        RemoteCommand.VOLUME_DOWN -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_VOLUME_DOWN))
        RemoteCommand.MUTE -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_MUTE))
        RemoteCommand.VOICE -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_VOICE_COMMAND))
        RemoteCommand.SETTINGS -> null
        RemoteCommand.PLAY_PAUSE -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_PLAY_PAUSE))
        RemoteCommand.MEDIA_PLAY -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_PLAY))
        RemoteCommand.MEDIA_PAUSE -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_PAUSE))
        RemoteCommand.MEDIA_STOP -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_STOP))
        RemoteCommand.MEDIA_REWIND -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_REWIND))
        RemoteCommand.MEDIA_FAST_FORWARD -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_FAST_FORWARD))
        RemoteCommand.MEDIA_PREVIOUS -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_PREV_TRACK))
        RemoteCommand.MEDIA_NEXT -> HidReport(REPORT_ID_CONSUMER, encodeConsumerReport(CONSUMER_NEXT_TRACK))

        // Editing & numeric keypad via Keyboard Usage Page 0x07
        RemoteCommand.SPACE -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_SPACE))
        RemoteCommand.ENTER -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_ENTER))
        RemoteCommand.DEL -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = KEY_BACKSPACE))
        RemoteCommand.NUM_1 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x1E))
        RemoteCommand.NUM_2 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x1F))
        RemoteCommand.NUM_3 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x20))
        RemoteCommand.NUM_4 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x21))
        RemoteCommand.NUM_5 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x22))
        RemoteCommand.NUM_6 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x23))
        RemoteCommand.NUM_7 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x24))
        RemoteCommand.NUM_8 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x25))
        RemoteCommand.NUM_9 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x26))
        RemoteCommand.NUM_0 -> HidReport(REPORT_ID_KEYBOARD, encodeKeyboardReport(keyUsage = 0x27))
    }

    /** Returns the matching zero release report for a given [reportId]. */
    fun releaseReportFor(reportId: Int): HidReport = when (reportId) {
        REPORT_ID_KEYBOARD -> HidReport(REPORT_ID_KEYBOARD, KEYBOARD_RELEASE)
        REPORT_ID_CONSUMER -> HidReport(REPORT_ID_CONSUMER, CONSUMER_RELEASE)
        else -> HidReport(REPORT_ID_MOUSE, encodeMouseReport())
    }

    data class HidKeyStroke(val modifiers: Int, val keyUsage: Int)

    /**
     * Maps a US-QWERTY ASCII character to its USB HID Keyboard usage + modifier mask.
     * Returns null for non-ASCII / Unicode characters (e.g. Malayalam) so callers can
     * honestly report unsupported characters instead of emitting bogus scancodes.
     */
    fun charToHidKey(ch: Char): HidKeyStroke? = when (ch) {
        in 'a'..'z' -> HidKeyStroke(HidKeyModifier.NONE, 0x04 + (ch - 'a'))
        in 'A'..'Z' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x04 + (ch - 'A'))
        in '1'..'9' -> HidKeyStroke(HidKeyModifier.NONE, 0x1E + (ch - '1'))
        '0' -> HidKeyStroke(HidKeyModifier.NONE, 0x27)
        '\n', '\r' -> HidKeyStroke(HidKeyModifier.NONE, KEY_ENTER)
        '\b' -> HidKeyStroke(HidKeyModifier.NONE, KEY_BACKSPACE)
        '\t' -> HidKeyStroke(HidKeyModifier.NONE, KEY_TAB)
        ' ' -> HidKeyStroke(HidKeyModifier.NONE, KEY_SPACE)
        '-' -> HidKeyStroke(HidKeyModifier.NONE, 0x2D)
        '_' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x2D)
        '=' -> HidKeyStroke(HidKeyModifier.NONE, 0x2E)
        '+' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x2E)
        '[' -> HidKeyStroke(HidKeyModifier.NONE, 0x2F)
        '{' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x2F)
        ']' -> HidKeyStroke(HidKeyModifier.NONE, 0x30)
        '}' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x30)
        '\\' -> HidKeyStroke(HidKeyModifier.NONE, 0x31)
        '|' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x31)
        ';' -> HidKeyStroke(HidKeyModifier.NONE, 0x33)
        ':' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x33)
        '\'' -> HidKeyStroke(HidKeyModifier.NONE, 0x34)
        '"' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x34)
        '`' -> HidKeyStroke(HidKeyModifier.NONE, 0x35)
        '~' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x35)
        ',' -> HidKeyStroke(HidKeyModifier.NONE, 0x36)
        '<' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x36)
        '.' -> HidReportSafe(0x37)
        '>' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x37)
        '/' -> HidKeyStroke(HidKeyModifier.NONE, 0x38)
        '?' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x38)
        '!' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x1E)
        '@' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x1F)
        '#' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x20)
        '$' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x21)
        '%' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x22)
        '^' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x23)
        '&' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x24)
        '*' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x25)
        '(' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x26)
        ')' -> HidKeyStroke(HidKeyModifier.LEFT_SHIFT, 0x27)
        else -> null
    }

    private fun HidReportSafe(usage: Int): HidKeyStroke = HidKeyStroke(HidKeyModifier.NONE, usage)

    /** Result of safely planning keyboard HID reports for a string. */
    data class TextEncodingPlan(
        val strokes: List<HidKeyStroke>,
        val unsupportedChars: List<Char>,
    ) {
        val hasUnsupported: Boolean get() = unsupportedChars.isNotEmpty()
    }

    fun planTextEncoding(text: String): TextEncodingPlan {
        val strokes = ArrayList<HidKeyStroke>(text.length)
        val unsupported = LinkedHashSet<Char>()
        for (ch in text) {
            val stroke = charToHidKey(ch)
            if (stroke != null) {
                strokes.add(stroke)
            } else {
                unsupported.add(ch)
            }
        }
        return TextEncodingPlan(strokes = strokes, unsupportedChars = unsupported.toList())
    }
}
