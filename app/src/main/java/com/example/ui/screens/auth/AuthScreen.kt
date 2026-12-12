package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.prefs.AppLanguage
import com.example.ui.theme.TestKoshTheme

@Composable
fun SplashScreen(
    onNavigateHome: () -> Unit,
    onNavigateAuth: () -> Unit,
    checkSession: suspend () -> Boolean,
) {
    val tk = TestKoshTheme.colors
    LaunchedEffect(Unit) {
        val loggedIn = checkSession()
        if (loggedIn) onNavigateHome() else onNavigateAuth()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tk.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_testkosh_logo),
                contentDescription = stringResource(R.string.logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "TestKosh",
                style = MaterialTheme.typography.headlineMedium,
                color = tk.primary,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Prepare Smart. Achieve More.",
                style = MaterialTheme.typography.bodyMedium,
                color = tk.textSecondary,
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = tk.primary, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    language: AppLanguage,
    onAuthSuccess: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tk = TestKoshTheme.colors

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onAuthSuccess()
    }

    Scaffold(containerColor = tk.background) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = { viewModel.toggleLanguage(language) },
                        modifier = Modifier.testTag("auth_language_toggle"),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (language.isHindi) "हिंदी / English" else "English / हिंदी", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Image(
                    painter = painterResource(id = R.drawable.img_testkosh_logo),
                    contentDescription = stringResource(R.string.logo_cd),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (state.isLogin) {
                        language.text("TestKosh में वापस स्वागत है", "Welcome Back to TestKosh")
                    } else {
                        language.text("अपना TestKosh खाता बनाएँ", "Create Your TestKosh Account")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = tk.primary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.isLogin) {
                        language.text("अपनी परीक्षा की तैयारी जारी रखने के लिए लॉगिन करें।", "Sign in to continue your exam preparation.")
                    } else {
                        language.text("मॉक टेस्ट, PYQ और एनालिटिक्स शुरू करने के लिए रजिस्टर करें।", "Register to access mock tests, PYQs, and analytics.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tk.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = tk.surface),
                    border = BorderStroke(1.dp, tk.border),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!state.isLogin) {
                            OutlinedTextField(
                                value = state.fullName,
                                onValueChange = viewModel::updateFullName,
                                label = { Text(language.text("पूरा नाम", "Full Name")) },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input"),
                            )
                            OutlinedTextField(
                                value = state.mobile,
                                onValueChange = viewModel::updateMobile,
                                label = { Text(language.text("मोबाइल नंबर (+91)", "Mobile Number (+91)")) },
                                prefix = { Text("+91 ") },
                                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_mobile_input"),
                            )
                        }

                        OutlinedTextField(
                            value = state.email,
                            onValueChange = viewModel::updateEmail,
                            label = { Text(language.text("ईमेल पता", "Email Address")) },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input"),
                        )

                        OutlinedTextField(
                            value = state.password,
                            onValueChange = viewModel::updatePassword,
                            label = { Text(language.text("पासवर्ड", "Password")) },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = language.text("पासवर्ड दिखाएँ", "Toggle password visibility"),
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input"),
                        )

                        if (!state.isLogin) {
                            OutlinedTextField(
                                value = state.confirmPassword,
                                onValueChange = viewModel::updateConfirmPassword,
                                label = { Text(language.text("पासवर्ड की पुष्टि करें", "Confirm Password")) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                        Icon(
                                            imageVector = if (confirmVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = language.text("पासवर्ड दिखाएँ", "Toggle password visibility"),
                                        )
                                    }
                                },
                                visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_confirm_password_input"),
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        resetEmail = state.email
                                        showForgotDialog = true
                                    },
                                    modifier = Modifier.testTag("forgot_password_button"),
                                ) {
                                    Text(
                                        text = language.text("पासवर्ड भूल गए?", "Forgot Password?"),
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }

                        state.errorMessage?.let { err ->
                            Surface(
                                color = tk.errorSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = err,
                                    color = tk.error,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        state.infoMessage?.let { info ->
                            Surface(
                                color = tk.successSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = info,
                                    color = tk.success,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        if (!state.unverifiedEmail.isNullOrBlank()) {
                            Surface(
                                color = tk.warningSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.MarkEmailUnread,
                                            contentDescription = null,
                                            tint = tk.warning,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = language.text(
                                                "ईमेल सत्यापन लंबित (${state.unverifiedEmail})",
                                                "Email verification pending (${state.unverifiedEmail})",
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = tk.warning,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.resendVerification(language) },
                                        enabled = !state.isLoading,
                                        modifier = Modifier.testTag("resend_verification_button"),
                                    ) {
                                        Text(language.text("सत्यापन ईमेल दोबारा भेजें", "Resend Verification Email"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.submit(language) },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_button"),
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    color = tk.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = if (state.isLogin) {
                                        language.text("लॉगिन करें", "Login")
                                    } else {
                                        language.text("खाता बनाएँ", "Register")
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = viewModel::toggleMode,
                    modifier = Modifier.testTag("toggle_auth_mode_button"),
                ) {
                    Text(
                        text = if (state.isLogin) {
                            language.text("नया खाता बनाएँ? यहाँ रजिस्टर करें", "New to TestKosh? Register here")
                        } else {
                            language.text("पहले से खाता है? लॉगिन करें", "Already have an account? Login")
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(language.text("पासवर्ड रीसेट", "Reset Password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = language.text(
                            "अपना पंजीकृत ईमेल दर्ज करें; हम आपको रीसेट लिंक भेजेंगे।",
                            "Enter your registered email and we will send a password reset link.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text(language.text("ईमेल", "Email")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_email_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendPasswordReset(resetEmail, language)
                        showForgotDialog = false
                    },
                    modifier = Modifier.testTag("send_reset_button"),
                ) {
                    Text(language.text("लिंक भेजें", "Send Link"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(language.text("रद्द करें", "Cancel"))
                }
            },
        )
    }
}
