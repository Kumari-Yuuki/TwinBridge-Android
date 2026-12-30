package com.hyperion3.android.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.hyperion3.android.i18n.AppLocaleHolder
import com.hyperion3.android.output.TouchProfile
import com.hyperion3.android.output.TouchWidget
import com.hyperion3.android.output.WidgetKind
import kotlin.math.roundToInt

class OverlayEditorController(
    private val context: Context,
    private val onSaveProfile: (TouchProfile) -> Unit,
    private val onCyclePreset: () -> TouchProfile,
    private val onEditorClosed: () -> Unit,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: FrameLayout? = null
    private var activeProfile: TouchProfile? = null
    private var workingWidgets = ArrayList<TouchWidget>()
    private var editingInner = false

    fun isShowing(): Boolean = rootView != null

    @SuppressLint("ClickableViewAccessibility")
    fun show(initialProfile: TouchProfile): Boolean {
        if (!Settings.canDrawOverlays(context)) return false
        if (rootView != null) return true

        val bounds = wm.currentWindowMetrics.bounds
        val screenW = bounds.width().coerceAtLeast(1)
        val screenH = bounds.height().coerceAtLeast(1)
        editingInner = minOf(screenW, screenH) >= 1200 || (screenW.toFloat() / screenH) in 0.72f..1.38f

        val container = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(65, 14, 20, 27))
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        val density = context.resources.displayMetrics.density
        val titleText = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding((10 * density).roundToInt(), 0, (10 * density).roundToInt(), 0)
        }

        fun rebuildNodes(profile: TouchProfile) {
            activeProfile = profile
            workingWidgets.clear()
            workingWidgets.addAll(profile.widgetsForScreen(screenW, screenH))

            // Keep only the top toolbar
            for (i in container.childCount - 1 downTo 1) {
                container.removeViewAt(i)
            }
            val s = AppLocaleHolder.currentStrings()
            val screenLabel = if (editingInner) s.overlayInnerLayout else s.overlayOuterLayout
            titleText.text = "${s.profileName(profile.id, profile.name)} ($screenLabel) · ${s.overlayDragHint}"

            workingWidgets.forEachIndexed { idx, w ->
                val isStick = w.kind != WidgetKind.BUTTON
                val diameter = ((if (isStick) 88 else 58) * density).roundToInt()
                val badge = TextView(context).apply {
                    text = s.touchWidgetLabel(profile.id, w.id, w.label)
                    gravity = Gravity.CENTER
                    textSize = if (isStick) 11f else 10.5f
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(
                            if (isStick) Color.argb(175, 26, 159, 255) else Color.argb(185, 35, 51, 70)
                        )
                        setStroke((2 * density).roundToInt(), Color.rgb(102, 192, 244))
                    }
                }
                val blp = FrameLayout.LayoutParams(diameter, diameter).apply {
                    leftMargin = (w.xNorm * screenW - diameter / 2f).roundToInt().coerceIn(0, screenW - diameter)
                    topMargin = (w.yNorm * screenH - diameter / 2f).roundToInt().coerceIn(0, screenH - diameter)
                }

                var dX = 0f
                var dY = 0f
                badge.setOnTouchListener { view, ev ->
                    val flp = view.layoutParams as FrameLayout.LayoutParams
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            dX = ev.rawX - flp.leftMargin
                            dY = ev.rawY - flp.topMargin
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val newL = (ev.rawX - dX).roundToInt().coerceIn(0, screenW - diameter)
                            val newT = (ev.rawY - dY).roundToInt().coerceIn(0, screenH - diameter)
                            flp.leftMargin = newL
                            flp.topMargin = newT
                            view.layoutParams = flp
                            val nx = ((newL + diameter / 2f) / screenW).coerceIn(0.03f, 0.97f)
                            val ny = ((newT + diameter / 2f) / screenH).coerceIn(0.05f, 0.95f)
                            workingWidgets[idx] = workingWidgets[idx].copy(xNorm = nx, yNorm = ny)
                            true
                        }
                        else -> false
                    }
                }
                container.addView(badge, blp)
            }
        }

        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * density).roundToInt(), (8 * density).roundToInt(), (12 * density).roundToInt(), (8 * density).roundToInt())
            background = GradientDrawable().apply {
                cornerRadius = 14 * density
                setColor(Color.argb(230, 27, 40, 56))
                setStroke((1 * density).roundToInt(), Color.rgb(42, 71, 94))
            }
        }

        fun makeActionBtn(label: String, bgColor: Int, onClick: () -> Unit): Button {
            return Button(context).apply {
                text = label
                textSize = 12f
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 8 * density
                    setColor(bgColor)
                }
                setPadding((12 * density).roundToInt(), (4 * density).roundToInt(), (12 * density).roundToInt(), (4 * density).roundToInt())
                setOnClickListener { onClick() }
            }
        }

        val s = AppLocaleHolder.currentStrings()
        val btnPreset = makeActionBtn(s.overlayBtnSwitchPreset, Color.rgb(42, 71, 94)) {
            val next = onCyclePreset()
            rebuildNodes(next)
        }
        val btnSave = makeActionBtn(s.overlayBtnSaveLayout, Color.rgb(89, 191, 64)) {
            val cur = activeProfile ?: return@makeActionBtn
            onSaveProfile(cur.withUpdatedWidgets(editingInner, workingWidgets.toList()))
            dismiss()
        }
        val btnClose = makeActionBtn(s.overlayBtnExit, Color.rgb(185, 65, 65)) {
            dismiss()
        }

        bar.addView(titleText)
        bar.addView(btnPreset)
        bar.addView(btnSave, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = (8 * density).roundToInt()
        })
        bar.addView(btnClose, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = (8 * density).roundToInt()
        })

        val barLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL,
        ).apply {
            topMargin = (28 * density).roundToInt()
        }
        container.addView(bar, barLp)
        rebuildNodes(initialProfile)

        wm.addView(container, lp)
        rootView = container
        return true
    }

    fun dismiss() {
        val v: View = rootView ?: return
        rootView = null
        try {
            wm.removeView(v)
        } catch (_: Throwable) {
        }
        onEditorClosed()
    }
}
