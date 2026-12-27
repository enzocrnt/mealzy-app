package com.mealzy.app.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

class NotSignedInException : IllegalStateException("Not signed in")

class WrongPasswordException(cause: Throwable) : Exception(cause)

fun FirebaseAuth.requireUid(): String = currentUser?.uid ?: throw NotSignedInException()

interface AuthRepository {
    val isSignedIn: Boolean
    val email: String?

    /** The current state first, then every change. */
    val signedIn: Flow<Boolean>

    suspend fun signIn(email: String, password: String)
    suspend fun register(email: String, password: String)

    /** Removes the account that was just registered, e.g. when its profile can't be saved. */
    suspend fun undoRegistration()

    /** Throws [WrongPasswordException] when [current] is not the account's password. */
    suspend fun changePassword(current: String, new: String)

    fun signOut()
}

class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {

    override val isSignedIn: Boolean get() = auth.currentUser != null
    override val email: String? get() = auth.currentUser?.email

    override val signedIn: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun register(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    override suspend fun undoRegistration() {
        try {
            auth.currentUser?.delete()?.await()
        } finally {
            auth.signOut()
        }
    }

    override suspend fun changePassword(current: String, new: String) {
        val user = auth.currentUser ?: throw NotSignedInException()
        val email = user.email ?: throw NotSignedInException()
        try {
            user.reauthenticate(EmailAuthProvider.getCredential(email, current)).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw WrongPasswordException(e)
        }
        user.updatePassword(new).await()
    }

    override fun signOut() = auth.signOut()
}
