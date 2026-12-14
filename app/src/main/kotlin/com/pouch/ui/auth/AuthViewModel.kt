package com.pouch.ui.auth

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.pouch.PouchApp
import com.pouch.data.AuthRepository
import com.pouch.data.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Manages authentication and registers signed-in accounts for friend search. */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val users: UserRepository = UserRepository(),
) : ViewModel() {
    val currentUser: StateFlow<FirebaseUser?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), authRepository.user())

    /** True while a sign-in or sign-up request is running. */
    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var nameError by mutableStateOf<String?>(null)
        private set
    var emailError by mutableStateOf<String?>(null)
        private set
    var passwordError by mutableStateOf<String?>(null)
        private set

    fun onNameChanged() { nameError = null }
    fun onEmailChanged() { emailError = null }
    fun onPasswordChanged() { passwordError = null }

    fun signIn(email: String, password: String) {
        emailError = emailProblem(email)
        passwordError = if (password.isEmpty()) "Enter your password" else null
        submit(isSignUp = false) { authRepository.signIn(email, password) }
    }

    fun signUp(fullName: String, email: String, password: String) {
        nameError = when {
            fullName.isBlank() -> "Enter your name"
            fullName.trim().length > MAX_NAME -> "Keep it under $MAX_NAME characters"
            else -> null
        }
        emailError = emailProblem(email)
        passwordError = if (password.length < MIN_PASSWORD) {
            "Use at least $MIN_PASSWORD characters"
        } else null
        submit(isSignUp = true) { authRepository.signUp(fullName, email, password) }
    }

    private fun submit(isSignUp: Boolean, request: suspend () -> FirebaseUser) {
        errorMessage = null
        if (nameError != null || emailError != null || passwordError != null) return
        if (isLoading) return
        viewModelScope.launch {
            isLoading = true
            try {
                syncSearchProfile(request())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showFailure(e, isSignUp)
            } finally {
                isLoading = false
            }
        }
    }

    private fun showFailure(e: Exception, isSignUp: Boolean) {
        when (e) {
            is FirebaseAuthUserCollisionException ->
                emailError = "An account with this email already exists. Log in instead."
            is FirebaseAuthWeakPasswordException ->
                passwordError = e.reason ?: "Choose a stronger password"
            is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException ->
                if (isSignUp) emailError = "Enter a valid email address"
                else errorMessage = "Email or password is incorrect"
            is FirebaseNetworkException ->
                errorMessage = "No internet connection. Connect and try again."
            is FirebaseTooManyRequestsException ->
                errorMessage = "Too many attempts. Wait a moment and try again."
            else -> errorMessage = e.localizedMessage
                ?: if (isSignUp) "Sign-up failed" else "Sign-in failed"
        }
    }

    private fun emailProblem(email: String): String? = when {
        email.isBlank() -> "Enter your email"
        !EMAIL.matches(email.trim()) -> "Enter a valid email address, like name@example.com"
        else -> null
    }

    /** Registers the account for friend search without delaying sign-in. */
    private fun syncSearchProfile(user: FirebaseUser) {
        viewModelScope.launch {
            try {
                users.ensureProfile(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("PouchAuth", "Could not sync profile after sign-in", e)
            }
        }
    }

    fun clearErrors() {
        errorMessage = null
        nameError = null
        emailError = null
        passwordError = null
    }

    fun signOut() {
        authRepository.signOut()
    }

    companion object {
        private const val MAX_NAME = 40
        private const val MIN_PASSWORD = 6
        private val EMAIL = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PouchApp
                AuthViewModel(app.container.authRepository)
            }
        }
    }
}
