package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PasswordEntity
import com.example.data.local.PasswordRepository
import com.example.data.local.SillPassDatabase
import com.example.ui.security.SecurityManager
import com.example.ui.util.PasswordUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class UiEvent {
    data class ShowSnackbar(val message: String) : UiEvent()
}

class PasswordViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PasswordRepository
    val securityManager: SecurityManager = SecurityManager(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isLocked = MutableStateFlow(securityManager.isPinEnabled() && !securityManager.isUnlocked)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    // Passwords flow with search and filter
    val passwords: StateFlow<List<PasswordEntity>>

    init {
        val dao = SillPassDatabase.getDatabase(application).passwordDao()
        repository = PasswordRepository(dao)

        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }

        passwords = combine(
            repository.allPasswords,
            _searchQuery,
            _selectedCategory
        ) { list, query, category ->
            list.filter { item ->
                val matchesQuery = query.isEmpty() ||
                        item.title.contains(query, ignoreCase = true) ||
                        item.username.contains(query, ignoreCase = true) ||
                        item.websiteUrl.contains(query, ignoreCase = true)

                val matchesCategory = when (category) {
                    "All" -> true
                    "Favorites" -> item.isFavorite
                    else -> item.category.equals(category, ignoreCase = true)
                }

                matchesQuery && matchesCategory
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelect(category: String) {
        _selectedCategory.value = category
    }

    fun onPinInput(digit: String) {
        if (_pinInput.value.length < 6) {
            _pinInput.value += digit
            _pinError.value = null
            if (_pinInput.value.length >= 4) {
                // Check PIN auto verify on 4 digits or manual verify
            }
        }
    }

    fun onPinDelete() {
        if (_pinInput.value.isNotEmpty()) {
            _pinInput.value = _pinInput.value.dropLast(1)
            _pinError.value = null
        }
    }

    fun verifyPin() {
        if (securityManager.verifyPin(_pinInput.value)) {
            _isLocked.value = false
            _pinInput.value = ""
            _pinError.value = null
        } else {
            _pinError.value = "Неверный ПИН-код (по умолчанию 1234)"
            _pinInput.value = ""
        }
    }

    fun lockVault() {
        securityManager.isUnlocked = false
        _isLocked.value = true
        _pinInput.value = ""
    }

    fun setMasterPin(newPin: String) {
        securityManager.setPin(newPin)
        emitMessage("ПИН-код SillPass успешно обновлён!")
    }

    fun savePassword(
        id: Long = 0,
        title: String,
        username: String,
        password: String,
        category: String,
        websiteUrl: String,
        notes: String,
        isFavorite: Boolean
    ) {
        viewModelScope.launch {
            val entity = PasswordEntity(
                id = id,
                title = title.ifBlank { "Без названия" },
                username = username,
                password = password,
                category = category,
                websiteUrl = websiteUrl,
                notes = notes,
                isFavorite = isFavorite,
                updatedAt = System.currentTimeMillis()
            )
            repository.savePassword(entity)
            emitMessage(if (id == 0L) "Пароль добавлен в SillPass!" else "Пароль обновлён!")
        }
    }

    fun deletePassword(entity: PasswordEntity) {
        viewModelScope.launch {
            repository.deletePassword(entity)
            emitMessage("Запись «${entity.title}» удалена")
        }
    }

    fun toggleFavorite(entity: PasswordEntity) {
        viewModelScope.launch {
            val updated = entity.copy(isFavorite = !entity.isFavorite)
            repository.savePassword(updated)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        emitMessage("$label скопирован в буфер обмена!")
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowSnackbar(msg))
        }
    }
}
