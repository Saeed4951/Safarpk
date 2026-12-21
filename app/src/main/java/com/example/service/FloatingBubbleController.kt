package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.example.MainActivity
import com.example.R
import kotlin.math.abs

/**
 * Displays a compact draggable floating SafarPK shortcut bubble over other apps when the
 * user switches screens while Driver Online or an Active Ride is running.
 * - Requires user-approved SYSTEM_ALERT_WINDOW overlay permission.
 * - Never steals keyboard focus (FLAG_NOT_FOCUSABLE).
 * - Tapping returns immediately to SafarPK; dragging snaps cleanly to the nearest screen edge.
 */
class FloatingBubbleController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var bubbleRoot: FrameLayout? = null
    private var statusDotView: View? = null
    private var badgeTextView: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var edgeAnimator: ValueAnimator? = null

    val isShowing: Boolean
        get() = bubbleRoot != null

    @SuppressLint("ClickableViewAccessibility")
    fun show(isOnlineNetwork: Boolean = true, badgeCount: Int = 0) {
        if (!SafarBackgroundPrefs.canDrawOverlays(context)) return
        val wm = windowManager ?: return

        if (bubbleRoot != null) {
            updateStatus(isOnlineNetwork, badgeCount)
            return
        }

        val density = context.resources.displayMetrics.density
        val sizePx = (58f * density).toInt()
        val containerPx = (68f * density).toInt()
        val screenWidth = context.resources.displayMetrics.widthPixels

        val root = FrameLayout(context).apply {
            contentDescription = context.getString(R.string.cd_floating_bubble)
            clipChildren = false
            clipToPadding = false
        }

        // Main circular green SafarPK bubble button with white border
        val circleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#0B5D3B"))
            setStroke((2.5f * density).toInt(), Color.parseColor("#C1F11D"))
        }
        val circle = FrameLayout(context).apply {
            background = circleBg
            elevation = 10f * density
            layoutParams = FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER)
        }

        val logo = ImageView(context).apply {
            setImageResource(R.mipmap.ic_launcher_round)
            scaleType = ImageView.ScaleType.CENTER_CROP
            val innerPx = (44f * density).toInt()
            layoutParams = FrameLayout.LayoutParams(innerPx, innerPx, Gravity.CENTER)
        }
        circle.addView(logo)
        root.addView(circle)

        // Small live signal status dot (bottom-right: lime=connected, amber=reconnecting)
        val dotSize = (14f * density).toInt()
        val dot = View(context).apply {
            background = buildDotDrawable(isOnlineNetwork, density)
            elevation = 12f * density
            layoutParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, (4f * density).toInt(), (4f * density).toInt())
            }
        }
        root.addView(dot)
        statusDotView = dot

        // Tiny unread ride/bid badge (top-right)
        val badgeSize = (20f * density).toInt()
        val badge = TextView(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DC2626"))
                setStroke((1.5f * density).toInt(), Color.WHITE)
            }
            setTextColor(Color.WHITE)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            elevation = 13f * density
            visibility = if (badgeCount > 0) View.VISIBLE else View.GONE
            text = if (badgeCount > 9) "9+" else badgeCount.toString()
            layoutParams = FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP or Gravity.END).apply {
                setMargins(0, (2f * density).toInt(), (2f * density).toInt(), 0)
            }
        }
        root.addView(badge)
        badgeTextView = badge

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            containerPx,
            containerPx,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenWidth - containerPx - (6f * density).toInt()
            y = (context.resources.displayMetrics.heightPixels * 0.34f).toInt()
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        val dragSlop = (10f * density).toInt()

        root.setOnTouchListener { _, event ->
            val currentParams = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    edgeAnimator?.cancel()
                    initialX = currentParams.x
                    initialY = currentParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    root.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90L).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dragSlop || abs(dy) > dragSlop) {
                        moved = true
                    }
                    val maxX = context.resources.displayMetrics.widthPixels - containerPx
                    val maxY = context.resources.displayMetrics.heightPixels - containerPx - (40f * density).toInt()
                    currentParams.x = (initialX + dx).coerceIn(0, maxX.coerceAtLeast(0))
                    currentParams.y = (initialY + dy).coerceIn((28f * density).toInt(), maxY.coerceAtLeast(28))
                    runCatching { wm.updateViewLayout(root, currentParams) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    root.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                    if (!moved && event.action == MotionEvent.ACTION_UP) {
                        openMainApp()
                    } else {
                        snapToNearestEdge(wm, root, currentParams, containerPx, density)
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(root, lp)
            bubbleRoot = root
            params = lp
        }.onFailure {
            bubbleRoot = null
            params = null
            statusDotView = null
            badgeTextView = null
        }
    }

    fun updateStatus(isOnlineNetwork: Boolean, badgeCount: Int) {
        val density = context.resources.displayMetrics.density
        statusDotView?.background = buildDotDrawable(isOnlineNetwork, density)
        badgeTextView?.let { badge ->
            if (badgeCount > 0) {
                badge.visibility = View.VISIBLE
                badge.text = if (badgeCount > 9) "9+" else badgeCount.toString()
            } else {
                badge.visibility = View.GONE
            }
        }
    }

    fun hide() {
        edgeAnimator?.cancel()
        edgeAnimator = null
        val view = bubbleRoot ?: return
        runCatching { windowManager?.removeView(view) }
        bubbleRoot = null
        params = null
        statusDotView = null
        badgeTextView = null
    }

    private fun snapToNearestEdge(
        wm: WindowManager,
        view: View,
        lp: WindowManager.LayoutParams,
        containerPx: Int,
        density: Float
    ) {
        val screenWidth = context.resources.displayMetrics.widthPixels
        val margin = (4f * density).toInt()
        val targetX = if (lp.x + containerPx / 2 < screenWidth / 2) {
            margin
        } else {
            (screenWidth - containerPx - margin).coerceAtLeast(margin)
        }
        edgeAnimator?.cancel()
        edgeAnimator = ValueAnimator.ofInt(lp.x, targetX).apply {
            duration = 210L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                lp.x = anim.animatedValue as Int
                if (bubbleRoot === view) {
                    runCatching { wm.updateViewLayout(view, lp) }
                }
            }
            start()
        }
    }

    private fun openMainApp() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        runCatching { context.startActivity(intent) }
    }

    private fun buildDotDrawable(isOnlineNetwork: Boolean, density: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                if (isOnlineNetwork) Color.parseColor("#22C55E")
                else Color.parseColor("#F59E0B")
            )
            setStroke((2f * density).toInt(), Color.WHITE)
        }
}
