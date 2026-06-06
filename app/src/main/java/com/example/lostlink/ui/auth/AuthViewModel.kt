package com.example.lostlink.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostlink.data.supabase.SupabaseConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Success(val message: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow<Boolean?>(null)
    val isUserLoggedIn: StateFlow<Boolean?> = _isUserLoggedIn.asStateFlow()

    private val _currentUserEmail = MutableStateFlow<String>("")
    val currentUserEmail: StateFlow<String> = _currentUserEmail.asStateFlow()

    private val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$".toRegex()

    init {
        viewModelScope.launch {
            try {
                SupabaseConfig.client.auth.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Initializing -> {
                            _isUserLoggedIn.value = null
                        }
                        is SessionStatus.Authenticated -> {
                            _currentUserEmail.value = status.session.user?.email ?: ""
                            _isUserLoggedIn.value = true
                        }
                        is SessionStatus.NotAuthenticated -> {
                            _currentUserEmail.value = ""
                            _isUserLoggedIn.value = false
                        }
                        else -> {
                            _isUserLoggedIn.value = false
                        }
                    }
                }
            } catch (e: Exception) {
                _isUserLoggedIn.value = false
            }
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }

    fun register(nama: String, emailInput: String, sandi: String, konfirmasi: String) {
        val email = emailInput.trim()


        if (nama.isBlank()) {
            _uiState.value = AuthUiState.Error("Nama lengkap tidak boleh kosong")
            return
        }
        if (!emailRegex.matches(email)) {
            _uiState.value = AuthUiState.Error("Format email tidak valid")
            return
        }
        if (sandi.length < 8) {
            _uiState.value = AuthUiState.Error("Kata sandi harus minimal 8 karakter")
            return
        }
        if (sandi != konfirmasi) {
            _uiState.value = AuthUiState.Error("Konfirmasi kata sandi tidak cocok")
            return
        }


        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                SupabaseConfig.client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = sandi
                    data = buildJsonObject {
                        put("nama", nama)
                    }
                }

                _uiState.value = AuthUiState.Success(
                    "Pendaftaran berhasil! Silakan periksa email masuk Anda untuk memverifikasi akun Anda sebelum masuk."
                )
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Pendaftaran gagal, coba lagi nanti")
            }
        }
    }

    fun login(emailInput: String, sandi: String) {
        val email = emailInput.trim()

        if (!emailRegex.matches(email)) {
            _uiState.value = AuthUiState.Error("Format email tidak valid")
            return
        }
        if (sandi.isBlank()) {
            _uiState.value = AuthUiState.Error("Kata sandi tidak boleh kosong")
            return
        }


        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                SupabaseConfig.client.auth.signInWith(Email) {
                    this.email = email
                    this.password = sandi
                }
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(
                    if (e.message?.contains("Invalid login credentials", ignoreCase = true) == true) {
                        "Email atau kata sandi tidak valid"
                    } else {
                        e.localizedMessage ?: "Gagal masuk, coba lagi nanti"
                    }
                )
            }
        }
    }

    fun logout() {
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                SupabaseConfig.client.auth.signOut()
                _uiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Gagal keluar")
            }
        }
    }
}