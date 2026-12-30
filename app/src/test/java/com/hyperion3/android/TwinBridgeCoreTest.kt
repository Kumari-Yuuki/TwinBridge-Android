package com.hyperion3.android

import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.ui.unit.dp
import com.hyperion3.android.data.AppConfigStore
import com.hyperion3.android.i18n.EnStrings
import com.hyperion3.android.i18n.ZhStrings
import com.hyperion3.android.i18n.stringsFor
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.UiTheme
import com.hyperion3.android.output.DsuUdpServer
import com.hyperion3.android.output.GamepadKeyEngine
import com.hyperion3.android.output.OutputRouter
import com.hyperion3.android.output.TouchMappingEngine
import com.hyperion3.android.output.TouchProfilePresets
import com.hyperion3.android.output.XboxHidState
import com.hyperion3.android.protocol.HdRumble2
import com.hyperion3.android.protocol.ImuRaw
import com.hyperion3.android.protocol.Jc2Parser
import com.hyperion3.android.protocol.Ns2Bit
import com.hyperion3.android.protocol.QuatMotionDecoder
import com.hyperion3.android.protocol.StickCalibrator
import com.hyperion3.android.shizuku.ShizukuState
import com.hyperion3.android.shizuku.ShizukuStatus
import com.hyperion3.android.shizuku.UhidXboxGamepad
import com.hyperion3.android.ui.screens.ISSUES_URL
import com.hyperion3.android.ui.screens.KOFI_URL
import com.hyperion3.android.ui.screens.REPO_URL
import com.hyperion3.android.ui.screens.SPONSOR_URL
import com.hyperion3.android.ui.theme.resolveHyperionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.CRC32
import kotlin.math.abs

class TwinBridgeCoreTest {

    @Test
    fun parseRealNyxi63BytePacketsAndQuatImu() {
        val pktL = ByteArray(63)
        pktL[1] = (8 shl 2).toByte()
        pktL[2] = 0x18 // UP (0x08) | L (0x10)
        pktL[3] = 0x01 // CAPTURE (0x01)
        val sxL = 2048 + 600
        val syL = 2048 - 300
        pktL[5] = (sxL and 0xFF).toByte()
        pktL[6] = (((sxL ushr 8) and 0x0F) or ((syL and 0x0F) shl 4)).toByte()
        pktL[7] = ((syL ushr 4) and 0xFF).toByte()
        pktL[9] = (-24).toByte()
        pktL[10] = (-1).toByte()
        pktL[11] = 18
        pktL[12] = 0
        pktL[13] = 0
        pktL[0x0E] = 30
        pktL[0x0F + 2] = 1
        pktL[0x0F + 4] = 0
        val center25 = 0x0FFFFFF
        pktL[0x0F + 5] = ((center25 shl 1) and 0xFF).toByte()
        pktL[0x0F + 6] = ((center25 ushr 7) and 0xFF).toByte()
        pktL[0x0F + 7] = ((center25 ushr 15) and 0xFF).toByte()
        pktL[0x0F + 8] = ((center25 ushr 23) and 0x03).toByte()
        pktL[0x0F + 9] = (center25 and 0xFF).toByte()
        pktL[0x0F + 10] = ((center25 ushr 8) and 0xFF).toByte()
        pktL[0x0F + 11] = ((center25 ushr 16) and 0xFF).toByte()
        pktL[0x0F + 12] = (((center25 ushr 24) and 0x01) or ((center25 and 0x01) shl 7)).toByte()
        pktL[0x0F + 13] = ((center25 ushr 1) and 0xFF).toByte()
        pktL[0x0F + 14] = ((center25 ushr 9) and 0xFF).toByte()
        pktL[0x0F + 15] = ((center25 ushr 17) and 0xFF).toByte()
        val azQ16 = 4096 * 65536
        ByteBuffer.wrap(pktL).order(ByteOrder.LITTLE_ENDIAN).putInt(0x0F + 0x18, azQ16)

        val fL = Jc2Parser.parseReport07Left(pktL, QuatMotionDecoder())
        assertNotNull(fL)
        assertEquals("L", fL!!.side)
        assertEquals(100, fL.batteryPct)
        assertFalse(fL.charging)
        assertTrue((fL.buttons and Ns2Bit.UP) != 0)
        assertTrue((fL.buttons and Ns2Bit.L) != 0)
        assertTrue((fL.buttons and Ns2Bit.CAPTURE) != 0)
        assertEquals(sxL, fL.rawX)
        assertEquals(syL, fL.rawY)
        assertEquals(-24, fL.mouseDx)
        assertEquals(18, fL.mouseDy)
        assertTrue(fL.hasImu)
        assertEquals(4096, fL.imuRaw.az)

        val pktR = ByteArray(63)
        pktR[1] = ((9 shl 2) or 0x02).toByte()
        pktR[2] = 0x22 // A (0x02) | ZR (0x20)
        pktR[3] = 0x10 // C (0x10)
        pktR[5] = (2048 and 0xFF).toByte()
        pktR[6] = (((2048 ushr 8) and 0x0F) or ((2048 and 0x0F) shl 4)).toByte()
        pktR[7] = ((2048 ushr 4) and 0xFF).toByte()
        pktR[0x0F] = 30
        val fR = Jc2Parser.parseReport08Right(pktR, QuatMotionDecoder())
        assertNotNull(fR)
        assertEquals("R", fR!!.side)
        assertEquals(100, fR.batteryPct)
        assertTrue(fR.charging)
        assertTrue((fR.buttons and Ns2Bit.A) != 0)
        assertTrue((fR.buttons and Ns2Bit.ZR) != 0)
        assertTrue((fR.buttons and Ns2Bit.C) != 0)
        assertTrue(fR.hasImu)
    }

    @Test
    fun stickCalibrator2DRadialAndNoRimShrinkageRegression() {
        val cal = StickCalibrator(physTravel = 900f, deadzone = 0.02f, gamma = 1.0f)
        assertEquals(0f to 0f, cal.normalize("L", 2048, 2048))
        assertEquals(0f to 0f, cal.normalize("L", 2048 + 10, 2048 + 10))
        val (dx, dy) = cal.normalize("L", 2048 + 450, 2048 + 450)
        assertTrue(dx > 0.45f && abs(dx - dy) < 1e-5f)

        val (midBefore, _) = cal.normalize("L", 2048 + 450, 2048)
        val (overX, _) = cal.normalize("L", 2048 + 1400, 2048)
        val (midAfter, _) = cal.normalize("L", 2048 + 450, 2048)
        val (fullAfter, _) = cal.normalize("L", 2048 + 900, 2048)
        assertTrue(overX >= 0.999f && fullAfter >= 0.999f)
        assertTrue(abs(midAfter - midBefore) < 1e-5f && midAfter > 0.48f)
    }

    @Test
    fun hdRumble2ThreeSubframeAndSequenceCounter() {
        val s0 = HdRumble2.encodeJc2(32000f, 50000f)
        val s1 = HdRumble2.encodeJc2(10000f, 30000f)
        val s2 = HdRumble2.neutralJc2()
        val f1 = HdRumble2.buildFrame3Sub(s0, s1, s2)
        val f2 = HdRumble2.buildFrame3Sub(s0, s1, s2)

        assertEquals(17, f1.size)
        assertEquals(0x00.toByte(), f1[0])
        val seq1 = f1[1].toInt() and 0x0F
        val seq2 = f2[1].toInt() and 0x0F
        assertEquals((seq1 + 1) and 0x0F, seq2)
        assertEquals(0x50, f1[1].toInt() and 0xF0)
        assertTrue(f1.sliceArray(2 until 7).contentEquals(s0))
        assertTrue(f1.sliceArray(7 until 12).contentEquals(s1))
        assertTrue(f1.sliceArray(12 until 17).contentEquals(s2))
    }

    @Test
    fun touchMappingEngineMultiPointerAndCameraRecenter() {
        data class TouchCall(val action: Int, val count: Int, val ids: IntArray, val xs: FloatArray, val ys: FloatArray)
        val calls = ArrayList<TouchCall>()
        val engine = TouchMappingEngine { action, count, ids, xs, ys ->
            calls.add(TouchCall(action, count, ids, xs, ys))
        }
        val profile = TouchProfilePresets.builtInProfiles().first { it.id == "action_rpg" }
        val w = 2200
        val h = 1080

        engine.update(profile, w, h, lx = 0.8f, ly = 0f, rx = 0f, ry = 0f, buttons = 0)
        assertTrue(calls.isNotEmpty())
        assertEquals(MotionEvent.ACTION_DOWN, calls[0].action and MotionEvent.ACTION_MASK)
        assertEquals(1, calls[0].count)

        calls.clear()
        engine.update(profile, w, h, lx = 0.8f, ly = 0f, rx = 0f, ry = 0f, buttons = Ns2Bit.B)
        assertTrue(calls.any { (it.action and MotionEvent.ACTION_MASK) == MotionEvent.ACTION_POINTER_DOWN && it.count == 2 })

        calls.clear()
        for (step in 0 until 45) {
            engine.update(profile, w, h, lx = 0.8f, ly = 0f, rx = 1.0f, ry = 0f, buttons = Ns2Bit.B, cameraSpeedPx = 30f)
        }
        assertTrue(calls.any { (it.action and MotionEvent.ACTION_MASK) == MotionEvent.ACTION_POINTER_UP })
        assertTrue(calls.any { (it.action and MotionEvent.ACTION_MASK) == MotionEvent.ACTION_POINTER_DOWN })

        calls.clear()
        engine.reset()
        assertEquals(MotionEvent.ACTION_UP, calls.last().action and MotionEvent.ACTION_MASK)
        assertEquals(1, calls.last().count)
    }

    @Test
    fun gamepadEngineMapsButtonsAndAnalogAxes() {
        val keys = ArrayList<Pair<Int, Int>>()
        var lastJy = 0f
        val gp = GamepadKeyEngine(
            injectKey = { action, keyCode, _ -> keys.add(action to keyCode) },
            injectJoystick = { _, ly, _, _, _, _, _, _ -> lastJy = ly },
        )
        gp.update(Ns2Bit.B or Ns2Bit.ZL, lx = 0f, ly = 1.0f, rx = 0f, ry = 0f, nintendoLayout = false, leftStickAsDpad = false)
        assertTrue(keys.any { it.first == KeyEvent.ACTION_DOWN && it.second == KeyEvent.KEYCODE_BUTTON_A })
        assertTrue(keys.any { it.first == KeyEvent.ACTION_DOWN && it.second == KeyEvent.KEYCODE_BUTTON_L2 })
        assertTrue(lastJy < -0.99f)
    }

    @Test
    fun dsuUdpPacketFormatAndCrc32() {
        val pkt = DsuUdpServer.buildPadDataPacket(
            connected = true,
            packetNumber = 42,
            buttons = Ns2Bit.A or Ns2Bit.ZR,
            lx = 0.5f,
            ly = -0.5f,
            rx = 0f,
            ry = 1.0f,
            imu = ImuRaw(0, 0, 4096, 1638, 0, -819),
            batteryPct = 90,
            charging = false,
            timestampUs = 123456789L,
        )
        assertEquals(100, pkt.size)
        assertEquals("DSUS", String(pkt, 0, 4, Charsets.US_ASCII))
        val bb = ByteBuffer.wrap(pkt).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(1001, bb.getShort(4).toInt() and 0xFFFF)
        assertEquals(84, bb.getShort(6).toInt() and 0xFFFF)
        assertEquals(0x100002, bb.getInt(16))
        assertEquals(42, bb.getInt(32))

        val expectedCrc = bb.getInt(8)
        val copy = pkt.copyOf()
        ByteBuffer.wrap(copy).order(ByteOrder.LITTLE_ENDIAN).putInt(8, 0)
        val actualCrc = CRC32().apply { update(copy) }.value.toInt()
        assertEquals(expectedCrc, actualCrc)

        assertTrue(abs(bb.getFloat(84) - 1.0f) < 1e-4f)
        assertTrue(abs(bb.getFloat(88) - (1638f / 16.384f)) < 1e-3f)
    }

    @Test
    fun uhidXboxCreate2AndInput2BinaryFormat() {
        val createEv = UhidXboxGamepad.buildCreate2Event()
        assertEquals(UhidXboxGamepad.UHID_EVENT_SIZE, createEv.size)
        val cbb = ByteBuffer.wrap(createEv).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(UhidXboxGamepad.UHID_CREATE2, cbb.getInt(0))
        assertEquals(UhidXboxGamepad.REPORT_DESCRIPTOR.size, cbb.getShort(260).toInt() and 0xFFFF)
        assertEquals(UhidXboxGamepad.BUS_BLUETOOTH, cbb.getShort(262).toInt() and 0xFFFF)
        assertEquals(UhidXboxGamepad.XBOX_VID, cbb.getInt(264))
        assertEquals(UhidXboxGamepad.XBOX_PID, cbb.getInt(268))
        assertEquals(UhidXboxGamepad.XBOX_VERSION, cbb.getInt(272))

        val packed = GamepadKeyEngine.packXboxHidState(
            buttons = Ns2Bit.B or Ns2Bit.MINUS or Ns2Bit.ZR or Ns2Bit.UP or Ns2Bit.RIGHT,
            lx = 0f,
            ly = 1.0f,
            rx = 0f,
            ry = -1.0f,
            nintendoLayout = false,
            leftStickAsDpad = false,
        )
        assertTrue((packed.hidButtons and (1 shl 0)) != 0)
        assertTrue(packed.selectPressed)
        assertEquals(2, packed.hatCode)
        assertEquals(0f, packed.lt)
        assertEquals(1f, packed.rt)

        val inEv = UhidXboxGamepad.buildInput2Event(
            hidButtons = packed.hidButtons,
            selectPressed = packed.selectPressed,
            lx = packed.lx,
            ly = packed.ly,
            rx = packed.rx,
            ry = packed.ry,
            lt = packed.lt,
            rt = packed.rt,
            hatCode = packed.hatCode,
        )
        assertEquals(6 + UhidXboxGamepad.INPUT_REPORT_LEN, inEv.size)
        val ibb = ByteBuffer.wrap(inEv).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(UhidXboxGamepad.UHID_INPUT2, ibb.getInt(0))
        assertEquals(UhidXboxGamepad.INPUT_REPORT_LEN, ibb.getShort(4).toInt() and 0xFFFF)
        assertEquals(0x01.toByte(), inEv[6])
        assertEquals(32768, ibb.getShort(7).toInt() and 0xFFFF)
        assertEquals(0, ibb.getShort(9).toInt() and 0xFFFF)
        assertEquals(65535, ibb.getShort(13).toInt() and 0xFFFF)
        assertEquals(0, ibb.getShort(15).toInt() and 0xFFFF)
        assertEquals(1023, ibb.getShort(17).toInt() and 0xFFFF)
        assertEquals(2.toByte(), inEv[19])
        assertEquals(1, ibb.getShort(20).toInt() and 0xFFFF)
        assertEquals(0x01.toByte(), inEv[22])
    }

    @Test
    fun parseOfficialJoyCon2Report05LeftAndRight() {
        assertEquals(null, Jc2Parser.parseReport05(ByteArray(15), "L"))

        val cmds = Jc2Parser.buildOfficialCmd14InitCommands()
        assertEquals(4, cmds.size)
        for (c in cmds) {
            assertTrue(c.size >= 8)
            assertTrue((c[0].toInt() and 0xFF) != 0x15)
            assertEquals(0x91.toByte(), c[1])
            assertEquals(0x01.toByte(), c[2])
        }
        assertEquals(0x09, cmds[0][0].toInt() and 0xFF)
        assertEquals(0x0C, cmds[1][0].toInt() and 0xFF)
        assertEquals(0x37, cmds[1][8].toInt() and 0xFF)
        assertEquals(0x0C, cmds[2][0].toInt() and 0xFF)
        assertEquals(0x37, cmds[2][8].toInt() and 0xFF)
        assertEquals(0x0A, cmds[3][0].toInt() and 0xFF)

        assertEquals("ack", Jc2Parser.classifyCmd14Response(byteArrayOf(0x0C, 0x01, 0x00, 0x02), 0x0C, 0x02))
        assertEquals(null, Jc2Parser.classifyCmd14Response(byteArrayOf(0x0C, 0x01, 0x00, 0x04), 0x0C, 0x02))
        assertEquals("reject", Jc2Parser.classifyCmd14Response(byteArrayOf(0x00, 0x00, 0x00, 0x00), 0x0C, 0x02))

        val zeroImuPkt = ByteArray(60)
        val fZero = Jc2Parser.parseReport05(zeroImuPkt, "L")
        assertNotNull(fZero)
        assertEquals(false, fZero!!.hasImu)
        assertEquals(4096, fZero.imuRaw.az)

        assertEquals(100 to false, Jc2Parser.decodePowerByte((9 shl 2).toByte()))
        assertEquals(100 to true, Jc2Parser.decodePowerByte(((9 shl 2) or 0x02).toByte()))
        assertEquals(100 to false, Jc2Parser.decodePowerByte(0x20.toByte()))
        assertEquals(100 to true, Jc2Parser.decodePowerByte(0x21.toByte()))
        assertEquals(88 to false, Jc2Parser.decodePowerByte(0x1C.toByte()))
        assertEquals(50 to false, Jc2Parser.decodePowerByte(0x10.toByte()))

        val pktL = ByteArray(60)
        pktL[5] = 0x29
        pktL[6] = 0xE2.toByte()
        pktL[7] = 0x02
        val lx = 2048 - 500
        val ly = 2048 + 700
        pktL[10] = (lx and 0xFF).toByte()
        pktL[11] = (((lx ushr 8) and 0x0F) or ((ly and 0x0F) shl 4)).toByte()
        pktL[12] = ((ly ushr 4) and 0xFF).toByte()
        val bbL = ByteBuffer.wrap(pktL).order(ByteOrder.LITTLE_ENDIAN)
        bbL.putShort(31, 3775.toShort())
        pktL[33] = 0x00
        bbL.putShort(48, 100.toShort())
        bbL.putShort(50, (-200).toShort())
        bbL.putShort(52, 4096.toShort())
        bbL.putShort(54, 15.toShort())
        bbL.putShort(56, (-25).toShort())
        bbL.putShort(58, 35.toShort())

        val fL = Jc2Parser.parseReport05(pktL, "L")
        assertNotNull(fL)
        assertEquals("L", fL!!.side)
        assertEquals("0x05", fL.reportType)
        assertTrue((fL.buttons and Ns2Bit.UP) != 0)
        assertTrue((fL.buttons and Ns2Bit.GL) != 0)
        assertEquals(lx, fL.rawX)
        assertEquals(ly, fL.rawY)
        assertEquals(50, fL.batteryPct)
        assertEquals(false, fL.charging)
        assertTrue(fL.hasImu)
        assertEquals(4096, fL.imuRaw.az)

        val pktR = ByteArray(60)
        pktR[4] = 0x98.toByte()
        pktR[5] = 0x52
        pktR[7] = 0x01
        val rx = 2048 + 321
        val ry = 2048 - 123
        pktR[13] = (rx and 0xFF).toByte()
        pktR[14] = (((rx ushr 8) and 0x0F) or ((ry and 0x0F) shl 4)).toByte()
        pktR[15] = ((ry ushr 4) and 0xFF).toByte()
        val bbR = ByteBuffer.wrap(pktR).order(ByteOrder.LITTLE_ENDIAN)
        bbR.putShort(31, 4150.toShort())
        pktR[33] = 0x10
        bbR.putShort(48, (-10).toShort())
        bbR.putShort(50, 20.toShort())
        bbR.putShort(52, 4000.toShort())
        bbR.putShort(54, (-30).toShort())
        bbR.putShort(56, 40.toShort())
        bbR.putShort(58, (-50).toShort())

        val fR = Jc2Parser.parseReport05(pktR, "R")
        assertNotNull(fR)
        assertEquals("R", fR!!.side)
        assertTrue((fR.buttons and Ns2Bit.GR) != 0)
        assertEquals(100, fR.batteryPct)
        assertTrue(fR.charging)
        assertTrue(fR.hasImu)
    }

    @Test
    fun uiThemeDefaultsAndSwitching() {
        val def = AppConfig()
        assertEquals(UiTheme.LIQUID_GLASS, def.uiTheme)
        assertEquals(ColorMode.DARK, def.colorMode)
        assertEquals(GlassVariant.CLEAR, def.glassVariant)
        val steamLight = def.copy(
            uiTheme = UiTheme.STEAM,
            colorMode = ColorMode.LIGHT,
            glassVariant = GlassVariant.TINTED,
        )
        assertEquals(UiTheme.STEAM, steamLight.uiTheme)
        assertEquals(ColorMode.LIGHT, steamLight.colorMode)
        assertEquals(GlassVariant.TINTED, steamLight.glassVariant)
    }

    @Test
    fun appLanguageResolutionAndStringsAreComplete() {
        assertEquals(AppLanguage.SYSTEM, AppConfig().appLanguage)
        assertEquals(AppLanguage.ZH, AppLanguage.SYSTEM.resolve(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.ZH, AppLanguage.SYSTEM.resolve(Locale.TRADITIONAL_CHINESE))
        assertEquals(AppLanguage.EN, AppLanguage.SYSTEM.resolve(Locale.US))
        assertEquals(AppLanguage.EN, AppLanguage.SYSTEM.resolve(Locale.JAPAN))
        assertEquals(AppLanguage.ZH, AppLanguage.ZH.resolve(Locale.US))
        assertEquals(AppLanguage.EN, AppLanguage.EN.resolve(Locale.SIMPLIFIED_CHINESE))
        assertEquals(ZhStrings, stringsFor(AppLanguage.ZH))
        assertEquals(EnStrings, stringsFor(AppLanguage.EN))

        val preserved = AppConfigStore.sanitize(AppConfig(appLanguage = AppLanguage.EN, deadzone = 1f))
        assertEquals(AppLanguage.EN, preserved.appLanguage)
        assertEquals(0.30f, preserved.deadzone)

        assertEquals("简体中文", EnStrings.languageOptionLabel(AppLanguage.ZH))
        assertEquals("English", ZhStrings.languageOptionLabel(AppLanguage.EN))
        assertTrue(ZhStrings.headerTitle != EnStrings.headerTitle)
        assertTrue(ZhStrings.outputModeTitle(OutputMode.SHIZUKU_GAMEPAD) != EnStrings.outputModeTitle(OutputMode.SHIZUKU_GAMEPAD))
        assertTrue(ZhStrings.themeFullLabel(UiTheme.LIQUID_GLASS) != EnStrings.themeFullLabel(UiTheme.LIQUID_GLASS))
        assertTrue(ZhStrings.protocolLabel("0x05") != EnStrings.protocolLabel("0x05"))
        assertTrue(ZhStrings.profileName("action_rpg", "") != EnStrings.profileName("action_rpg", ""))
        val boundStatus = ShizukuStatus(installed = true, running = true, permissionGranted = true, serviceBound = true, uid = 2000, state = ShizukuState.BOUND)
        assertTrue(ZhStrings.shizukuSummary(boundStatus).contains("2000"))
        assertTrue(EnStrings.shizukuSummary(boundStatus).contains("2000"))
        assertTrue(ZhStrings.shizukuSummary(boundStatus) != EnStrings.shizukuSummary(boundStatus))
    }

    @Test
    fun steamStyleUsesRightAngledTokensAndGlassRemainsRounded() {
        val steamDark = resolveHyperionStyle(UiTheme.STEAM, ColorMode.DARK, GlassVariant.CLEAR, systemDark = true)
        val steamLight = resolveHyperionStyle(UiTheme.STEAM, ColorMode.LIGHT, GlassVariant.CLEAR, systemDark = false)
        for (st in listOf(steamDark, steamLight)) {
            assertFalse(st.isGlass)
            assertEquals(0.dp, st.cardCorner)
            assertEquals(0.dp, st.rowCorner)
            assertEquals(2.dp, st.pillCorner)
        }

        for (mode in listOf(ColorMode.DARK, ColorMode.LIGHT)) {
            for (variant in listOf(GlassVariant.CLEAR, GlassVariant.TINTED)) {
                val st = resolveHyperionStyle(UiTheme.LIQUID_GLASS, mode, variant, systemDark = mode == ColorMode.DARK)
                assertTrue(st.isGlass)
                assertEquals(20.dp, st.cardCorner)
                assertEquals(13.dp, st.rowCorner)
                assertEquals(24.dp, st.pillCorner)
            }
        }
    }

    @Test
    fun appConfigStoreSanitizesOutOfRangeValues() {
        val dirty = AppConfig(
            physTravel = 9999f,
            deadzone = -0.5f,
            responseCurve = 10f,
            cameraSpeedPx = 1f,
            activeProfileId = "",
        )
        val clean = AppConfigStore.sanitize(dirty)
        assertEquals(1600f, clean.physTravel)
        assertEquals(0f, clean.deadzone)
        assertEquals(2.2f, clean.responseCurve)
        assertEquals(8f, clean.cameraSpeedPx)
        assertEquals("action_rpg", clean.activeProfileId)
    }

    @Test
    fun outputRouterSwitchesBackendsRumblesAndStreamsDsu() {
        var uhidActive = true
        var uhidStopped = 0
        var lastUhid: XboxHidState? = null
        val rumbleSent = ArrayList<String>()
        var touchCalls = 0
        var dsuCalls = 0

        val profile = TouchProfilePresets.builtInProfiles().first()
        val router = OutputRouter(
            touchEngine = TouchMappingEngine { _, _, _, _, _ -> touchCalls++ },
            gamepadEngine = GamepadKeyEngine({ _, _, _ -> }, { _, _, _, _, _, _, _, _ -> }),
            screenBoundsProvider = { 2200 to 1080 },
            profileProvider = { profile },
            uhidActiveProvider = { uhidActive },
            uhidUpdate = { lastUhid = it },
            uhidStop = { uhidStopped++ },
            rumblePoll = { (200 shl 8) or 100 },
            rumbleSend = { side, _ -> rumbleSent.add(side) },
            dsuPublish = { _, _, _, _, _, _, _, _, _, _ -> dsuCalls++ },
        )

        router.dispatch(
            config = AppConfig(outputMode = OutputMode.SHIZUKU_GAMEPAD, dsuEnabled = true, enableRumble = true),
            anyConnected = true,
            buttons = Ns2Bit.B,
            lx = 0.5f,
            ly = 0f,
            rx = 0f,
            ry = 0f,
            imu = ImuRaw(),
            batteryPct = 80,
            charging = false,
            timestampUs = 1000L,
        )
        assertNotNull(lastUhid)
        assertEquals(listOf("L", "R"), rumbleSent)
        assertEquals(1, dsuCalls)

        router.onModeChanged(OutputMode.SHIZUKU_TOUCH)
        assertEquals(1, uhidStopped)
        uhidActive = false
        router.dispatch(
            config = AppConfig(outputMode = OutputMode.SHIZUKU_TOUCH, dsuEnabled = false),
            anyConnected = true,
            buttons = Ns2Bit.B,
            lx = 0.6f,
            ly = 0f,
            rx = 0f,
            ry = 0f,
            imu = ImuRaw(),
            batteryPct = 80,
            charging = false,
            timestampUs = 2000L,
        )
        assertTrue(touchCalls > 0)
        assertEquals(1, dsuCalls)
    }

    @Test
    fun aboutAndSponsorLinksAreValid() {
        val base = "https://github.com/Kumari-Yuuki/TwinBridge-Android"
        assertEquals(base, REPO_URL)
        assertEquals("$base/issues", ISSUES_URL)
        assertEquals("$base#sponsor", SPONSOR_URL)
        assertEquals("https://ko-fi.com/kumariyuuki", KOFI_URL)
        assertTrue(ISSUES_URL.endsWith("/issues"))
        assertTrue(SPONSOR_URL.endsWith("#sponsor"))
    }

    @Test
    fun outputRouterFusedUhidDispatchHandlesActiveFallbackAndRumble() {
        var fallbackCalls = 0
        var fusedCalls = 0
        var returnCode = -1
        val rumbleSent = ArrayList<String>()
        val profile = TouchProfilePresets.builtInProfiles().first()

        val router = OutputRouter(
            touchEngine = TouchMappingEngine { _, _, _, _, _ -> },
            gamepadEngine = GamepadKeyEngine({ _, _, _ -> fallbackCalls++ }, { _, _, _, _, _, _, _, _ -> fallbackCalls++ }),
            screenBoundsProvider = { 2200 to 1080 },
            profileProvider = { profile },
            uhidActiveProvider = { error("uhidActiveProvider should not be called when uhidDispatch is set") },
            uhidUpdate = { error("uhidUpdate should not be called when uhidDispatch is set") },
            uhidStop = {},
            rumblePoll = { error("rumblePoll should not be called when uhidDispatch is set") },
            rumbleSend = { side, _ -> rumbleSent.add(side) },
            dsuPublish = { _, _, _, _, _, _, _, _, _, _ -> },
            uhidDispatch = { _, _ ->
                fusedCalls++
                returnCode
            },
        )

        val cfg = AppConfig(outputMode = OutputMode.SHIZUKU_GAMEPAD, enableRumble = true, dsuEnabled = false)
        // Active, no rumble
        returnCode = -1
        router.dispatch(cfg, true, Ns2Bit.A, 0f, 0f, 0f, 0f, ImuRaw(), 90, false, 10L)
        assertEquals(1, fusedCalls)
        assertEquals(0, fallbackCalls)
        assertTrue(rumbleSent.isEmpty())

        // Active with rumble
        returnCode = (200 shl 8) or 100
        router.dispatch(cfg, true, Ns2Bit.A, 0f, 0f, 0f, 0f, ImuRaw(), 90, false, 20L)
        assertEquals(2, fusedCalls)
        assertEquals(listOf("L", "R"), rumbleSent)

        // Inactive (-2) falls back to GamepadKeyEngine
        returnCode = -2
        router.dispatch(cfg, true, Ns2Bit.B, 0f, 0f, 0f, 0f, ImuRaw(), 90, false, 30L)
        assertEquals(3, fusedCalls)
        assertTrue(fallbackCalls > 0)
    }

    @Test
    fun gamepadKeyEngineBitmaskAndVerticalStickKeepAlive() {
        val keys = ArrayList<Pair<Int, Int>>()
        var joyCalls = 0
        val gp = GamepadKeyEngine(
            injectKey = { action, code, _ -> keys.add(action to code) },
            injectJoystick = { _, _, _, _, _, _, _, _ -> joyCalls++ },
        )
        // Pure vertical stick hold should keep re-injecting joystick frames
        gp.update(Ns2Bit.B, 0f, 0.8f, 0f, 0f, nintendoLayout = false, leftStickAsDpad = false)
        gp.update(Ns2Bit.B, 0f, 0.8f, 0f, 0f, nintendoLayout = false, leftStickAsDpad = false)
        assertEquals(2, joyCalls)
        assertEquals(1, keys.count { it.first == KeyEvent.ACTION_DOWN && it.second == KeyEvent.KEYCODE_BUTTON_A })
        gp.reset()
        assertTrue(keys.any { it.first == KeyEvent.ACTION_UP && it.second == KeyEvent.KEYCODE_BUTTON_A })
    }

    @Test
    fun touchMappingEngineReleasesPointersOnProfileSwitch() {
        val actions = ArrayList<Int>()
        val engine = TouchMappingEngine { action, _, _, _, _ -> actions.add(action and MotionEvent.ACTION_MASK) }
        val profiles = TouchProfilePresets.builtInProfiles()
        assertTrue(profiles.size >= 2)
        engine.update(profiles[0], 2200, 1080, 0f, 0f, 0f, 0f, Ns2Bit.B)
        assertTrue(actions.contains(MotionEvent.ACTION_DOWN))
        actions.clear()
        engine.update(profiles[1], 2200, 1080, 0f, 0f, 0f, 0f, 0)
        assertTrue(actions.contains(MotionEvent.ACTION_UP))
    }
}
