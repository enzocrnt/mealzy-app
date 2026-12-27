package com.mealzy.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealzy.app.data.AuthRepository
import com.mealzy.app.data.NotSignedInException
import com.mealzy.app.data.UserProfile
import com.mealzy.app.data.UserRepository
import com.mealzy.app.data.WrongPasswordException
import com.mealzy.app.ui.auth.PASSWORD_MIN_LENGTH
import com.mealzy.app.ui.common.attempt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PasswordState {
    data object Idle : PasswordState
    data object Saving : PasswordState
    data object Changed : PasswordState
    data class Problem(val reason: PasswordProblem, val cause: Throwable? = null) : PasswordState
}

enum class PasswordProblem { CURRENT_MISSING, TOO_SHORT, SAME_AS_CURRENT, MISMATCH, WRONG_CURRENT, FAILED }

class ProfileViewModel(
    private val auth: AuthRepository,
    users: UserRepository
) : ViewModel() {

    private val _loadErrors = Channel<Throwable>(Channel.BUFFERED)
    val loadErrors = _loadErrors.receiveAsFlow()

    val email: String get() = auth.email.orEmpty()

    /** Null until loaded. */
    val profile: StateFlow<UserProfile?> = users.observeProfile()
        .map<UserProfile, UserProfile?> { it }
        .catch { if (it !is NotSignedInException) _loadErrors.send(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _password = MutableStateFlow<PasswordState>(PasswordState.Idle)
    val password = _password.asStateFlow()

    /** Call when the change-password dialog opens. */
    fun resetPasswordState() {
        if (_password.value != PasswordState.Saving) _password.value = PasswordState.Idle
    }

    fun changePassword(current: String, new: String, confirm: String) {
        if (_password.value == PasswordState.Saving) return
        val problem = when {
            current.isEmpty() -> PasswordProblem.CURRENT_MISSING
            new.length < PASSWORD_MIN_LENGTH -> PasswordProblem.TOO_SHORT
            new == current -> PasswordProblem.SAME_AS_CURRENT
            new != confirm -> PasswordProblem.MISMATCH
            else -> null
        }
        if (problem != null) {
            _password.value = PasswordState.Problem(problem)
            return
        }
        _password.value = PasswordState.Saving
        viewModelScope.launch {
            _password.value = attempt { auth.changePassword(current, new) }.fold(
                onSuccess = { PasswordState.Changed },
                onFailure = {
                    if (it is WrongPasswordException) PasswordState.Problem(PasswordProblem.WRONG_CURRENT)
                    else PasswordState.Problem(PasswordProblem.FAILED, it)
                }
            )
        }
    }

    fun signOut() = auth.signOut()
}
