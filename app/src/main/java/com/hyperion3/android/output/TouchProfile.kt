package com.hyperion3.android.output

import android.content.Context
import com.hyperion3.android.protocol.Ns2Bit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class WidgetKind {
    LEFT_STICK,
    RIGHT_CAMERA,
    RIGHT_STICK,
    BUTTON,
}

data class TouchWidget(
    val id: String,
    val label: String,
    val kind: WidgetKind,
    val buttonBit: Int = 0,
    val xNorm: Float,
    val yNorm: Float,
    val radiusNorm: Float = 0.08f,
)

data class TouchProfile(
    val id: String,
    val name: String,
    val outer: List<TouchWidget>,
    val inner: List<TouchWidget>,
) {
    fun widgetsForScreen(widthPx: Int, heightPx: Int): List<TouchWidget> {
        val isWideFoldedOpen = minOf(widthPx, heightPx) >= 1200 || (widthPx.toFloat() / maxOf(1, heightPx)) in 0.72f..1.38f
        return if (isWideFoldedOpen) inner else outer
    }

    fun withUpdatedWidgets(isInner: Boolean, widgets: List<TouchWidget>): TouchProfile {
        return if (isInner) copy(inner = widgets) else copy(outer = widgets)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("outer", widgetsToJson(outer))
        put("inner", widgetsToJson(inner))
    }

    companion object {
        private fun widgetsToJson(list: List<TouchWidget>): JSONArray = JSONArray().apply {
            for (w in list) {
                put(JSONObject().apply {
                    put("id", w.id)
                    put("label", w.label)
                    put("kind", w.kind.name)
                    put("buttonBit", w.buttonBit)
                    put("xNorm", w.xNorm.toDouble())
                    put("yNorm", w.yNorm.toDouble())
                    put("radiusNorm", w.radiusNorm.toDouble())
                })
            }
        }

        private fun widgetsFromJson(arr: JSONArray?): List<TouchWidget> {
            if (arr == null) return emptyList()
            val out = ArrayList<TouchWidget>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kind = runCatching { WidgetKind.valueOf(o.optString("kind", "BUTTON")) }
                    .getOrDefault(WidgetKind.BUTTON)
                out.add(
                    TouchWidget(
                        id = o.optString("id", "btn_$i"),
                        label = o.optString("label", "BTN"),
                        kind = kind,
                        buttonBit = o.optInt("buttonBit", 0),
                        xNorm = o.optDouble("xNorm", 0.5).toFloat().coerceIn(0.03f, 0.97f),
                        yNorm = o.optDouble("yNorm", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                        radiusNorm = o.optDouble("radiusNorm", 0.08).toFloat().coerceIn(0.03f, 0.25f),
                    )
                )
            }
            return out
        }

        fun fromJson(obj: JSONObject): TouchProfile? {
            val id = obj.optString("id", "")
            val name = obj.optString("name", "")
            if (id.isBlank()) return null
            val outer = widgetsFromJson(obj.optJSONArray("outer"))
            val inner = widgetsFromJson(obj.optJSONArray("inner"))
            if (outer.isEmpty() || inner.isEmpty()) return null
            return TouchProfile(id, name, outer, inner)
        }
    }
}

object TouchProfilePresets {
    fun builtInProfiles(): List<TouchProfile> = listOf(
        actionRpgPreset(),
        fpsPreset(),
        mobaPreset(),
    )

    private fun actionRpgPreset(): TouchProfile {
        val commonOuter = listOf(
            TouchWidget("ls", "左摇杆", WidgetKind.LEFT_STICK, 0, 0.16f, 0.72f, 0.11f),
            TouchWidget("cam", "右摇杆视角", WidgetKind.RIGHT_CAMERA, 0, 0.68f, 0.45f, 0.14f),
            TouchWidget("atk", "B / 攻击", WidgetKind.BUTTON, Ns2Bit.B, 0.87f, 0.78f),
            TouchWidget("dodge", "A / 冲刺", WidgetKind.BUTTON, Ns2Bit.A, 0.92f, 0.61f),
            TouchWidget("skill", "X / 战技", WidgetKind.BUTTON, Ns2Bit.X, 0.79f, 0.63f),
            TouchWidget("burst", "Y / 爆发", WidgetKind.BUTTON, Ns2Bit.Y, 0.74f, 0.80f),
            TouchWidget("jump", "R / 跳跃", WidgetKind.BUTTON, Ns2Bit.R, 0.86f, 0.44f),
            TouchWidget("heavy", "ZR / 瞄准重击", WidgetKind.BUTTON, Ns2Bit.ZR, 0.77f, 0.47f),
            TouchWidget("l_btn", "L / 快捷", WidgetKind.BUTTON, Ns2Bit.L, 0.12f, 0.34f),
            TouchWidget("zl_btn", "ZL / 互动", WidgetKind.BUTTON, Ns2Bit.ZL, 0.64f, 0.56f),
            TouchWidget("d_up", "↑", WidgetKind.BUTTON, Ns2Bit.UP, 0.93f, 0.25f),
            TouchWidget("d_down", "↓", WidgetKind.BUTTON, Ns2Bit.DOWN, 0.93f, 0.37f),
            TouchWidget("d_left", "←", WidgetKind.BUTTON, Ns2Bit.LEFT, 0.88f, 0.31f),
            TouchWidget("d_right", "→", WidgetKind.BUTTON, Ns2Bit.RIGHT, 0.96f, 0.31f),
        )
        val commonInner = listOf(
            TouchWidget("ls", "左摇杆", WidgetKind.LEFT_STICK, 0, 0.15f, 0.76f, 0.10f),
            TouchWidget("cam", "右摇杆视角", WidgetKind.RIGHT_CAMERA, 0, 0.68f, 0.46f, 0.14f),
            TouchWidget("atk", "B / 攻击", WidgetKind.BUTTON, Ns2Bit.B, 0.88f, 0.80f),
            TouchWidget("dodge", "A / 冲刺", WidgetKind.BUTTON, Ns2Bit.A, 0.93f, 0.65f),
            TouchWidget("skill", "X / 战技", WidgetKind.BUTTON, Ns2Bit.X, 0.80f, 0.66f),
            TouchWidget("burst", "Y / 爆发", WidgetKind.BUTTON, Ns2Bit.Y, 0.75f, 0.82f),
            TouchWidget("jump", "R / 跳跃", WidgetKind.BUTTON, Ns2Bit.R, 0.88f, 0.49f),
            TouchWidget("heavy", "ZR / 重击", WidgetKind.BUTTON, Ns2Bit.ZR, 0.78f, 0.50f),
            TouchWidget("l_btn", "L / 快捷", WidgetKind.BUTTON, Ns2Bit.L, 0.10f, 0.35f),
            TouchWidget("zl_btn", "ZL / 互动", WidgetKind.BUTTON, Ns2Bit.ZL, 0.65f, 0.58f),
            TouchWidget("d_up", "↑", WidgetKind.BUTTON, Ns2Bit.UP, 0.93f, 0.28f),
            TouchWidget("d_down", "↓", WidgetKind.BUTTON, Ns2Bit.DOWN, 0.93f, 0.40f),
            TouchWidget("d_left", "←", WidgetKind.BUTTON, Ns2Bit.LEFT, 0.88f, 0.34f),
            TouchWidget("d_right", "→", WidgetKind.BUTTON, Ns2Bit.RIGHT, 0.96f, 0.34f),
        )
        return TouchProfile("action_rpg", "开放世界 / 动作手游", commonOuter, commonInner)
    }

    private fun fpsPreset(): TouchProfile {
        val widgets = listOf(
            TouchWidget("ls", "移动摇杆", WidgetKind.LEFT_STICK, 0, 0.16f, 0.72f, 0.11f),
            TouchWidget("cam", "准星视角", WidgetKind.RIGHT_CAMERA, 0, 0.66f, 0.46f, 0.15f),
            TouchWidget("fire", "ZR / 开火", WidgetKind.BUTTON, Ns2Bit.ZR, 0.84f, 0.72f),
            TouchWidget("ads", "ZL / 开镜", WidgetKind.BUTTON, Ns2Bit.ZL, 0.91f, 0.50f),
            TouchWidget("jump", "B / 跳跃", WidgetKind.BUTTON, Ns2Bit.B, 0.93f, 0.68f),
            TouchWidget("crouch", "A / 蹲伏", WidgetKind.BUTTON, Ns2Bit.A, 0.87f, 0.86f),
            TouchWidget("reload", "X / 换弹", WidgetKind.BUTTON, Ns2Bit.X, 0.76f, 0.86f),
            TouchWidget("swap", "Y / 切枪", WidgetKind.BUTTON, Ns2Bit.Y, 0.50f, 0.88f),
            TouchWidget("nade", "R / 投掷", WidgetKind.BUTTON, Ns2Bit.R, 0.73f, 0.72f),
            TouchWidget("sprint", "L / 战术", WidgetKind.BUTTON, Ns2Bit.L, 0.12f, 0.42f),
        )
        return TouchProfile("fps", "FPS 射击手游", widgets, widgets)
    }

    private fun mobaPreset(): TouchProfile {
        val widgets = listOf(
            TouchWidget("ls", "移动摇杆", WidgetKind.LEFT_STICK, 0, 0.16f, 0.75f, 0.11f),
            TouchWidget("rs", "指向技能", WidgetKind.RIGHT_STICK, 0, 0.82f, 0.70f, 0.09f),
            TouchWidget("atk", "B / 普攻", WidgetKind.BUTTON, Ns2Bit.B, 0.90f, 0.82f),
            TouchWidget("s1", "X / 一技能", WidgetKind.BUTTON, Ns2Bit.X, 0.78f, 0.78f),
            TouchWidget("s2", "Y / 二技能", WidgetKind.BUTTON, Ns2Bit.Y, 0.81f, 0.62f),
            TouchWidget("s3", "A / 大招", WidgetKind.BUTTON, Ns2Bit.A, 0.91f, 0.56f),
            TouchWidget("flash", "R / 召唤师技能", WidgetKind.BUTTON, Ns2Bit.R, 0.69f, 0.82f),
            TouchWidget("recall", "L / 回城", WidgetKind.BUTTON, Ns2Bit.L, 0.56f, 0.86f),
            TouchWidget("shop", "MINUS / 商店", WidgetKind.BUTTON, Ns2Bit.MINUS, 0.08f, 0.34f),
        )
        return TouchProfile("moba", "MOBA / 双摇杆", widgets, widgets)
    }
}

class TouchProfileStore(private val context: Context) {
    private val file = File(context.filesDir, "touch_profiles.json")

    fun loadAll(): MutableMap<String, TouchProfile> {
        val defaults = TouchProfilePresets.builtInProfiles().associateBy { it.id }.toMutableMap()
        if (!file.exists()) return defaults
        return try {
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                val p = TouchProfile.fromJson(arr.optJSONObject(i) ?: continue) ?: continue
                defaults[p.id] = p
            }
            defaults
        } catch (_: Throwable) {
            defaults
        }
    }

    fun saveAll(map: Map<String, TouchProfile>) {
        try {
            val arr = JSONArray()
            map.values.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString(2))
        } catch (_: Throwable) {
        }
    }
}
