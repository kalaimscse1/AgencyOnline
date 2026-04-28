package com.resb.agencyonline.ui.screens.login

import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.IconButton
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.Scaffold
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.components.MobileOptimizedButton
import com.resb.agencyonline.ui.components.MobileOptimizedCardLogin
import com.resb.agencyonline.ui.components.MobileOptimizedTextField
import com.resb.agencyonline.ui.components.MobilePasswordOptimizedTextField
import com.resb.agencyonline.ui.theme.Dimensions
import com.resb.agencyonline.ui.viewModel.login.LoginViewModel
import kotlin.let
import kotlin.text.isBlank
import kotlin.text.isNotBlank
import kotlin.text.isNullOrBlank
import com.resb.agencyonline.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
    sessionManager: SessionManager
) {
    val scaffoldState = rememberScaffoldState()
    val coroutineScope = rememberCoroutineScope()
    val uiState = viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    var passwordVisible by remember { mutableStateOf(false) }
    val code = sessionManager.getCompanyCode() ?: ""

    var showIpDialog by remember { mutableStateOf(false) }
    var showSettingsIcon by remember { mutableStateOf(false) }
    var ipInput by remember { mutableStateOf("") }

    // Detect keyboard height in dp
    val imeHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    val animatedPadding by animateDpAsState(
        targetValue = if (imeHeight > 0) imeHeight.dp else 0.dp,
        animationSpec = spring()
    )

    LaunchedEffect(uiState.value.loginSuccess) {
        if (uiState.value.loginSuccess) {
            keyboardController?.hide()
            onLoginSuccess()
            viewModel.onLoginHandled()
        }
    }

    LaunchedEffect(uiState.value.loginError) {
        uiState.value.loginError?.let { error ->
            coroutineScope.launch {
                scaffoldState.snackbarHostState.showSnackbar(error)
            }
        }
    }

    if (showIpDialog) {
        AlertDialog(
            onDismissRequest = { showIpDialog = false },
            title = { Text("Server Configuration") },
            text = {
                Column {
                    Text("Enter Server API URL:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        label = { Text("Base URL") },
                        placeholder = { Text("192.168.1.1:5050") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (ipInput.isNotBlank()) {
                        sessionManager.saveBaseUrl("http://$ipInput/api/")
                        coroutineScope.launch {
                            scaffoldState.snackbarHostState.showSnackbar("Base URL updated")
                        }
                    }
                    showIpDialog = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIpDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.value.showOtpDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOtpDialog,
            title = { Text("OTP Verification") },
            text = {
                Column {
                    Text("Enter the 4-digit OTP sent to your Admin:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.value.otpInput,
                        onValueChange = viewModel::onOtpInputChange,
                        label = { Text("OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::verifyOtpAndLogin) {
                    Text("Verify & Login")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissOtpDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                title = { },
                backgroundColor = Color.Transparent,
                elevation = 0.dp,
                actions = {
                    if (showSettingsIcon) {
                        IconButton(onClick = { showIpDialog = true }) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Server Settings",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(bottom = animatedPadding) // animate upward shift
                .padding(horizontal = Dimensions.spacingL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo
            Image(
                painter = painterResource(id = R.drawable.agencylogos),
                contentDescription = "Restaurant Logo",
                modifier = Modifier
                    .size(200.dp)
                    .padding(bottom = Dimensions.spacingL)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                showSettingsIcon = !showSettingsIcon
                            }
                        )
                    }
            )

            // Welcome text
            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Sign in to continue",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = Dimensions.spacingS)
            )

            Spacer(modifier = Modifier.height(Dimensions.spacingXL))

            /**
             * Mobile-optimized login form
             */
            MobileOptimizedCardLogin(
                modifier = Modifier.fillMaxWidth()
                    .padding(10.dp)
            ) {
                if (sessionManager.getEmail().isNullOrBlank()){
                    MobileOptimizedTextField(
                        value = uiState.value.companyCode,
                        onValueChange = viewModel::onCompanyCodeChange,
                        label = "Email Id",
                        enabled = code.isBlank(),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "CompanyCode",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(Dimensions.spacingM))
                }

                MobileOptimizedTextField(
                    value = uiState.value.username,
                    onValueChange = viewModel::onUsernameChange,
                    label = "Username",
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Username",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                Spacer(modifier = Modifier.height(Dimensions.spacingM))

                MobilePasswordOptimizedTextField(
                    value = uiState.value.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = "Password",
                    leadingIcon = {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Password",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val image =
                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                        val description =
                            if (passwordVisible) "Hide password" else "Show password"

                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = image, contentDescription = description)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(Dimensions.spacingL))

                MobileOptimizedButton(
                    onClick = {
                        keyboardController?.hide()
                        viewModel.attemptLogin()
                    },
                    enabled = !uiState.value.isLoading,
                    text = if (uiState.value.isLoading) "Logging in..." else "Login",
                    icon = if (uiState.value.isLoading) null else Icons.Default.Login
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Register button
                if (sessionManager.getCompanyCode().isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onRegisterClick,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.value.isLoading

                    ) {
                        Text(
                            text = "Register",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}
