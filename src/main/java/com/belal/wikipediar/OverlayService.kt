package com.belal.wikipediar

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var rootView: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var currentUrl = ""

    private lateinit var kindTv: TextView
    private lateinit var titleTv: TextView
    private lateinit var bodyTv: TextView
    private lateinit var mascotIv: ImageView
    private var bobAnimator: ObjectAnimator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (rootView == null) createOverlay()
        loadFact()
        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val chId = "wikipediar_overlay"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(chId, "Baby Globe Overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val notif = NotificationCompat.Builder(this, chId)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Wikipediar")
            .setContentText("Baby Globe has a fact for you")
            .build()
        startForeground(101, notif)
    }

    private fun createOverlay() {
        val dp = { v: Int -> (v * resources.displayMetrics.density).toInt() }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F172A"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#334155"))
            }
        }

        // Topic pills
        val topicScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val topicRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        WikiRepository.TOPICS.keys.forEach { topic ->
            val pill = Button(this).apply {
                text = topic
                textSize = 11f
                setTextColor(Color.parseColor("#CBD5E1"))
                setBackgroundColor(Color.parseColor("#1E293B"))
                setOnClickListener {
                    WikiRepository.setTopic(this@OverlayService, topic)
                    loadFact()
                }
            }
            topicRow.addView(pill)
        }
        topicScroll.addView(topicRow)

        kindTv = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#60A5FA"))
            setPadding(0, dp(8), 0, dp(2))
        }
        titleTv = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(6))
        }
        bodyTv = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, 0, 0, dp(10))
        }

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val knowMoreBtn = Button(this).apply {
            text = "Know More"
            setBackgroundColor(Color.parseColor("#3B82F6"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                if (currentUrl.isNotBlank()) {
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(i)
                }
            }
        }
        val nextBtn = Button(this).apply {
            text = "Next"
            setOnClickListener { loadFact() }
        }
        val snoozeBtn = Button(this).apply {
            text = "Snooze 1h"
            setOnClickListener {
                WikiRepository.snoozeOneHour(this@OverlayService)
                dismissOverlay()
            }
        }
        val closeBtn = Button(this).apply {
            text = "✕"
            setOnClickListener { dismissOverlay() }
        }
        btnRow.addView(knowMoreBtn)
        btnRow.addView(nextBtn)
        btnRow.addView(snoozeBtn)
        btnRow.addView(closeBtn)

        card.addView(topicScroll)
        card.addView(kindTv)
        card.addView(titleTv)
        card.addView(bodyTv)
        card.addView(btnRow)

        // Animated Baby Globe
        mascotIv = ImageView(this).apply {
            setImageResource(R.drawable.baby_laptop)
            layoutParams = LinearLayout.LayoutParams(dp(112), dp(112)).apply {
                topMargin = dp(6)
            }
        }

        container.addView(card, LinearLayout.LayoutParams(dp(320), LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(mascotIv)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = dp(12)
            y = dp(48)
        }

        enableDragging(mascotIv)
        wm.addView(container, params)
        rootView = container

        // Slide-in bounce + continuous floating bobbing
        container.translationX = 500f
        container.animate()
            .translationX(0f)
            .setDuration(450)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()

        bobAnimator = ObjectAnimator.ofPropertyValuesHolder(
            mascotIv,
            PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, -10f, 6f),
            PropertyValuesHolder.ofFloat(View.ROTATION, -2.5f, 2.5f)
        ).apply {
            duration = 1400
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    private fun enableDragging(target: View) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        target.setOnTouchListener { _, event ->
            val p = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = p.x; initY = p.y
                    touchX = event.rawX; touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = initX - (event.rawX - touchX).toInt()
                    p.y = initY - (event.rawY - touchY).toInt()
                    wm.updateViewLayout(rootView, p)
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFact() {
        val topic = WikiRepository.getTopic(this)
        kindTv.text = "${topic.uppercase()} · FETCHING..."
        scope.launch {
            val fact = withContext(Dispatchers.IO) {
                WikiRepository.fetchFact(this@OverlayService, topic)
            }
            if (fact != null) {
                kindTv.text = fact.kind.uppercase()
                titleTv.text = fact.title
                bodyTv.text = fact.text
                currentUrl = fact.url
            } else {
                kindTv.text = "OFFLINE"
                titleTv.text = "Couldn't reach Wikipedia"
                bodyTv.text = "Check your connection and tap Next."
            }
        }
    }

    private fun dismissOverlay() {
        bobAnimator?.cancel()
        rootView?.let { wm.removeView(it) }
        rootView = null
        stopSelf()
    }

    override fun onDestroy() {
        bobAnimator?.cancel()
        rootView?.let { runCatching { wm.removeView(it) } }
        scope.cancel()
        super.onDestroy()
    }
}