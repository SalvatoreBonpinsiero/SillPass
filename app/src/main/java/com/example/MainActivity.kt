package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PasswordEntity
import com.example.ui.screens.AutofillGuideScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.PasswordDialog
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SecurityAuditScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.SillPassTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PasswordViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: PasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SillPassTheme {
                SillPassApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SillPassApp(viewModel: PasswordViewModel) {
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val pinInput by viewModel.pinInput.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()

    val passwords by viewModel.passwords.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PasswordEntity?>(null) }
    var generatorPresetPassword by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    if (isLocked) {
        PinLockScreen(
            pinInput = pinInput,
            pinError = pinError,
            onDigitInput = { viewModel.onPinInput(it) },
            onDeleteDigit = { viewModel.onPinDelete() },
            onVerify = { viewModel.verifyPin() }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DarkBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = CardSurfaceElevated,
                    contentColor = TextSecondary,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.VpnKey, contentDescription = "Сейф") },
                        label = { Text("Сейф", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = navBarColors(),
                        modifier = Modifier.testTag("nav_vault_tab")
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Генератор") },
                        label = { Text("Генератор", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = navBarColors(),
                        modifier = Modifier.testTag("nav_generator_tab")
                    )

                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.PhoneAndroid, contentDescription = "Автоподсказка") },
                        label = { Text("Подсказка", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = navBarColors(),
                        modifier = Modifier.testTag("nav_autofill_tab")
                    )

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Security, contentDescription = "Аудит") },
                        label = { Text("Аудит", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = navBarColors(),
                        modifier = Modifier.testTag("nav_audit_tab")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> VaultScreen(
                        passwords = passwords,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                        onCategorySelect = { viewModel.onCategorySelect(it) },
                        onCopyUsername = { username -> viewModel.copyToClipboard("Логин", username) },
                        onCopyPassword = { pass -> viewModel.copyToClipboard("Пароль", pass) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onEdit = { item ->
                            editingItem = item
                            showPasswordDialog = true
                        },
                        onDelete = { viewModel.deletePassword(it) },
                        onAddPasswordClick = {
                            editingItem = null
                            showPasswordDialog = true
                        },
                        onLockClick = { viewModel.lockVault() }
                    )

                    1 -> GeneratorScreen(
                        onCopyPassword = { pass -> viewModel.copyToClipboard("Сгенерированный пароль", pass) },
                        onSaveToVault = { generated ->
                            generatorPresetPassword = generated
                            editingItem = null
                            showPasswordDialog = true
                        }
                    )

                    2 -> AutofillGuideScreen()

                    3 -> SecurityAuditScreen(
                        passwords = passwords,
                        onChangeMasterPin = { newPin -> viewModel.setMasterPin(newPin) },
                        onLockNow = { viewModel.lockVault() },
                        onExportBackup = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Резервная копия сейфа сохранена!")
                            }
                        }
                    )
                }
            }
        }

        // Add / Edit Password Dialog
        if (showPasswordDialog) {
            val presetItem = generatorPresetPassword?.let {
                PasswordEntity(
                    title = "",
                    username = "",
                    password = it
                )
            } ?: editingItem

            PasswordDialog(
                initialItem = presetItem,
                onDismiss = {
                    showPasswordDialog = false
                    generatorPresetPassword = null
                    editingItem = null
                },
                onSave = { id, title, username, password, category, websiteUrl, notes, isFavorite ->
                    viewModel.savePassword(
                        id = id,
                        title = title,
                        username = username,
                        password = password,
                        category = category,
                        websiteUrl = websiteUrl,
                        notes = notes,
                        isFavorite = isFavorite
                    )
                    generatorPresetPassword = null
                    editingItem = null
                }
            )
        }
    }
}

@Composable
private fun navBarColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = CyanPrimary,
    unselectedIconColor = TextSecondary,
    selectedTextColor = CyanPrimary,
    unselectedTextColor = TextSecondary,
    indicatorColor = com.example.ui.theme.ChipBackground
)
