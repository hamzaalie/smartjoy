package com.smartjoy.app.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        auth.currentUser?.let { firebaseUser ->
            _uiState.value = _uiState.value.copy(
                isLoggedIn = true,
                isEmailVerified = firebaseUser.isEmailVerified,
                user = UserProfile(uid = firebaseUser.uid, email = firebaseUser.email.orEmpty())
            )
            refreshEmailVerified(silent = true)
            loadUserProfile(firebaseUser.uid)
        }
    }

    fun login(email: String, password: String) {
        val emailError = validateEmail(email)
        if (emailError != null) {
            _uiState.value = _uiState.value.copy(errorMessage = emailError)
            return
        }
        if (password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Password is required")
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user
                firebaseUser?.reload()?.await()
                val verified = firebaseUser?.isEmailVerified ?: false
                loadUserProfile(firebaseUser?.uid.orEmpty())
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    isEmailVerified = verified
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = mapAuthError(e))
            }
        }
    }

    fun register(name: String, email: String, password: String, confirmPassword: String) {
        val emailError = validateEmail(email)
        val passwordError = validatePassword(password)
        val validationError = when {
            name.isBlank() -> "Full name is required"
            emailError != null -> emailError
            passwordError != null -> passwordError
            password != confirmPassword -> "Passwords do not match"
            else -> null
        }
        if (validationError != null) {
            _uiState.value = _uiState.value.copy(errorMessage = validationError)
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                // Only account creation is allowed to fail the whole flow. Once the Auth account
                // exists, the Firestore profile write and verification email are best-effort so a
                // transient failure there doesn't strand the user with an unusable account (Auth
                // user created, but re-registering the same email now fails as "already exists").
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user
                val uid = firebaseUser?.uid.orEmpty()

                val profile = UserProfile(
                    uid = uid,
                    name = name,
                    email = email,
                    createdAt = System.currentTimeMillis()
                )
                try {
                    firestore.collection("users").document(uid).set(profile).await()
                } catch (_: Exception) {
                    // Profile will be recreated lazily by loadUserProfile's fallback if this failed.
                }

                var verificationSent = true
                try {
                    firebaseUser?.sendEmailVerification()?.await()
                } catch (_: Exception) {
                    verificationSent = false
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoggedIn = true,
                    isEmailVerified = false,
                    user = profile,
                    infoMessage = if (verificationSent) {
                        "Verification email sent to $email"
                    } else {
                        "Account created, but the verification email couldn't be sent. Use \"Resend\" on the next screen."
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = mapAuthError(e))
            }
        }
    }

    fun resendVerificationEmail() {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            try {
                user.sendEmailVerification().await()
                _uiState.value = _uiState.value.copy(
                    infoMessage = "Verification email resent to ${user.email}",
                    errorMessage = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = mapAuthError(e))
            }
        }
    }

    fun refreshEmailVerified(silent: Boolean = false) {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            try {
                user.reload().await()
                _uiState.value = _uiState.value.copy(
                    isEmailVerified = user.isEmailVerified,
                    errorMessage = when {
                        user.isEmailVerified -> null
                        silent -> _uiState.value.errorMessage
                        else -> "Email not verified yet. Check your inbox."
                    }
                )
            } catch (e: Exception) {
                if (!silent) {
                    _uiState.value = _uiState.value.copy(errorMessage = mapAuthError(e))
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        val emailError = validateEmail(email)
        if (emailError != null) {
            _uiState.value = _uiState.value.copy(errorMessage = emailError)
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                auth.sendPasswordResetEmail(email).await()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isPasswordResetEmailSent = true,
                    infoMessage = "Password reset link sent to $email"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = mapAuthError(e))
            }
        }
    }

    fun updateDisplayName(newName: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return
        if (newName.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Name cannot be empty")
            return
        }
        viewModelScope.launch {
            try {
                firestore.collection("users").document(uid)
                    .set(mapOf("name" to newName), SetOptions.merge())
                    .await()
                _uiState.value = _uiState.value.copy(
                    user = _uiState.value.user?.copy(name = newName),
                    infoMessage = "Profile updated",
                    errorMessage = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = mapAuthError(e))
            }
        }
    }

    fun logout() {
        auth.signOut()
        _uiState.value = AuthUiState()
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, infoMessage = null)
    }

    fun resetPasswordResetFlag() {
        _uiState.value = _uiState.value.copy(isPasswordResetEmailSent = false)
    }

    private fun loadUserProfile(uid: String) {
        if (uid.isBlank()) return
        viewModelScope.launch {
            try {
                val snapshot = firestore.collection("users").document(uid).get().await()
                val profile = snapshot.toObject(UserProfile::class.java) ?: UserProfile(
                    uid = uid,
                    name = _uiState.value.user?.name.orEmpty(),
                    email = auth.currentUser?.email.orEmpty()
                )
                _uiState.value = _uiState.value.copy(user = profile)
            } catch (_: Exception) {
                // Profile fetch failure does not block auth state.
            }
        }
    }

    private fun validateEmail(email: String): String? {
        if (email.isBlank()) return "Email is required"
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return "Enter a valid email address"
        return null
    }

    private fun validatePassword(password: String): String? {
        if (password.length < 6) return "Password must be at least 6 characters"
        return null
    }

    private fun mapAuthError(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException ->
            "Password is too weak. Use at least 6 characters."
        is FirebaseAuthInvalidCredentialsException ->
            "Invalid email or password."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists."
        is FirebaseAuthInvalidUserException ->
            "No account found with this email, or it has been disabled."
        is FirebaseNetworkException ->
            "Network error. Check your internet connection and try again."
        is FirebaseAuthException ->
            e.message ?: "Authentication failed. Please try again."
        else -> e.message ?: "Something went wrong. Please try again."
    }
}
