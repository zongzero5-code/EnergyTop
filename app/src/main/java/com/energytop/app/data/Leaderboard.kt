package com.energytop.app.data

import com.energytop.app.util.Period
import com.energytop.app.util.TimeUtil
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

data class LbEntry(val uid: String, val nickname: String, val emoji: String, val count: Int)

interface LeaderboardService {
    /** true, якщо підключений Firebase (є google-services.json). */
    val available: Boolean
    fun currentUid(): String?
    suspend fun top(period: Period, limit: Int = 50): List<LbEntry>
    suspend fun recordScan(barcode: String, nickname: String, emoji: String)
}

/** Запасний варіант, поки Firebase не підключений. */
class LocalLeaderboard : LeaderboardService {
    override val available = false
    override fun currentUid(): String? = null
    override suspend fun top(period: Period, limit: Int): List<LbEntry> = emptyList()
    override suspend fun recordScan(barcode: String, nickname: String, emoji: String) = Unit
}

/**
 * Структура Firestore:
 *   users/{uid}                  { lastScanAt }          - для антиспаму (правила це перевіряють)
 *   users/{uid}/scans/{id}       { barcode, ts }         - журнал сканів
 *   boards/{day_..|month_..|all}/entries/{uid} { nickname, emoji, count }
 * Усе пишеться ОДНИМ batch, тож правила бачать усе разом (див. firebase/firestore.rules).
 */
class FirebaseLeaderboard : LeaderboardService {

    override val available = true

    private val db get() = FirebaseFirestore.getInstance()
    private val auth get() = FirebaseAuth.getInstance()

    override fun currentUid(): String? = auth.currentUser?.uid

    private suspend fun ensureUid(): String? {
        auth.currentUser?.let { return it.uid }
        return try {
            auth.signInAnonymously().await().user?.uid
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun top(period: Period, limit: Int): List<LbEntry> {
        ensureUid()
        val snap = db.collection("boards")
            .document(TimeUtil.boardId(period))
            .collection("entries")
            .orderBy("count", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()
        return snap.documents.map {
            LbEntry(
                uid = it.id,
                nickname = it.getString("nickname") ?: "?",
                emoji = it.getString("emoji") ?: "",
                count = (it.getLong("count") ?: 0L).toInt()
            )
        }
    }

    override suspend fun recordScan(barcode: String, nickname: String, emoji: String) {
        val uid = ensureUid() ?: return
        val batch = db.batch()

        val userRef = db.collection("users").document(uid)
        batch.set(userRef, mapOf("lastScanAt" to FieldValue.serverTimestamp()), SetOptions.merge())
        batch.set(
            userRef.collection("scans").document(),
            mapOf("barcode" to barcode, "ts" to FieldValue.serverTimestamp())
        )
        for (period in Period.entries) {
            val ref = db.collection("boards")
                .document(TimeUtil.boardId(period))
                .collection("entries")
                .document(uid)
            batch.set(
                ref,
                mapOf(
                    "nickname" to nickname,
                    "emoji" to emoji,
                    "count" to FieldValue.increment(1)
                ),
                SetOptions.merge()
            )
        }
        // Без await: офлайн Firestore сам тримає чергу і відправить пізніше
        batch.commit()
    }
}
