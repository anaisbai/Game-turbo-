package br.com.gameturbo
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(28,36,28,24); setBackgroundColor(Color.rgb(13,18,32)) }
        fun label(s:String, size:Float) = TextView(this).apply { text=s; textSize=size; setTextColor(Color.WHITE); setPadding(0,10,0,10) }
        root.addView(label("GAME TURBO",28f))
        root.addView(label("Painel gamer para Android • versão inicial",15f))
        root.addView(label("Permita a sobreposição para usar a aba flutuante durante os jogos.",16f))
        root.addView(Button(this).apply {
            text="1 • Permitir aparecer sobre outros apps"
            setOnClickListener { if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) else startOverlay() }
        })
        root.addView(Button(this).apply {
            text="2 • Iniciar Game Turbo"
            setOnClickListener { if (Settings.canDrawOverlays(this@MainActivity)) startOverlay() else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        })
        root.addView(label("FPS real de cada jogo não é exposto de forma confiável pelo Android comum; não exibiremos números inventados.",14f))
        setContentView(root)
    }
    private fun startOverlay() { startService(Intent(this,OverlayService::class.java)); finish() }
}
