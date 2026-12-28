package com.hyperion3.android.shizuku

import android.system.Os
import android.system.OsConstants
import java.io.FileDescriptor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

class UhidXboxGamepad {
    @Volatile
    private var fd: FileDescriptor? = null

    @Volatile
    private var active = false

    @Volatile
    private var readerThread: Thread? = null

    @Volatile
    var lastError: String = ""
        private set

    private val writeLock = Any()
    private val inputBuf = ByteArray(6 + INPUT_REPORT_LEN)
    private val inputBb: ByteBuffer = ByteBuffer.wrap(inputBuf).order(ByteOrder.LITTLE_ENDIAN).apply {
        putInt(0, UHID_INPUT2)
        putShort(4, INPUT_REPORT_LEN.toShort())
    }
    private val pendingRumble = AtomicInteger(-1)

    fun isActive(): Boolean = active && fd != null

    @Synchronized
    fun start(): Boolean {
        if (isActive()) return true
        stop()
        return try {
            val opened = Os.open("/dev/uhid", OsConstants.O_RDWR, 0)
            try {
                val createPkt = buildCreate2Event()
                writeFully(opened, createPkt, createPkt.size)
                synchronized(writeLock) {
                    fd = opened
                    active = true
                }
                lastError = ""
                startReaderThread(opened)
                true
            } catch (t: Throwable) {
                try {
                    Os.close(opened)
                } catch (_: Throwable) {
                }
                throw t
            }
        } catch (t: Throwable) {
            lastError = "${t.javaClass.simpleName}: ${t.message}"
            synchronized(writeLock) {
                active = false
            }
            closeQuietly()
            false
        }
    }

    @Synchronized
    fun stop() {
        val curFd: FileDescriptor?
        synchronized(writeLock) {
            active = false
            curFd = fd
            fd = null
        }
        if (curFd != null) {
            try {
                val destroyPkt = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(UHID_DESTROY)
                    .array()
                Os.write(curFd, destroyPkt, 0, destroyPkt.size)
            } catch (_: Throwable) {
            }
            try {
                Os.close(curFd)
            } catch (_: Throwable) {
            }
        }
        val t = readerThread
        readerThread = null
        if (t != null && t !== Thread.currentThread()) {
            try {
                t.join(250)
            } catch (_: Throwable) {
            }
        }
    }

    fun update(
        hidButtons: Int,
        selectPressed: Boolean,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatCode: Int,
    ): Boolean {
        synchronized(writeLock) {
            val curFd = fd ?: return false
            if (!active) return false
            fillInput2Event(inputBuf, inputBb, hidButtons, selectPressed, lx, ly, rx, ry, lt, rt, hatCode)
            return try {
                Os.write(curFd, inputBuf, 0, inputBuf.size)
                true
            } catch (t: Throwable) {
                lastError = "${t.javaClass.simpleName}: ${t.message}"
                false
            }
        }
    }

    fun updateAndPollRumble(
        hidButtons: Int,
        selectPressed: Boolean,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatCode: Int,
        pollRumble: Boolean,
    ): Int {
        if (!update(hidButtons, selectPressed, lx, ly, rx, ry, lt, rt, hatCode)) {
            return -2
        }
        return if (pollRumble) pendingRumble.getAndSet(-1) else -1
    }

    fun pollRumble(): Int = pendingRumble.getAndSet(-1)

    private fun startReaderThread(opened: FileDescriptor) {
        val t = Thread({
            val buf = ByteArray(UHID_EVENT_SIZE)
            while (active) {
                try {
                    val n = Os.read(opened, buf, 0, buf.size)
                    if (n >= 4) {
                        val bb = ByteBuffer.wrap(buf, 0, n).order(ByteOrder.LITTLE_ENDIAN)
                        val evType = bb.getInt(0)
                        if (evType == UHID_OUTPUT && n >= 4103) {
                            val rsize = bb.getShort(4100).toInt() and 0xFFFF
                            val reportId = buf[4].toInt() and 0xFF
                            if (reportId == 0x03 && rsize >= 7) {
                                val strong = ((buf[6].toInt() and 0xFF) * 255 / 100).coerceIn(0, 255)
                                val weak = ((buf[7].toInt() and 0xFF) * 255 / 100).coerceIn(0, 255)
                                pendingRumble.set((strong shl 8) or weak)
                            }
                        }
                    } else if (n == 0) {
                        break
                    }
                } catch (_: Throwable) {
                    if (!active) break
                    try {
                        Thread.sleep(15)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }
        }, "uhid-reader")
        t.isDaemon = true
        readerThread = t
        t.start()
    }

    private fun writeFully(fileDesc: FileDescriptor, data: ByteArray, len: Int) {
        var off = 0
        while (off < len) {
            val written = Os.write(fileDesc, data, off, len - off)
            if (written <= 0) throw IllegalStateException("short uhid write ($off/$len)")
            off += written
        }
    }

    private fun closeQuietly() {
        val curFd = fd ?: return
        fd = null
        try {
            Os.close(curFd)
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val UHID_DESTROY = 1
        const val UHID_START = 2
        const val UHID_STOP = 3
        const val UHID_OPEN = 4
        const val UHID_CLOSE = 5
        const val UHID_OUTPUT = 6
        const val UHID_CREATE2 = 11
        const val UHID_INPUT2 = 12
        const val UHID_EVENT_SIZE = 4376

        const val BUS_BLUETOOTH = 0x05
        const val XBOX_VID = 0x045E
        const val XBOX_PID = 0x02FD
        const val XBOX_VERSION = 0x0903
        const val DEVICE_NAME = "Xbox Wireless Controller"
        const val INPUT_REPORT_LEN = 17

        /**
         * Xbox One S Bluetooth (045E:02FD) HID Report Descriptor matching Android
         * /system/usr/keylayout/Vendor_045e_Product_02fd.kl (X, Y, Z, Rz, Brake,
         * Accelerator, 4-bit Hat, 15 Buttons, Consumer AC Back, Output Report 0x03).
         */
        val REPORT_DESCRIPTOR: ByteArray = byteArrayOf(
            0x05, 0x01, // Usage Page (Generic Desktop)
            0x09, 0x05, // Usage (Game Pad)
            0xA1.toByte(), 0x01, // Collection (Application)
            0x85.toByte(), 0x01, // Report ID (1)
            // Sticks X, Y (left) & Z, Rz (right): 4 x u16 (0..65535)
            0x09, 0x01, // Usage (Pointer)
            0xA1.toByte(), 0x00, // Collection (Physical)
            0x09, 0x30, // Usage (X)
            0x09, 0x31, // Usage (Y)
            0x15, 0x00, // Logical Minimum (0)
            0x27, 0xFF.toByte(), 0xFF.toByte(), 0x00, 0x00, // Logical Maximum (65535)
            0x95.toByte(), 0x02, // Report Count (2)
            0x75, 0x10, // Report Size (16)
            0x81.toByte(), 0x02, // Input (Data,Var,Abs)
            0xC0.toByte(), // End Collection
            0x09, 0x01, // Usage (Pointer)
            0xA1.toByte(), 0x00, // Collection (Physical)
            0x09, 0x32, // Usage (Z)
            0x09, 0x35, // Usage (Rz)
            0x15, 0x00,
            0x27, 0xFF.toByte(), 0xFF.toByte(), 0x00, 0x00,
            0x95.toByte(), 0x02,
            0x75, 0x10,
            0x81.toByte(), 0x02,
            0xC0.toByte(), // End Collection
            // Triggers Brake (LTRIGGER) & Accelerator (RTRIGGER): 2 x u16 (0..1023)
            0x05, 0x02, // Usage Page (Simulation Controls)
            0x09, 0xC5.toByte(), // Usage (Brake)
            0x15, 0x00,
            0x26, 0xFF.toByte(), 0x03, // Logical Maximum (1023)
            0x95.toByte(), 0x01,
            0x75, 0x10,
            0x81.toByte(), 0x02,
            0x05, 0x02, // Usage Page (Simulation Controls)
            0x09, 0xC4.toByte(), // Usage (Accelerator)
            0x15, 0x00,
            0x26, 0xFF.toByte(), 0x03,
            0x95.toByte(), 0x01,
            0x75, 0x10,
            0x81.toByte(), 0x02,
            // Hat Switch: 4 bits + 4-bit padding
            0x05, 0x01, // Usage Page (Generic Desktop)
            0x09, 0x39, // Usage (Hat switch)
            0x15, 0x01, // Logical Min (1)
            0x25, 0x08, // Logical Max (8)
            0x35, 0x00, // Physical Min (0)
            0x46, 0x3B, 0x01, // Physical Max (315)
            0x66, 0x14, 0x00, // Unit (Eng Rot: Angular Pos)
            0x75, 0x04, // Report Size (4)
            0x95.toByte(), 0x01, // Report Count (1)
            0x81.toByte(), 0x42, // Input (Data,Var,Abs,Null)
            0x75, 0x04,
            0x95.toByte(), 0x01,
            0x81.toByte(), 0x03, // Input (Const)
            // Buttons 1..15 + 1-bit padding
            0x05, 0x09, // Usage Page (Button)
            0x19, 0x01, // Usage Min (Button 1)
            0x29, 0x0F, // Usage Max (Button 15)
            0x15, 0x00,
            0x25, 0x01,
            0x75, 0x01,
            0x95.toByte(), 0x0F,
            0x81.toByte(), 0x02,
            0x75, 0x01,
            0x95.toByte(), 0x01,
            0x81.toByte(), 0x03,
            // Consumer AC Back (Select) + 7-bit padding
            0x05, 0x0C, // Usage Page (Consumer)
            0x0A, 0x24, 0x02, // Usage (AC Back 0x0224)
            0x15, 0x00,
            0x25, 0x01,
            0x95.toByte(), 0x01,
            0x75, 0x01,
            0x81.toByte(), 0x02,
            0x95.toByte(), 0x01,
            0x75, 0x07,
            0x81.toByte(), 0x03,
            // Output Report 0x03 (8 bytes rumble)
            0x05, 0x0F, // Usage Page (Physical Interface)
            0x09, 0x21, // Usage (Set Effect Report)
            0x85.toByte(), 0x03, // Report ID (3)
            0xA1.toByte(), 0x02, // Collection (Logical)
            0x09, 0x97.toByte(),
            0x15, 0x00,
            0x25, 0x01,
            0x75, 0x04,
            0x95.toByte(), 0x01,
            0x91.toByte(), 0x02, // Output
            0x75, 0x04,
            0x95.toByte(), 0x01,
            0x91.toByte(), 0x03,
            0x09, 0x70,
            0x15, 0x00,
            0x25, 0x64, // Max 100
            0x75, 0x08,
            0x95.toByte(), 0x04,
            0x91.toByte(), 0x02,
            0x09, 0x50,
            0x66, 0x01, 0x10,
            0x55, 0x0E,
            0x15, 0x00,
            0x26, 0xFF.toByte(), 0x00,
            0x75, 0x08,
            0x95.toByte(), 0x01,
            0x91.toByte(), 0x02,
            0x09, 0xA7.toByte(),
            0x95.toByte(), 0x02,
            0x91.toByte(), 0x02,
            0xC0.toByte(),
            0xC0.toByte(),
        )

        fun buildCreate2Event(): ByteArray {
            val buf = ByteArray(UHID_EVENT_SIZE)
            val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
            bb.putInt(0, UHID_CREATE2)
            val nameBytes = DEVICE_NAME.toByteArray(Charsets.US_ASCII)
            nameBytes.copyInto(buf, destinationOffset = 4, startIndex = 0, endIndex = minOf(127, nameBytes.size))
            val uniqBytes = "98:B6:EA:C4:26:DE".toByteArray(Charsets.US_ASCII)
            uniqBytes.copyInto(buf, destinationOffset = 196, startIndex = 0, endIndex = minOf(63, uniqBytes.size))

            bb.putShort(260, REPORT_DESCRIPTOR.size.toShort())
            bb.putShort(262, BUS_BLUETOOTH.toShort())
            bb.putInt(264, XBOX_VID)
            bb.putInt(268, XBOX_PID)
            bb.putInt(272, XBOX_VERSION)
            bb.putInt(276, 0) // country
            REPORT_DESCRIPTOR.copyInto(buf, destinationOffset = 280)
            return buf
        }

        internal fun fillInput2Event(
            buf: ByteArray,
            bb: ByteBuffer,
            hidButtons: Int,
            selectPressed: Boolean,
            lx: Float,
            ly: Float,
            rx: Float,
            ry: Float,
            lt: Float,
            rt: Float,
            hatCode: Int,
        ) {
            bb.putInt(0, UHID_INPUT2)
            bb.putShort(4, INPUT_REPORT_LEN.toShort())

            fun stickU16(v: Float): Short {
                val u = ((v.coerceIn(-1f, 1f) + 1.0f) * 32767.5f).roundToInt().coerceIn(0, 65535)
                return u.toShort()
            }

            fun trigU16(v: Float): Short {
                return (v.coerceIn(0f, 1f) * 1023f).roundToInt().coerceIn(0, 1023).toShort()
            }

            // Input Report ID = 0x01 (byte offset 6 in uhid_event)
            buf[6] = 0x01
            bb.putShort(7, stickU16(lx))
            bb.putShort(9, stickU16(-ly)) // HID/Android Y: 0=UP, 65535=DOWN
            bb.putShort(11, stickU16(rx))
            bb.putShort(13, stickU16(-ry))
            bb.putShort(15, trigU16(lt))
            bb.putShort(17, trigU16(rt))
            buf[19] = (hatCode.coerceIn(0, 8) and 0x0F).toByte()
            bb.putShort(20, (hidButtons and 0x7FFF).toShort())
            buf[22] = if (selectPressed) 0x01 else 0x00
        }

        fun buildInput2Event(
            hidButtons: Int,
            selectPressed: Boolean,
            lx: Float,
            ly: Float,
            rx: Float,
            ry: Float,
            lt: Float,
            rt: Float,
            hatCode: Int,
        ): ByteArray {
            val buf = ByteArray(6 + INPUT_REPORT_LEN)
            val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
            fillInput2Event(buf, bb, hidButtons, selectPressed, lx, ly, rx, ry, lt, rt, hatCode)
            return buf
        }
    }
}
