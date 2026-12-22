package br.com.gameturbo

import android.app.ActivityOptions
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Debug
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.InetAddress
import kotlin.concurrent.thread

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        val view = TextView(this).apply {
            text = "GT"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 110, 230))
            setPadding(18, 14, 18, 14)
            gravity = Gravity.CENTER
        }
        val params = layoutParams().apply {
            gravity = Gravity.TOP or Gravity.END
            x = 8
            y = 260
        }
        var startX = 0f
        var startY = 0f
        var originalX = 0
        var originalY = 0
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    originalX = params.x
                    originalY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (originalX + startX - event.rawX).toInt().coerceAtLeast(0)
                    params.y = (originalY + event.rawY - startY).toInt().coerceAtLeast(0)
                    wm.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(event.rawX - startX) < 12 &&
                        kotlin.math.abs(event.rawY - startY) < 12
                    ) togglePanel()
                    true
                }
                else -> true
            }
        }
        bubble = view
        wm.addView(view, params)
    }

    private fun togglePanel() {
        panel?.let {
            wm.removeView(it)
            panel = null
            return
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.rgb(18, 25, 43))
        }
        fun line(value: String, size: Float = 15f) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.WHITE)
            setPadding(4, 8, 4, 8)
        }

        box.addView(line("GAME TURBO", 20f))
        box.addView(line("Memória do Game Turbo: ${Debug.getPss() / 1024} MB"))
        val ping = line("Latência: medindo…")
        box.addView(ping)
        thread {
            val result = try {
                val start = System.nanoTime()
                InetAddress.getByName("1.1.1.1").isReachable(1200)
                "${(System.nanoTime() - start) / 1_000_000} ms (estimado)"
            } catch (_: Exception) {
                "indisponível"
            }
            ping.post { ping.text = "Latência até 1.1.1.1: $result" }
        }
        box.addView(line("FPS do jogo: não disponível pela API pública"))
        box.addView(line("Seus aplicativos selecionados:", 16f))

        val selected = getSharedPreferences("game_turbo", MODE_PRIVATE)
            .getStringSet("selected_apps", emptySet())?.toSet().orEmpty()
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            addView(list)
            isFillViewport = true
        }

        val appInfos = selected.mapNotNull { packageName ->
            try {
                packageManager.getApplicationInfo(packageName, 0)
            } catch (_: Exception) {
                null
            }
        }.sortedBy { packageManager.getApplicationLabel(it).toString().lowercase() }

        if (appInfos.isEmpty()) {
            list.addView(line("Nenhum app selecionado. Abra o Game Turbo e marque Discord ou outros apps."))
        } else {
            appInfos.forEach { appInfo ->
                val packageName = appInfo.packageName
                val appName = packageManager.getApplicationLabel(appInfo).toString()
                val item = line("▢  $appName")
                item.setOnClickListener {
                    val launch = packageManager.getLaunchIntentForPackage(packageName)
                    if (launch == null) {
                        Toast.makeText(this, "Não foi possível abrir $appName", Toast.LENGTH_SHORT).show()
                    } else {
                        // Request Android freeform mode with explicit square launch bounds.
                        // The system honors these bounds when freeform windows are enabled.
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            val metrics = resources.displayMetrics
                            val side = (280 * metrics.density).toInt()
                            val margin = (16 * metrics.density).toInt()
                            val bounds = Rect(
                                margin,
                                margin * 3,
                                margin + side,
                                margin * 3 + side
                            )
                            val options = ActivityOptions.makeBasic().setLaunchBounds(bounds)
                            startActivity(launch, options.toBundle())
                            Toast.makeText(
                                this,
                                "Solicitei $appName em janela livre quadrada. O Android precisa estar com Forma livre ativada.",
                                Toast.LENGTH_LONG
                            ).show()
                        } catch (_: Exception) {
                            Toast.makeText(
                                this,
                                "O Android não aceitou abrir $appName em Forma livre.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                list.addView(item)
            }
        }
        box.addView(scroll, LinearLayout.LayoutParams(280, 360))
        box.addView(line("Fechar painel").apply {
            setOnClickListener { togglePanel() }
        })

        val params = layoutParams().apply {
            gravity = Gravity.TOP or Gravity.END
            x = 8
            y = 320
        }
        panel = box
        wm.addView(box, params)
    }

    override fun onDestroy() {
        bubble?.let { runCatching { wm.removeView(it) } }
        panel?.let { runCatching { wm.removeView(it) } }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
