package com.mohammad.businesscalculator

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class PopupService : Service() {

    private lateinit var windowManager: WindowManager
    private var root: LinearLayout? = null
    private var bubble: TextView? = null
    private var webView: WebView? = null
    private lateinit var params: WindowManager.LayoutParams
    private var expandedWidth = 0
    private var expandedHeight = 0
    private var sizeIndex = 1
    private val sizes = listOf(
        280 to 470,
        320 to 540,
        380 to 640
    )

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = resources.displayMetrics
        sizeIndex = getSharedPreferences("calculator", Context.MODE_PRIVATE)
            .getInt("popup_size", 1).coerceIn(0, sizes.lastIndex)
        val prefs = getSharedPreferences("calculator", Context.MODE_PRIVATE)
        expandedWidth = minOf(prefs.getInt("popup_w", dp(sizes[sizeIndex].first)),
            (dm.widthPixels * 0.96f).toInt()).coerceAtLeast(dp(240))
        expandedHeight = minOf(prefs.getInt("popup_h", dp(sizes[sizeIndex].second)),
            (dm.heightPixels * 0.85f).toInt()).coerceAtLeast(dp(380))

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        params = WindowManager.LayoutParams(
            expandedWidth,
            expandedHeight,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dm.widthPixels - expandedWidth - dp(8)
            y = dm.heightPixels - expandedHeight - dp(90)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = dp(18).toFloat()
            }
            elevation = dp(12).toFloat()
            clipToOutline = true
        }

        val scaleDetector = ScaleGestureDetector(this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val dm2 = resources.displayMetrics
                    val factor = detector.scaleFactor
                    expandedWidth = (expandedWidth * factor).toInt()
                        .coerceIn(dp(240), (dm2.widthPixels * 0.96f).toInt())
                    expandedHeight = (expandedHeight * factor).toInt()
                        .coerceIn(dp(380), (dm2.heightPixels * 0.85f).toInt())
                    params.width = expandedWidth
                    params.height = expandedHeight
                    params.x = params.x.coerceIn(0, maxOf(0, dm2.widthPixels - expandedWidth))
                    params.y = params.y.coerceIn(0, maxOf(0, dm2.heightPixels - expandedHeight))
                    try {
                        root?.let { windowManager.updateViewLayout(it, params) }
                    } catch (e: Exception) {
                    }
                    getSharedPreferences("calculator", Context.MODE_PRIVATE)
                        .edit()
                        .putInt("popup_w", expandedWidth)
                        .putInt("popup_h", expandedHeight)
                        .apply()
                    return true
                }
            })
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111111"))
            setPadding(dp(12), 0, dp(4), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
            )
        }
        val title = TextView(this).apply {
            text = "⠿ টেনে সরান"
            setTextColor(Color.WHITE)
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            isClickable = false
            isFocusable = false
        }
        val smallerBtn = Button(this).apply {
            text = "ছোট"
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            minWidth = dp(44)
            minHeight = dp(44)
            minimumHeight = dp(44)
            setOnClickListener { changeSize(-1) }
        }
        val biggerBtn = Button(this).apply {
            text = "বড়"
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            minWidth = dp(44)
            minHeight = dp(44)
            minimumHeight = dp(44)
            setOnClickListener { changeSize(1) }
        }
        val minimizeBtn = Button(this).apply {
            text = "—"
            textSize = 18f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            minWidth = dp(44)
            minHeight = dp(44)
            minimumHeight = dp(44)
            setOnClickListener { minimize() }
        }
        val closeBtn = Button(this).apply {
            text = "✕"
            textSize = 20f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#C62828"))
            }
            minWidth = dp(48)
            minHeight = dp(48)
            minimumHeight = dp(48)
            contentDescription = "Pop-up বন্ধ করুন"
            setOnClickListener { stopSelf() }
        }
        header.addView(title)
        header.addView(smallerBtn)
        header.addView(biggerBtn)
        header.addView(minimizeBtn)
        header.addView(closeBtn)
        makeDraggable(header, null)
        makeDraggable(title, null)
        makeDragOrClick(smallerBtn) { changeSize(-1) }
        makeDragOrClick(biggerBtn) { changeSize(1) }
        makeDragOrClick(minimizeBtn) { minimize() }
        container.setOnTouchListener { _, event ->
            if (event.pointerCount >= 2) {
                scaleDetector.onTouchEvent(event)
                true
            } else {
                false
            }
        }

        val wv = WebView(this)
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val url = request.url.toString()
                if (url.startsWith("mailto:")) {
                    return try {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(url))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
                return false
            }
        }
        val settings: WebSettings = wv.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        var wvStartX = 0
        var wvStartY = 0
        var wvTouchX = 0f
        var wvTouchY = 0f
        var wvDragging = false
        wv.setOnTouchListener { _, event ->
            if (event.pointerCount >= 2) {
                wvDragging = false
                scaleDetector.onTouchEvent(event)
                true
            } else if (event.y < dp(120)) {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        wvStartX = params.x
                        wvStartY = params.y
                        wvTouchX = event.rawX
                        wvTouchY = event.rawY
                        wvDragging = false
                        false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - wvTouchX
                        val dy = event.rawY - wvTouchY
                        if (wvDragging || abs(dx) + abs(dy) > dp(12)) {
                            wvDragging = true
                            params.x = wvStartX + dx.toInt()
                            params.y = wvStartY + dy.toInt()
                            try {
                                root?.let { windowManager.updateViewLayout(it, params) }
                            } catch (e: Exception) {
                            }
                            true
                        } else {
                            false
                        }
                    }
                    else -> wvDragging
                }
            } else {
                false
            }
        }
        wv.loadUrl("file:///android_asset/index.html?popup=1")
        webView = wv

        container.addView(header)
        container.addView(
            wv,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )
        root = container

        val bubbleView = TextView(this).apply {
            text = "🧮"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0F766E"))
            }
            visibility = View.GONE
        }
        bubble = bubbleView
        makeDraggable(bubbleView) { expand() }

        windowManager.addView(container, params)
        val bubbleParams = WindowManager.LayoutParams(
            dp(60), dp(60), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dm.widthPixels - dp(72)
            y = dp(120)
        }
        bubbleView.tag = bubbleParams
        windowManager.addView(bubbleView, bubbleParams)
    }

    private fun changeSize(delta: Int) {
        val next = (sizeIndex + delta).coerceIn(0, sizes.lastIndex)
        if (next == sizeIndex) return
        sizeIndex = next
        getSharedPreferences("calculator", Context.MODE_PRIVATE)
            .edit().putInt("popup_size", sizeIndex)
            .putInt("popup_w", minOf(dp(sizes[sizeIndex].first),
                (resources.displayMetrics.widthPixels * 0.96f).toInt()))
            .putInt("popup_h", minOf(dp(sizes[sizeIndex].second),
                (resources.displayMetrics.heightPixels * 0.85f).toInt()))
            .apply()
        val dm = resources.displayMetrics
        expandedWidth = minOf(dp(sizes[sizeIndex].first), (dm.widthPixels * 0.96f).toInt())
        expandedHeight = minOf(dp(sizes[sizeIndex].second), (dm.heightPixels * 0.85f).toInt())
        params.width = expandedWidth
        params.height = expandedHeight
        params.x = params.x.coerceIn(0, maxOf(0, dm.widthPixels - expandedWidth))
        params.y = params.y.coerceIn(0, maxOf(0, dm.heightPixels - expandedHeight))
        try {
            root?.let { windowManager.updateViewLayout(it, params) }
        } catch (e: Exception) {
        }
    }

    private fun minimize() {
        root?.visibility = View.GONE
        bubble?.visibility = View.VISIBLE
    }

    private fun expand() {
        bubble?.visibility = View.GONE
        root?.visibility = View.VISIBLE
    }

    private fun makeDragOrClick(view: View, action: () -> Unit) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (dragging || abs(dx) + abs(dy) > dp(12)) {
                        dragging = true
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        try {
                            root?.let { windowManager.updateViewLayout(it, params) }
                        } catch (e: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) action()
                    true
                }
                else -> true
            }
        }
    }

    private fun makeDraggable(view: View, onTap: (() -> Unit)?) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        view.setOnTouchListener { v, event ->
            val lp = if (v === bubble) v.tag as WindowManager.LayoutParams else params
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (event.rawX - touchX).toInt()
                    lp.y = startY + (event.rawY - touchY).toInt()
                    try {
                        windowManager.updateViewLayout(v, lp)
                    } catch (e: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.rawX - touchX) + abs(event.rawY - touchY)
                    if (moved < dp(10)) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        try { root?.let { windowManager.removeView(it) } } catch (e: Exception) {}
        try { bubble?.let { windowManager.removeView(it) } } catch (e: Exception) {}
        webView?.destroy()
        root = null
        bubble = null
        webView = null
        super.onDestroy()
    }
}
