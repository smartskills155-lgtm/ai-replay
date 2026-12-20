package com.example.autoreply

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class ReplyService : NotificationListenerService() {

    companion object {
        private val lastReply = ConcurrentHashMap<String, Long>()
        private val lastSeen = ConcurrentHashMap<String, String>()
        private val lastOut = ConcurrentHashMap<String, String>()
        private val histories = HashMap<String, MutableList<Pair<String, String>>>() // يُستخدم من thread واحد فقط
    }

    private val io = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val prefs = Prefs(this)
        if (!prefs.enabled) return
        if (sbn.packageName !in prefs.apps) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        // تجاهل الجروبات
        if (extras.getBoolean("android.isGroupConversation", false)) return
        if (extras.getCharSequence("android.conversationTitle") != null) return

        val contact = extras.getCharSequence("android.title")?.toString() ?: return
        if (contact == "WhatsApp") return
        val incoming = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()

        val key = sbn.packageName + "|" + contact

        // منع معالجة نفس الإشعار مرتين، ومنع الرد على ردّنا نحن
        val sig = "${n.`when`}|$incoming"
        if (lastSeen[key] == sig) return
        lastSeen[key] = sig
        if (incoming.isNotEmpty() && incoming == lastOut[key]) return

        val now = System.currentTimeMillis()
        val last = lastReply[key] ?: 0L
        val gap = maxOf(prefs.cooldownMin * 60_000L, 5_000L)
        if (now - last < gap) return

        val actions = (n.actions?.toList() ?: emptyList()) +
                Notification.WearableExtender(n).actions
        val action = actions.firstOrNull { !it.remoteInputs.isNullOrEmpty() } ?: return

        if (prefs.aiEnabled) {
            if (incoming.isBlank()) return
            lastReply[key] = now
            io.execute {
                try {
                    val h = histories.getOrPut(key) { mutableListOf() }
                    if (h.isNotEmpty() && h.last().first == "user") {
                        h[h.size - 1] = "user" to (h.last().second + "\n" + incoming)
                    } else {
                        h.add("user" to incoming)
                    }
                    while (h.size > 10) h.removeAt(0)
                    while (h.isNotEmpty() && h.first().first != "user") h.removeAt(0)

                    val reply = AiClient.reply(prefs, h.toList())
                    if (reply.isBlank()) throw RuntimeException("الرد رجع فاضي")
                    send(action, reply)
                    h.add("assistant" to reply)
                    lastOut[key] = reply
                    prefs.lastError = ""
                } catch (e: Exception) {
                    lastReply.remove(key)
                    prefs.lastError = e.message ?: e.toString()
                }
            }
        } else {
            val text = prefs.message
            if (text.isBlank()) return
            try {
                send(action, text)
                lastReply[key] = now
                lastOut[key] = text
            } catch (e: Exception) {
                prefs.lastError = e.message ?: e.toString()
            }
        }
    }

    private fun send(action: Notification.Action, text: String) {
        val inputs = action.remoteInputs
        val results = Bundle()
        for (input in inputs) results.putCharSequence(input.resultKey, text)
        val intent = Intent()
        RemoteInput.addResultsToIntent(inputs, intent, results)
        action.actionIntent.send(this, 0, intent)
    }
}
