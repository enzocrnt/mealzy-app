package com.mealzy.app.data

import android.util.Log
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Waits for a Firestore write, without getting stuck offline.
 *
 * Firestore stores a write on the device straight away but only completes its [Task] when the
 * server confirms it, which never happens while offline. So the write counts as saved once it is
 * queued: immediately when offline, or after [SERVER_WAIT_MS] on a connection that is not answering.
 * Firestore syncs it later. A rejection that arrives in time is thrown.
 */
class WriteAwaiter(private val isOnline: () -> Boolean) {

    suspend fun await(write: Task<Void>) {
        write.addOnFailureListener { Log.w("Mealzy", "Firestore rejected a write", it) }
        withTimeoutOrNull(if (isOnline()) SERVER_WAIT_MS else 0L) { write.await() }
    }

    private companion object {
        const val SERVER_WAIT_MS = 4_000L
    }
}
