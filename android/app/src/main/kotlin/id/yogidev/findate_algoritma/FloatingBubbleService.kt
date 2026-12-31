package id.yogidev.findate_algoritma

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

class FloatingBubbleService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: View? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private val items = listOf(
        Triple("carrot", "🥕", "Wortel"), Triple("sausage", "🌭", "Sosis"),
        Triple("burger", "🍔", "Burger"), Triple("chicken", "🍗", "Ayam"),
        Triple("steak", "🥩", "Steak"), Triple("lettuce", "🥬", "Selada"),
        Triple("tomato", "🍅", "Tomat"), Triple("cucumber", "🥒", "Timun")
    )
    private val storageKey = "findate-algoritma-v1"

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotification()
        showBubble()
    }

    private fun createNotification() {
        val channelId = "findate_floating"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Findate floating bubble", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId).setContentTitle("Findate Algoritma")
                .setContentText("Floating bubble aktif").setSmallIcon(android.R.drawable.ic_menu_info_details).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("Findate Algoritma")
                .setContentText("Floating bubble aktif").setSmallIcon(android.R.drawable.ic_menu_info_details).build()
        }
        if (Build.VERSION.SDK_INT >= 34) startForeground(4108, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(4108, notification)
    }

    private fun overlayType() = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun bg(color: Int, radius: Float): GradientDrawable = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun showBubble() {
        if (bubble != null) return
        val view = TextView(this).apply {
            text = "🔮"
            textSize = 23f
            gravity = Gravity.CENTER
            background = bg(Color.rgb(133, 76, 225), dp(32).toFloat())
            elevation = dp(8).toFloat()
        }
        bubbleParams = WindowManager.LayoutParams(dp(54), dp(54), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(8); y = dp(180)
        }
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; startX = bubbleParams.x; startY = bubbleParams.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt(); val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > dp(5)) moved = true
                    bubbleParams.x = (startX + dx).coerceAtLeast(0)
                    bubbleParams.y = (startY + dy).coerceAtLeast(dp(24))
                    wm.updateViewLayout(view, bubbleParams); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel() else {
                        val width = resources.displayMetrics.widthPixels
                        bubbleParams.x = if (bubbleParams.x < width / 2) 0 else max(0, width - dp(54))
                        wm.updateViewLayout(view, bubbleParams)
                    }
                    true
                }
                else -> true
            }
        }
        wm.addView(view, bubbleParams); bubble = view
    }

    private fun togglePanel() { if (panel == null) showPanel() else removePanel() }

    private fun showPanel() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), dp(10), dp(11), dp(9))
            background = bg(Color.rgb(34, 25, 58), dp(16).toFloat())
            elevation = dp(10).toFloat()
        }
        content.addView(TextView(this).apply {
            text = "🔮 Findate Algoritma"
            textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        })
        val candidateText = TextView(this).apply {
            textSize = 11.5f; setTextColor(Color.LTGRAY)
            setPadding(0, dp(5), 0, dp(7))
        }
        content.addView(candidateText)
        content.addView(TextView(this).apply {
            text = "Ketuk simbol hasil yang muncul"
            textSize = 11f; setTextColor(Color.WHITE); setPadding(0, dp(2), 0, dp(5))
        })
        val latest = TextView(this).apply { textSize = 10f; setTextColor(Color.rgb(190, 235, 200)) }
        content.addView(latest)
        items.chunked(4).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { item ->
                val button = TextView(this).apply {
                    text = item.second
                    textSize = 21f
                    gravity = Gravity.CENTER
                    background = bg(Color.rgb(91, 65, 151), dp(9).toFloat())
                    setTextColor(Color.WHITE)
                    setOnClickListener {
                        saveResult(item.first)
                        latest.text = "Tersimpan: ${item.second} ✓"
                        candidateText.text = candidateSummary()
                    }
                }
                row.addView(button, LinearLayout.LayoutParams(0, dp(39), 1f).apply { marginEnd = dp(4); bottomMargin = dp(4) })
            }
            content.addView(row)
        }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(TextView(this).apply {
            text = "Tutup panel"
            textSize = 11f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = bg(Color.rgb(111, 76, 180), dp(9).toFloat())
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener { removePanel() }
        }, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(5) })
        actions.addView(TextView(this).apply {
            text = "Matikan bubble"
            textSize = 11f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = bg(Color.rgb(111, 76, 180), dp(9).toFloat())
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener { stopSelf() }
        }, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(5) })
        content.addView(actions)
        candidateText.text = candidateSummary()
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        val panelWidth = minOf(dp(286), width - dp(20)).coerceAtLeast(dp(230))
        val params = WindowManager.LayoutParams(panelWidth, WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (bubbleParams.x - dp(105)).coerceIn(dp(8), max(dp(8), width - panelWidth - dp(8)))
            y = (bubbleParams.y + dp(62)).coerceAtMost(max(dp(24), height - dp(300)))
        }
        wm.addView(content, params); panel = content
    }

    private fun removePanel() { panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }; panel = null }

    private fun readHistory(): JSONArray {
        val raw = getSharedPreferences("FlutterSharedPreferences", MODE_PRIVATE).getString("flutter.$storageKey", null)
        return try { if (raw.isNullOrBlank()) JSONArray() else JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }

    private fun saveResult(id: String) {
        val history = readHistory()
        history.put(JSONObject().put("id", id).put("time", System.currentTimeMillis()))
        getSharedPreferences("FlutterSharedPreferences", MODE_PRIVATE).edit().putString("flutter.$storageKey", history.toString()).apply()
    }

    private fun candidateSummary(): String {
        val history = readHistory()
        if (history.length() == 0) return "3 kandidat: belum ada hasil yang dicatat."
        val counts = items.associate { it.first to 0 }.toMutableMap()
        val recent = items.associate { it.first to 0.0 }.toMutableMap()
        val transitions = items.associate { it.first to 0 }.toMutableMap()
        for (i in 0 until history.length()) {
            val id = history.optJSONObject(i)?.optString("id") ?: continue
            counts[id] = (counts[id] ?: 0) + 1
            recent[id] = (recent[id] ?: 0.0) + Math.pow(.965, (history.length() - 1 - i).toDouble())
        }
        val last = history.optJSONObject(history.length() - 1)?.optString("id")
        var total = 0
        for (i in 0 until history.length() - 1) {
            if (history.optJSONObject(i)?.optString("id") == last) {
                val next = history.optJSONObject(i + 1)?.optString("id") ?: continue
                transitions[next] = (transitions[next] ?: 0) + 1; total++
            }
        }
        val maxCount = max(1, counts.values.maxOrNull() ?: 1)
        val maxRecent = max(.0001, recent.values.maxOrNull() ?: 0.0)
        val maxTransition = max(1, transitions.values.maxOrNull() ?: 1)
        val ranked = items.map { item ->
            val freq = (counts[item.first] ?: 0).toDouble() / maxCount
            val trans = if (total > 0) (transitions[item.first] ?: 0).toDouble() / maxTransition else freq
            val score = .55 * (recent[item.first] ?: 0.0) / maxRecent + .30 * trans + .15 * freq
            item to score
        }.sortedByDescending { it.second }.take(3)
        return "3 kandidat berikutnya:\n" + ranked.mapIndexed { i, r -> "${i + 1}. ${r.first.second} ${r.first.third} — ${"%.1f".format(r.second * 100)}%" }.joinToString("\n")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() { removePanel(); bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }; bubble = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
