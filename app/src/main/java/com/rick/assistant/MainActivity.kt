package com.rick.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private lateinit var st: TextView
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 90, 40, 40) }
        l.addView(TextView(this).apply { text = "RICK"; textSize = 30f })
        st = TextView(this).apply { textSize = 15f; setPadding(0, 20, 0, 20) }
        l.addView(st)
        fun btn(t: String, f: () -> Unit) { l.addView(Button(this).apply { text = t; setOnClickListener { f() } }) }
        btn("1. Autoriser micro, contacts, appels") {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE, Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        btn("2. Autoriser Rick à contrôler l’écran") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btn("3. Autoriser l’affichage par-dessus les applis") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn("Option 2 grisée ? Ouvrir les infos de l’appli (⋮ puis Autoriser les paramètres restreints)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
        btn("4. DÉMARRER RICK") { startForegroundService(Intent(this, VoiceService::class.java)); refresh() }
        btn("Arrêter Rick") { stopService(Intent(this, VoiceService::class.java)); refresh() }
        setContentView(ScrollView(this).apply { addView(l) })
    }
    override fun onResume() { super.onResume(); refresh() }
    private fun refresh() {
        val acc = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains(packageName) == true
        val mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val ov = Settings.canDrawOverlays(this)
        st.text = "Micro : ${if (mic) "✅" else "❌"}\nContrôle de l’écran : ${if (acc) "✅" else "❌"}\nAffichage par-dessus : ${if (ov) "✅" else "❌"}\n\nQuand tout est ✅, appuie sur DÉMARRER puis dis : « Rick, ouvre WhatsApp »."
    }
}
