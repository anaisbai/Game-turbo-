package br.com.gameturbo

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("game_turbo", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(13, 18, 32))
        }
        fun label(value: String, size: Float) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
        }

        root.addView(label("GAME TURBO", 28f))
        root.addView(label("Escolha os aplicativos que aparecerão no painel flutuante durante o jogo.", 15f))

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        val installed = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            PackageManager.MATCH_ALL
        ).filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        val saved = prefs.getStringSet("selected_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
        installed.forEach { info ->
            val packageName = info.activityInfo.packageName
            val check = CheckBox(this).apply {
                text = info.loadLabel(packageManager)
                setTextColor(Color.WHITE)
                isChecked = packageName in saved
                setOnCheckedChangeListener { _, checked ->
                    if (checked) saved.add(packageName) else saved.remove(packageName)
                    prefs.edit().putStringSet("selected_apps", saved.toSet()).apply()
                }
            }
            list.addView(check)
        }
        root.addView(label("Marque Discord e os outros apps que você quer usar.", 14f))
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(Button(this).apply {
            text = "Permitir aparecer sobre outros apps"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else startOverlay()
            }
        })
        root.addView(Button(this).apply {
            text = "Iniciar Game Turbo"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) startOverlay()
                else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        root.addView(label(
            "Ao tocar em um app no painel, o Game Turbo tentará abrir em tela dividida. O Android pode abrir em tela cheia se o aparelho ou o app não aceitar esse modo.",
            13f
        ))
        setContentView(root)
    }

    private fun startOverlay() {
        startService(Intent(this, OverlayService::class.java))
        finish()
    }
}
