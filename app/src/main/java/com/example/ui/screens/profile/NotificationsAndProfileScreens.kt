package com.example.ui.screens.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AuthSession
import com.example.data.model.NotificationItem
import com.example.data.model.ProfileDto
import com.example.data.model.UiState
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppPreferences
import com.example.data.repository.AnalyticsRevisionRepository
import com.example.data.repository.AuthRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.formatIsoDate
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.TestKoshTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    repository: AnalyticsRevisionRepository,
    language: AppLanguage,
    onBack: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<UiState<List<NotificationItem>>>(UiState.Loading) }
    var selectedItem by remember { mutableStateOf<NotificationItem?>(null) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    BackHandler(enabled = selectedItem != null) {
        selectedItem = null
    }

    LaunchedEffect(reloadKey) {
        uiState = UiState.Loading
        uiState = runCatching { repository.loadNotifications() }
            .fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to load notifications") },
            )
    }

    Scaffold(
        containerColor = tk.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { if (selectedItem != null) selectedItem = null else onBack() },
                        modifier = Modifier.testTag("notifications_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = {
                    Text(
                        if (selectedItem != null) {
                            language.text("सूचना विवरण", "Notification Detail")
                        } else {
                            language.text("सूचनाएँ", "Notifications")
                        },
                    )
                },
                actions = {
                    val items = (uiState as? UiState.Success)?.data.orEmpty()
                    if (selectedItem == null && items.any { it.isRead != true }) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    items.filter { it.isRead != true }.forEach {
                                        runCatching { repository.markNotificationRead(it.id) }
                                    }
                                    reloadKey++
                                }
                            },
                            modifier = Modifier.testTag("mark_all_read_button"),
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            val detail = selectedItem
            if (detail != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = detail.displayTitle(language.isHindi),
                        style = MaterialTheme.typography.titleLarge,
                        color = tk.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = formatIsoDate(detail.publishedAt),
                        fontSize = 12.sp,
                        color = tk.textSecondary,
                    )
                    HorizontalDivider(color = tk.border)
                    Text(
                        text = detail.displayBody(language.isHindi),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tk.textPrimary,
                    )
                }
            } else {
                when (val state = uiState) {
                    is UiState.Loading -> LoadingStateView()
                    is UiState.Error -> ErrorStateView(
                        message = language.text("सूचनाएँ लोड नहीं हो सकीं।", "Could not load notifications."),
                        onRetry = { reloadKey++ },
                    )
                    is UiState.Success -> {
                        val list = state.data
                        val qLower = search.trim().lowercase()
                        val filtered = list.filter { item ->
                            val matchStatus = when (statusFilter) {
                                "unread" -> item.isRead != true
                                "read" -> item.isRead == true
                                else -> true
                            }
                            val matchQ = qLower.isEmpty() ||
                                item.displayTitle(language.isHindi).lowercase().contains(qLower) ||
                                item.displayBody(language.isHindi).lowercase().contains(qLower)
                            matchStatus && matchQ
                        }

                        if (list.isEmpty()) {
                            EmptyStateView(
                                title = language.text("अभी कोई सूचना नहीं है", "No notifications yet"),
                                subtitle = language.text("जरूरी अपडेट और घोषणाएँ यहाँ दिखेंगी।", "Important exam updates and announcements appear here."),
                                icon = Icons.Outlined.Notifications,
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item {
                                    OutlinedTextField(
                                        value = search,
                                        onValueChange = { search = it },
                                        placeholder = { Text(language.text("सूचना खोजें...", "Search notifications...")) },
                                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("notifications_search_input"),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("all" to "All", "unread" to "Unread", "read" to "Read").forEach { (k, lbl) ->
                                            FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
                                        }
                                    }
                                }
                                items(filtered, key = { it.id }) { item ->
                                    val unread = item.isRead != true
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            selectedItem = item
                                            if (unread) {
                                                scope.launch {
                                                    runCatching { repository.markNotificationRead(item.id) }
                                                    reloadKey++
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (unread) tk.primarySoft.copy(alpha = 0.45f) else tk.surface,
                                        ),
                                        border = BorderStroke(1.dp, if (unread) tk.primary.copy(alpha = 0.35f) else tk.border),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = item.displayTitle(language.isHindi),
                                                    fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = tk.primary,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (unread) {
                                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tk.accent))
                                                }
                                            }
                                            Text(
                                                text = item.displayBody(language.isHindi),
                                                maxLines = 2,
                                                fontSize = 12.5.sp,
                                                color = tk.textSecondary,
                                            )
                                            Text(
                                                text = formatIsoDate(item.publishedAt),
                                                fontSize = 11.sp,
                                                color = tk.textMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    repository: AnalyticsRevisionRepository,
    authRepository: AuthRepository,
    prefs: AppPreferences,
    language: AppLanguage,
    themeMode: AppThemeMode,
    onBack: () -> Unit,
    onOpenSavedQuestions: () -> Unit,
    onOpenSupport: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val tk = TestKoshTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var session by remember { mutableStateOf<AuthSession?>(null) }
    var profile by remember { mutableStateOf<ProfileDto?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        session = prefs.getSession()
        runCatching { repository.loadProfile() }.onSuccess { profile = it }
    }

    val fullName = profile?.fullName?.takeIf { it.isNotBlank() }
        ?: session?.fullName?.takeIf { it.isNotBlank() }
        ?: language.text("विद्यार्थी", "Student")
    val mobile = profile?.mobileNumber?.takeIf { it.isNotBlank() }
        ?: session?.mobileNumber
        ?: ""
    val email = session?.email.orEmpty()

    fun openLegal(page: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://sukhdev95.github.io/testkosh-legal/$page"))
        runCatching { context.startActivity(intent) }
    }

    Scaffold(
        containerColor = tk.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tk.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                title = { Text(language.text("मेरी प्रोफाइल", "My Profile")) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Profile Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(tk.primary, tk.primary.copy(alpha = 0.85f))))
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = fullName.firstOrNull()?.uppercase() ?: "T",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fullName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (email.isNotBlank()) {
                            Text(email, color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp)
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile", tint = Color.White)
                    }
                }
            }

            // Personal Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = tk.surface),
                border = BorderStroke(1.dp, tk.border),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileInfoRow(Icons.Outlined.Person, language.text("पूरा नाम", "Full Name"), fullName)
                    HorizontalDivider(color = tk.border)
                    ProfileInfoRow(Icons.Outlined.PhoneAndroid, language.text("मोबाइल नंबर", "Mobile Number"), if (mobile.isNotBlank()) "+91 $mobile" else "—")
                    HorizontalDivider(color = tk.border)
                    ProfileInfoRow(Icons.Outlined.Email, language.text("ईमेल", "Email"), email.ifBlank { "—" })
                    HorizontalDivider(color = tk.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showPasswordDialog = true }
                            .padding(vertical = 6.dp)
                            .testTag("change_password_row"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.LockReset, contentDescription = null, tint = tk.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(language.text("पासवर्ड बदलें", "Change Password"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(language.text("अपने खाते का पासवर्ड अपडेट करें", "Update your account password securely"), fontSize = 11.5.sp, color = tk.textSecondary)
                        }
                    }
                }
            }

            // Saved Questions Shortcut
            Card(
                modifier = Modifier.fillMaxWidth().testTag("profile_saved_questions_card"),
                onClick = onOpenSavedQuestions,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = tk.surface),
                border = BorderStroke(1.dp, tk.border),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bookmarks, contentDescription = null, tint = tk.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(language.text("सेव किए गए प्रश्न", "Saved Questions"), fontWeight = FontWeight.SemiBold)
                        Text(language.text("बुकमार्क किए गए प्रश्नों को दोबारा देखें", "Review your bookmarked questions"), fontSize = 12.sp, color = tk.textSecondary)
                    }
                }
            }

            // App Settings: Language & Theme
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = tk.surface),
                border = BorderStroke(1.dp, tk.border),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = tk.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(language.text("ऐप की भाषा", "App Language"), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    prefs.setLanguage(if (language.isHindi) AppLanguage.ENGLISH else AppLanguage.HINDI)
                                }
                            },
                            modifier = Modifier.testTag("profile_language_button"),
                        ) {
                            Text(if (language.isHindi) "हिंदी" else "English")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                    HorizontalDivider(color = tk.border)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = tk.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(language.text("ऐप की थीम", "App Theme"), fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(AppThemeMode.LIGHT, Icons.Rounded.LightMode, language.text("लाइट", "Light")),
                            Triple(AppThemeMode.DARK, Icons.Rounded.DarkMode, language.text("डार्क", "Dark")),
                            Triple(AppThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, language.text("सिस्टम", "System")),
                        ).forEach { (mode, icon, label) ->
                            val selected = themeMode == mode
                            Surface(
                                color = if (selected) tk.primary else tk.surfaceSoft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) tk.primary else tk.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { scope.launch { prefs.setThemeMode(mode) } }
                                    .testTag("theme_option_${mode.storageKey}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(icon, contentDescription = null, tint = if (selected) tk.onPrimary else tk.textSecondary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (selected) tk.onPrimary else tk.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Legal & Support
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = tk.surface),
                border = BorderStroke(1.dp, tk.border),
            ) {
                Column {
                    LegalRow(Icons.Rounded.SupportAgent, language.text("सहायता और सुझाव", "Help & Feedback"), tk.primary) {
                        onOpenSupport()
                    }
                    HorizontalDivider(color = tk.border)
                    LegalRow(Icons.Outlined.PrivacyTip, language.text("गोपनीयता नीति", "Privacy Policy"), tk.primary) {
                        openLegal("privacy-policy.html")
                    }
                    HorizontalDivider(color = tk.border)
                    LegalRow(Icons.Outlined.Description, language.text("उपयोग की शर्तें", "Terms of Use"), tk.primary) {
                        openLegal("terms.html")
                    }
                    HorizontalDivider(color = tk.border)
                    LegalRow(Icons.Outlined.DeleteForever, language.text("खाता हटाएँ", "Delete Account"), tk.error) {
                        openLegal("delete-account.html")
                    }
                }
            }

            // Logout
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = tk.error),
                border = BorderStroke(1.dp, tk.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(language.text("लॉगआउट", "Logout"), fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(fullName) }
        var mobileInput by remember { mutableStateOf(mobile) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(language.text("प्रोफाइल संपादित करें", "Edit Profile")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(language.text("पूरा नाम", "Full Name")) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text(language.text("मोबाइल नंबर", "Mobile Number")) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        scope.launch {
                            runCatching { repository.updateProfile(nameInput, mobileInput) }
                                .onSuccess {
                                    profile = ProfileDto(id = profile?.id.orEmpty(), fullName = nameInput.trim(), mobileNumber = mobileInput.trim())
                                    snackbarHostState.showSnackbar(language.text("प्रोफाइल अपडेट हो गई", "Profile updated"))
                                }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar(err.message ?: "Update failed")
                                }
                        }
                    },
                ) {
                    Text(language.text("सेव करें", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(language.text("रद्द करें", "Cancel")) }
            },
        )
    }

    if (showPasswordDialog) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(language.text("पासवर्ड बदलें", "Change Password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(language.text("नया पासवर्ड", "New Password")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it },
                        label = { Text(language.text("पासवर्ड की पुष्टि करें", "Confirm Password")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass.length < 6 || newPass != confirmPass) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    language.text("कम से कम 6 अक्षर का मेल खाता पासवर्ड दर्ज करें।", "Enter matching passwords of at least 6 characters."),
                                )
                            }
                            return@Button
                        }
                        showPasswordDialog = false
                        scope.launch {
                            runCatching { repository.updatePassword(newPass) }
                                .onSuccess {
                                    snackbarHostState.showSnackbar(language.text("पासवर्ड सफलतापूर्वक बदल गया", "Password updated successfully"))
                                }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar(err.message ?: "Failed to update password")
                                }
                        }
                    },
                ) {
                    Text(language.text("अपडेट करें", "Update"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text(language.text("रद्द करें", "Cancel")) }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(language.text("लॉगआउट करें?", "Logout?")) },
            text = { Text(language.text("क्या आप वाकई लॉगआउट करना चाहते हैं?", "Are you sure you want to sign out?")) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        scope.launch {
                            authRepository.logout()
                            onLoggedOut()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tk.error),
                    modifier = Modifier.testTag("confirm_logout_button"),
                ) {
                    Text(language.text("लॉगआउट", "Logout"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text(language.text("नहीं", "Cancel")) }
            },
        )
    }
}

@Composable
private fun ProfileInfoRow(icon: ImageVector, label: String, value: String) {
    val tk = TestKoshTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tk.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.5.sp, color = tk.textMuted)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tk.textPrimary)
        }
    }
}

@Composable
private fun LegalRow(icon: ImageVector, title: String, tint: Color, onClick: () -> Unit) {
    val tk = TestKoshTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, color = if (tint == tk.error) tk.error else tk.textPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = tk.textMuted, modifier = Modifier.size(18.dp))
    }
}
