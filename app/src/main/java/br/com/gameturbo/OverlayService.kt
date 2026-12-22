package br.com.gameturbo
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.os.Debug
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.net.InetAddress
import kotlin.concurrent.thread

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    )
    override fun onCreate() { super.onCreate(); wm=getSystemService(WINDOW_SERVICE) as WindowManager; showBubble() }
    private fun showBubble() {
        val v=TextView(this).apply { text="GT"; textSize=15f; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(25,110,230)); setPadding(18,14,18,14); gravity=Gravity.CENTER }
        val p=layoutParams(); p.gravity=Gravity.TOP or Gravity.END; p.x=8; p.y=260
        var sx=0f; var sy=0f; var ox=0; var oy=0
        v.setOnTouchListener { _,e -> when(e.action) {
            MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; true }
            MotionEvent.ACTION_MOVE -> { p.x=(ox+sx-e.rawX).toInt().coerceAtLeast(0); p.y=(oy+e.rawY-sy).toInt().coerceAtLeast(0); wm.updateViewLayout(v,p); true }
            MotionEvent.ACTION_UP -> { if(kotlin.math.abs(e.rawX-sx)<12 && kotlin.math.abs(e.rawY-sy)<12) togglePanel(); true }
            else -> true
        } }
        bubble=v; wm.addView(v,p)
    }
    private fun togglePanel() {
        panel?.let { wm.removeView(it); panel=null; return }
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,18,22,18); setBackgroundColor(Color.rgb(18,25,43)) }
        fun line(s:String,size:Float=15f)=TextView(this).apply { text=s; textSize=size; setTextColor(Color.WHITE); setPadding(4,8,4,8) }
        box.addView(line("GAME TURBO",20f))
        box.addView(line("Memória do Game Turbo: ${Debug.getPss()/1024} MB"))
        val ping=line("Latência: medindo…"); box.addView(ping)
        thread {
            val result=try { val start=System.nanoTime(); InetAddress.getByName("1.1.1.1").isReachable(1200); "${(System.nanoTime()-start)/1_000_000} ms (estimado)" } catch(_:Exception) { "indisponível" }
            ping.post { ping.text="Latência até 1.1.1.1: $result" }
        }
        box.addView(line("FPS do jogo: não disponível pela API pública"))
        box.addView(line("Atalhos de aplicativos:"))
        val apps=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).take(8)
        apps.forEach { info ->
            val item=line("Abrir ${info.loadLabel(packageManager)}")
            item.setOnClickListener {
                val launch=packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                if(launch!=null) { launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(launch) }
                else Toast.makeText(this,"Não foi possível abrir o app",Toast.LENGTH_SHORT).show()
            }
            box.addView(item)
        }
        box.addView(line("Fechar painel").apply { setOnClickListener { togglePanel() } })
        val p=layoutParams(); p.gravity=Gravity.TOP or Gravity.END; p.x=8; p.y=320
        panel=box; wm.addView(box,p)
    }
    override fun onDestroy() { bubble?.let { runCatching { wm.removeView(it) } }; panel?.let { runCatching { wm.removeView(it) } }; super.onDestroy() }
    override fun onBind(intent:Intent?):IBinder?=null
}
