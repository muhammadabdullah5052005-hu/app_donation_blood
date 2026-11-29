package com.example.app_donation_blood.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_donation_blood.data.model.UserRole
import com.example.app_donation_blood.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val user: FirebaseUser, val role: UserRole, val hasProfile: Boolean) : AuthUiState()
    data class NeedsEmailVerification(val email: String) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
    data class PasswordResetSent(val message: String) : AuthUiState()
}

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }

    fun login(email: String, pass: String, role: UserRole) {
        val trimmedEmail = email.trim()
        val trimmedPass = pass.trim()

        if (trimmedEmail.isEmpty()) {
            _uiState.value = AuthUiState.Error("Please enter your email address")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email address")
            return
        }
        if (trimmedPass.isEmpty()) {
            _uiState.value = AuthUiState.Error("Please enter your password")
            return
        }

        _uiState.value = AuthUiState.Loading

        viewModelScope.launch {
            val result = repository.signIn(trimmedEmail, trimmedPass)
            result.fold(
                onSuccess = { user ->
                    // Check admin role restrictions
                    if (role == UserRole.ADMIN) {
                        val isAdmin = repository.checkIsAdmin(user.uid)
                        if (!isAdmin) {
                            repository.signOut()
                            _uiState.value = AuthUiState.Error("Access Denied: This account does not have administrator privileges.")
                            return@launch
                        }
                    }

                    // Check if role profile already exists
                    val hasProfile = repository.checkHasProfile(user.uid, role)
                    _uiState.value = AuthUiState.Success(user, role, hasProfile)
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(parseAuthError(error))
                }
            )
        }
    }

    fun register(email: String, pass: String, confirmPass: String, role: UserRole) {
        val trimmedEmail = email.trim()
        val trimmedPass = pass.trim()
        val trimmedConfirm = confirmPass.trim()

        if (trimmedEmail.isEmpty()) {
            _uiState.value = AuthUiState.Error("Please enter an email address")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email address")
            return
        }
        if (trimmedPass.length < 6) {
            _uiState.value = AuthUiState.Error("Password must be at least 6 characters")
            return
        }
        if (trimmedPass != trimmedConfirm) {
            _uiState.value = AuthUiState.Error("Passwords do not match")
            return
        }

        _uiState.value = AuthUiState.Loading

        viewModelScope.launch {
            val result = repository.signUp(trimmedEmail, trimmedPass)
            result.fold(
                onSuccess = { user ->
                    val hasProfile = repository.checkHasProfile(user.uid, role)
                    _uiState.value = AuthUiState.Success(user, role, hasProfile)
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(parseAuthError(error))
                }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email to receive reset instructions")
            return
        }

        _uiState.value = AuthUiState.Loading

        viewModelScope.launch {
            val result = repository.sendPasswordReset(trimmedEmail)
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState.PasswordResetSent("Password reset link sent to $trimmedEmail. Please check your inbox.")
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(parseAuthError(error))
                }
            )
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            repository.sendVerificationEmail()
        }
    }

    fun checkEmailVerification(role: UserRole) {
        viewModelScope.launch {
            val isVerified = repository.reloadUserAndCheckEmailVerified()
            val user = repository.currentUser
            if (isVerified && user != null) {
                val hasProfile = repository.checkHasProfile(user.uid, role)
                _uiState.value = AuthUiState.Success(user, role, hasProfile)
            } else {
                _uiState.value = AuthUiState.Error("Your email is not verified yet. Please check your inbox and click the verification link.")
            }
        }
    }

    private fun parseAuthError(error: Throwable): String {
        val msg = error.message.orEmpty()
        val localized = error.localizedMessage.orEmpty()

        return when {
            msg.contains("supplied auth credential", ignoreCase = true) ||
            msg.contains("invalid credential", ignoreCase = true) ||
            msg.contains("ERROR_INVALID_CREDENTIAL", ignoreCase = true) ||
            msg.contains("ERROR_WRONG_PASSWORD", ignoreCase = true) ||
            error is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException -> {
                "Incorrect email or password. If you haven't registered this account yet, please tap 'Sign Up' first."
            }
            msg.contains("user-not-found", ignoreCase = true) ||
            msg.contains("no user record", ignoreCase = true) ||
            error is com.google.firebase.auth.FirebaseAuthInvalidUserException -> {
                "No account found with this email. Please tap 'Sign Up' to create your account."
            }
            msg.contains("email-already-in-use", ignoreCase = true) ||
            error is com.google.firebase.auth.FirebaseAuthUserCollisionException -> {
                "An account already exists with this email address. Please sign in instead."
            }
            msg.contains("user-disabled", ignoreCase = true) ||
            msg.contains("suspended", ignoreCase = true) -> {
                "Your account has been suspended. Please contact administrator support."
            }
            msg.contains("too-many-requests", ignoreCase = true) ||
            msg.contains("blocked all requests", ignoreCase = true) -> {
                "Too many failed login attempts. Please wait a few moments or reset your password."
            }
            msg.contains("network", ignoreCase = true) ||
            error is com.google.firebase.FirebaseNetworkException -> {
                "Network connection error. Please check your internet connection."
            }
            msg.contains("badly formatted", ignoreCase = true) ||
            msg.contains("format is invalid", ignoreCase = true) -> {
                "Please enter a valid email address format (e.g. name@domain.com)."
            }
            else -> {
                if (localized.isNotBlank() && !localized.contains("Exception", ignoreCase = true)) {
                    localized
                } else {
                    "Authentication failed. Please verify your email and password or register a new account."
                }
            }
        }
    }
}

