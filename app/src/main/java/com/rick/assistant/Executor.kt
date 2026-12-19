package com.rick.assistant

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Settings
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*

object Executor {
    private val h = Handler(Looper.getMainLooper())
    fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[’']"), " ").replace(Regex("\\s+"), " ").trim()

    private fun launch(ctx: Context, i: Intent) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val c: Context = RickAccess.instance ?: ctx
        c.startActivity(i)
    }

    private fun phone(ctx: Context, name: String): String? {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val c = ctx.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null) ?: return null
        c.use { val n = norm(name); while (it.moveToNext()) if (norm(it.getString(0)).contains(n))
            return it.getString(1).filter { ch -> ch.isDigit() || ch == '+' } }
        return null
    }

    private fun sendWhenReady(a: RickAccess, tries: Int) {
        h.postDelayed({ if (!a.clickText("Envoyer", "Send") && tries > 0) sendWhenReady(a, tries - 1) }, 1500)
    }

    fun run(ctx: Context, raw: String) {
        val r = raw.trim(); val t = norm(r); val a = RickAccess.instance
        fun say(s: String) = Speaker.say(ctx, s)
        fun acc(): RickAccess? { if (a == null) say("Active d’abord le contrôle de l’écran dans l’application Rick."); return a }

        when {
            t.startsWith("retour") -> { acc()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); return }
            t.startsWith("accueil") -> { acc()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); return }
            t.startsWith("recents") -> { acc()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS); return }
            t.startsWith("notification") -> { acc()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS); return }
            t.contains("lis l ecran") || t.contains("lis ecran") -> { acc()?.let { say(it.screenText()) }; return }
            t.contains("wifi") || t.contains("wi fi") -> {
                launch(ctx, Intent(Settings.ACTION_WIFI_SETTINGS))
                say("Réglages Wi-Fi ouverts. Dis : touche, suivi du nom de ton réseau, puis touche Partager, puis lis l’écran.")
                return
            }
            t.contains("quelle heure") -> { say("Il est " + SimpleDateFormat("HH 'heures' mm", Locale.FRANCE).format(Date())); return }
        }
        Regex("(?i)^(?:touche|clique|appuie)(?: sur)? (.+)").find(r)?.let {
            val x = it.groupValues[1]
            if (acc()?.clickText(x) == false) say("Je ne vois pas $x à l’écran."); return
        }
        Regex("(?i)^tape (.+)").find(r)?.let { if (acc()?.typeText(it.groupValues[1]) == false) say("Je ne trouve pas de champ de texte."); return }
        Regex("(?i)^(?:[eé]cris|envoie)(?: un message)? (?:[àa]|au) (\\S+)\\s*[:,]?\\s*(.+)").find(r)?.let {
            val (who, msg) = it.destructured
            val num = phone(ctx, who) ?: run { say("Je ne trouve pas $who dans tes contacts."); return }
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=${num.filter { c -> c.isDigit() }}&text=" + Uri.encode(msg)))
            i.setPackage("com.whatsapp")
            launch(ctx, i)
            a?.let { x -> sendWhenReady(x, 8) }
            say("Message pour $who en cours d’envoi."); return
        }
        Regex("(?i)^(?:appelle|appeler) (.+)").find(r)?.let {
            val num = phone(ctx, it.groupValues[1]) ?: run { say("Je ne trouve pas ${it.groupValues[1]}."); return }
            launch(ctx, Intent(Intent.ACTION_CALL, Uri.parse("tel:$num"))); return
        }
        Regex("(?i)^(?:ouvre|ouvrir|lance) (.+)").find(r)?.let {
            val want = norm(it.groupValues[1]).replace(" ", "")
            val pm = ctx.packageManager
            val li = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val hit = pm.queryIntentActivities(li, 0).firstOrNull { ri -> norm(ri.loadLabel(pm).toString()).replace(" ", "").contains(want) }
            val pi = hit?.activityInfo?.packageName?.let { p -> pm.getLaunchIntentForPackage(p) }
            if (pi != null) launch(ctx, pi) else say("Je ne trouve pas l’application ${it.groupValues[1]}."); return
        }
        Regex("(?i)^(?:cherche|recherche) (.+)").find(r)?.let {
            launch(ctx, Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, it.groupValues[1])); return
        }
        say("Je n’ai pas compris.")
    }
}
