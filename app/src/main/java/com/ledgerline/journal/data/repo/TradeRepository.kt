package com.ledgerline.journal.data.repo

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.toDocument
import com.ledgerline.journal.data.model.tradeFromDocument
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore access for trades: `users/{uid}/trades/{tradeId}`.
 *
 * Reads are real-time snapshot listeners, so the whole app updates the moment another device
 * (or this one) writes. Firestore's offline cache keeps the journal readable without network.
 */
open class TradeRepository(
    private val db: FirebaseFirestore?,
    private val uidProvider: () -> String?,
) {

    private fun collection() = uidProvider()?.let { uid ->
        requireNotNull(db).collection(USERS).document(uid).collection(TRADES)
    }

    /**
     * Newest entry first. Emits `null` until the first snapshot arrives (or while signed out),
     * so the UI can tell "still loading" apart from "no trades yet".
     */
    open fun observeTrades(): Flow<List<Trade>?> = callbackFlow {
        val ref = collection()
        if (ref == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val registration = ref
            .orderBy(FIELD_ENTRY_TIME, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val trades = snapshot?.documents?.mapNotNull { doc ->
                    doc.data?.let { tradeFromDocument(doc.id, it) }
                } ?: emptyList()
                trySend(trades)
            }
        awaitClose { registration.remove() }
    }

    /** Creates or updates a trade. Timestamps and the document id are filled in here. */
    open suspend fun save(trade: Trade): Result<String> = runCatching {
        val ref = collection() ?: throw IllegalStateException("Not signed in")
        val now = System.currentTimeMillis()
        val doc = if (trade.id.isBlank()) ref.document() else ref.document(trade.id)
        val payload = trade.copy(
            id = doc.id,
            createdAt = if (trade.createdAt == 0L) now else trade.createdAt,
            updatedAt = now,
        )
        doc.set(payload.toDocument()).await()
        doc.id
    }

    open suspend fun delete(tradeId: String): Result<Unit> = runCatching {
        collection()?.document(tradeId)?.delete()?.await()
        Unit
    }

    /** Deletes every trade for the signed-in account (batched, Firestore allows 500 writes). */
    open suspend fun deleteAll(): Result<Int> = runCatching {
        val ref = collection() ?: throw IllegalStateException("Not signed in")
        var removed = 0
        while (true) {
            val snapshot = ref.limit(400).get().await()
            if (snapshot.isEmpty) break
            requireNotNull(db).runBatch { batch -> snapshot.documents.forEach { batch.delete(it.reference) } }.await()
            removed += snapshot.size()
        }
        removed
    }

    /** Bulk insert — used by "load demo trades". */
    open suspend fun insertAll(trades: List<Trade>): Result<Int> = runCatching {
        val ref = collection() ?: throw IllegalStateException("Not signed in")
        val now = System.currentTimeMillis()
        var written = 0
        trades.chunked(400).forEach { chunk ->
            requireNotNull(db).runBatch { batch ->
                chunk.forEach { trade ->
                    val doc = ref.document()
                    batch.set(
                        doc,
                        trade.copy(id = doc.id, createdAt = now, updatedAt = now).toDocument(),
                    )
                }
            }.await()
            written += chunk.size
        }
        written
    }

    private companion object {
        const val USERS = "users"
        const val TRADES = "trades"
        const val FIELD_ENTRY_TIME = "entryTime"
    }
}
