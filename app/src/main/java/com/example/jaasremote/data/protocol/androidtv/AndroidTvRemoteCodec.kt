package com.example.jaasremote.data.protocol.androidtv

import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand

/**
 * Android TV Remote Protocol v2 remotemessage.proto encoder/decoder (TCP port 6466).
 *
 * RemoteMessage field numbers:
 *  - 1:  remote_configure
 *  - 2:  remote_set_active
 *  - 3:  remote_error
 *  - 8:  remote_ping_request (val1 = 1)
 *  - 9:  remote_ping_response (val1 = 1)
 *  - 10: remote_key_inject (key_code = 1, direction = 2)
 *  - 20: remote_ime_key_inject (app_info = 1, text_field_status = 2)
 *  - 21: remote_ime_batch_edit (ime_counter = 1, field_counter = 2, edit_info = 3)
 *  - 22: remote_ime_show_request (remote_text_field_status = 2)
 *  - 40: remote_start (started = 1)
 */
object AndroidTvRemoteCodec {

    const val DIRECTION_UNKNOWN = 0
    const val DIRECTION_START_LONG = 1
    const val DIRECTION_END_LONG = 2
    const val DIRECTION_SHORT = 3

    const val FEATURE_PING = 0x01
    const val FEATURE_KEY = 0x02
    const val FEATURE_POWER = 0x04
    const val FEATURE_VOLUME = 0x08
    const val FEATURE_IME = 0x10
    const val FEATURE_VOICE = 0x20
    const val FEATURE_AUDIO = 0x40
    const val FEATURE_APP_LINK = 0x200

    /** Exact feature mask used by androidtvremote2 (KEY | POWER | VOLUME | VOICE | AUDIO | APP_LINK = 622). */
    const val DEFAULT_FEATURE_MASK = 622

    /** Full client capability mask including PING and IME. */
    const val CLIENT_SUPPORTED_FEATURES =
        FEATURE_PING or FEATURE_KEY or FEATURE_POWER or FEATURE_VOLUME or
            FEATURE_IME or FEATURE_VOICE or FEATURE_AUDIO or FEATURE_APP_LINK

    fun negotiateActiveMask(tvCode1: Int): Int {
        if (tvCode1 == 0) return DEFAULT_FEATURE_MASK
        val intersection = tvCode1 and CLIENT_SUPPORTED_FEATURES
        return if (intersection != 0) intersection else DEFAULT_FEATURE_MASK
    }

    data class TextFieldStatusData(
        val counterField: Int,
        val value: String,
        val start: Int,
        val end: Int,
        val int5: Int,
        val label: String,
    )

    data class ImeEditObject(
        val start: Int,
        val end: Int,
        val value: String,
    )

    data class ImeEditInfo(
        val insert: Int,
        val imeObject: ImeEditObject,
    )

    sealed class ParsedRemoteMessage {
        data class Configure(val code1: Int, val model: String?, val vendor: String?) : ParsedRemoteMessage()
        data class SetActive(val active: Int) : ParsedRemoteMessage()
        data class PingRequest(val val1: Int, val val2: Int) : ParsedRemoteMessage()
        data class ImeKeyInject(
            val packageName: String?,
            val status: TextFieldStatusData?,
        ) : ParsedRemoteMessage()
        data class ImeBatchEdit(
            val imeCounter: Int,
            val fieldCounter: Int,
            val edits: List<ImeEditInfo>,
        ) : ParsedRemoteMessage()
        data class ImeShowRequest(
            val status: TextFieldStatusData?,
        ) : ParsedRemoteMessage()
        data class Start(val started: Boolean) : ParsedRemoteMessage()
        data class RemoteError(val value: Boolean) : ParsedRemoteMessage()
        data class Unknown(val fieldNumbers: List<Int>) : ParsedRemoteMessage()
    }

    fun encodeConfigure(
        featureMask: Int = DEFAULT_FEATURE_MASK,
        clientModel: String = "JAAS Remote",
        clientVendor: String = "JAAS",
        packageName: String = "com.jaas.remote",
        appVersion: String = "1.0.0",
    ): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(1) {
            writeVarintField(1, featureMask)
            writeMessageField(2) {
                writeStringField(1, clientModel)
                writeStringField(2, clientVendor)
                writeVarintField(3, 1) // unknown1 = 1
                writeStringField(4, "1") // unknown2
                writeStringField(5, packageName)
                writeStringField(6, appVersion)
            }
        }
    }.toByteArray()

    fun encodeSetActive(active: Int = DEFAULT_FEATURE_MASK): ByteArray =
        ProtoWireCodec.Writer().apply {
            writeMessageField(2) {
                writeVarintField(1, active)
            }
        }.toByteArray()

    fun encodePingResponse(val1: Int): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(9) {
            writeVarintField(1, val1)
        }
    }.toByteArray()

    fun encodePingRequest(val1: Int): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(8) {
            writeVarintField(1, val1)
        }
    }.toByteArray()

    fun encodeKeyInject(command: RemoteCommand, action: KeyAction): ByteArray {
        val direction = mapDirection(action)
        return ProtoWireCodec.Writer().apply {
            writeMessageField(10) {
                writeVarintField(1, mapKeyCode(command))
                writeVarintField(2, direction)
            }
        }.toByteArray()
    }

    fun encodeImeShowRequest(show: Boolean = true): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(22) {
            writeVarintField(1, if (show) 1 else 0)
        }
    }.toByteArray()

    /**
     * Encodes a real Android TV Remote v2 `RemoteImeBatchEdit` (field 21) message.
     * Supports ASCII, spaces, punctuation, and UTF-8 Unicode text.
     *
     * Note on indices: `start` and `end` are UTF-16 code unit indices matching Android EditText.
     */
    fun encodeImeBatchEdit(
        imeCounter: Int,
        fieldCounter: Int,
        text: String,
        start: Int,
        end: Int,
        insertCursor: Int = 1,
    ): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(21) {
            writeVarintField(1, imeCounter)
            writeVarintField(2, fieldCounter)
            writeMessageField(3) {
                writeVarintField(1, insertCursor)
                writeMessageField(2) {
                    writeVarintField(1, start)
                    writeVarintField(2, end)
                    writeStringField(3, text)
                }
            }
        }
    }.toByteArray()

    /**
     * Encodes `RemoteImeKeyInject` (field 20) carrying an app package + text field snapshot.
     */
    fun encodeImeKeyInject(
        packageName: String,
        status: TextFieldStatusData,
    ): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(20) {
            writeMessageField(1) {
                writeStringField(12, packageName)
            }
            writeMessageField(2) {
                writeVarintField(1, status.counterField)
                writeStringField(2, status.value)
                writeVarintField(3, status.start)
                writeVarintField(4, status.end)
                writeVarintField(5, status.int5)
                if (status.label.isNotEmpty()) {
                    writeStringField(6, status.label)
                }
            }
        }
    }.toByteArray()

    /**
     * Encodes `RemoteAppLinkLaunchRequest` (field 90 -> field 1 `app_link` string URI).
     * Allows launching YouTube, Netflix, Prime Video, Hotstar, TV Settings, etc. over
     * Wi-Fi ATV v2 even when Bluetooth is the active transport for keys or Companion is offline.
     */
    fun encodeAppLinkLaunch(appLink: String): ByteArray = ProtoWireCodec.Writer().apply {
        writeMessageField(90) {
            writeStringField(1, appLink)
        }
    }.toByteArray()

    fun mapDirection(action: KeyAction): Int = when (action) {
        KeyAction.TAP -> DIRECTION_SHORT
        KeyAction.LONG_PRESS_START -> DIRECTION_START_LONG
        KeyAction.LONG_PRESS_END -> DIRECTION_END_LONG
    }

    fun directionName(action: KeyAction): String = when (action) {
        KeyAction.TAP -> "SHORT(3)"
        KeyAction.LONG_PRESS_START -> "START_LONG(1)"
        KeyAction.LONG_PRESS_END -> "END_LONG(2)"
    }

    fun decode(bytes: ByteArray): ParsedRemoteMessage {
        val fields = ProtoWireCodec.parseFields(bytes)
        for (f in fields) {
            when (f.number) {
                1 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val code1 = sub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                    val infoBytes = sub.firstOrNull { it.number == 2 }?.bytes
                    val info = infoBytes?.let { ProtoWireCodec.parseFields(it) }.orEmpty()
                    val model = info.firstOrNull { it.number == 1 }?.bytes?.toString(Charsets.UTF_8)
                    val vendor = info.firstOrNull { it.number == 2 }?.bytes?.toString(Charsets.UTF_8)
                    return ParsedRemoteMessage.Configure(code1, model, vendor)
                }
                2 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val active = sub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                    return ParsedRemoteMessage.SetActive(active)
                }
                3 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val flag = sub.firstOrNull { it.number == 1 }?.varint == 1L
                    return ParsedRemoteMessage.RemoteError(flag)
                }
                8 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val v1 = sub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                    val v2 = sub.firstOrNull { it.number == 2 }?.varint?.toInt() ?: 0
                    return ParsedRemoteMessage.PingRequest(v1, v2)
                }
                20 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val appInfoBytes = sub.firstOrNull { it.number == 1 }?.bytes
                    val appPkg = appInfoBytes?.let { raw ->
                        ProtoWireCodec.parseFields(raw).firstOrNull { it.number == 12 }?.bytes?.toString(Charsets.UTF_8)
                    }
                    val statusBytes = sub.firstOrNull { it.number == 2 }?.bytes
                    val status = statusBytes?.let(::parseTextFieldStatus)
                    return ParsedRemoteMessage.ImeKeyInject(appPkg, status)
                }
                21 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val imeCounter = sub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                    val fieldCounter = sub.firstOrNull { it.number == 2 }?.varint?.toInt() ?: 0
                    val edits = sub.filter { it.number == 3 }.mapNotNull { editField ->
                        val editSub = ProtoWireCodec.parseFields(editField.bytes)
                        val insert = editSub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                        val objBytes = editSub.firstOrNull { it.number == 2 }?.bytes ?: return@mapNotNull null
                        val objSub = ProtoWireCodec.parseFields(objBytes)
                        val start = objSub.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0
                        val end = objSub.firstOrNull { it.number == 2 }?.varint?.toInt() ?: 0
                        val value = objSub.firstOrNull { it.number == 3 }?.bytes?.toString(Charsets.UTF_8).orEmpty()
                        ImeEditInfo(insert, ImeEditObject(start, end, value))
                    }
                    return ParsedRemoteMessage.ImeBatchEdit(imeCounter, fieldCounter, edits)
                }
                22 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val statusBytes = sub.firstOrNull { it.number == 2 }?.bytes
                        ?: sub.firstOrNull { it.number == 1 }?.bytes
                    val status = statusBytes?.let(::parseTextFieldStatus)
                    return ParsedRemoteMessage.ImeShowRequest(status)
                }
                40 -> {
                    val sub = ProtoWireCodec.parseFields(f.bytes)
                    val started = sub.firstOrNull { it.number == 1 }?.varint != 0L
                    return ParsedRemoteMessage.Start(started)
                }
            }
        }
        return ParsedRemoteMessage.Unknown(fields.map { it.number })
    }

    private fun parseTextFieldStatus(bytes: ByteArray): TextFieldStatusData {
        val fields = ProtoWireCodec.parseFields(bytes)
        return TextFieldStatusData(
            counterField = fields.firstOrNull { it.number == 1 }?.varint?.toInt() ?: 0,
            value = fields.firstOrNull { it.number == 2 }?.bytes?.toString(Charsets.UTF_8).orEmpty(),
            start = fields.firstOrNull { it.number == 3 }?.varint?.toInt() ?: 0,
            end = fields.firstOrNull { it.number == 4 }?.varint?.toInt() ?: 0,
            int5 = fields.firstOrNull { it.number == 5 }?.varint?.toInt() ?: 0,
            label = fields.firstOrNull { it.number == 6 }?.bytes?.toString(Charsets.UTF_8).orEmpty(),
        )
    }

    fun mapKeyCode(command: RemoteCommand): Int = command.androidKeyCode
}
