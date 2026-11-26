package com.dl.lostifind.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dl.lostifind.data.SECURITY_QUESTIONS
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    vm: AppViewModel,
    onClose: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit = {},
    onAdminSuccess: () -> Unit = {}
) {
    // "login" | "register" | "forgot"
    var mode     by remember { mutableStateOf("login") }
    var name     by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var error    by remember { mutableStateOf("") }
    val focus    = LocalFocusManager.current

    // Registration-only: security question used later to recover a forgotten password
    var securityQuestion by remember { mutableStateOf(SECURITY_QUESTIONS.first()) }
    var securityAnswer   by remember { mutableStateOf("") }
    var questionMenuOpen by remember { mutableStateOf(false) }

    // Forgot-password flow state
    var forgotStep       by remember { mutableStateOf(1) }   // 1 = enter username, 2 = answer + new password
    var forgotUsername   by remember { mutableStateOf("") }
    var forgotQuestion   by remember { mutableStateOf("") }
    var forgotAnswer     by remember { mutableStateOf("") }
    var forgotNewPw      by remember { mutableStateOf("") }
    var forgotConfirmPw  by remember { mutableStateOf("") }
    var forgotError      by remember { mutableStateOf("") }
    var forgotSuccess    by remember { mutableStateOf(false) }

    fun resetForgotState() {
        forgotStep = 1; forgotUsername = ""; forgotQuestion = ""; forgotAnswer = ""
        forgotNewPw = ""; forgotConfirmPw = ""; forgotError = ""; forgotSuccess = false
    }

    val noAccountMsg     = stringResource(com.dl.lostifind.R.string.forgot_password_no_account)
    val passwordMismatch = stringResource(com.dl.lostifind.R.string.forgot_password_mismatch)

    fun attempt() {
        error = ""
        // Admin credentials, entered on the normal Sign In tab, open the admin portal
        // instead of a regular user profile — there's no separate admin login screen.
        if (mode == "login" && username.trim() == ADMIN_USER && password == ADMIN_PASS) {
            onAdminSuccess()
            return
        }
        val err = if (mode == "login")
            vm.login(username, password)
        else
            vm.register(name, username, password, securityQuestion, securityAnswer)
        if (err != null) error = err else onAuthSuccess()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                Green900, Green700, Green700.copy(alpha = 0.85f)
            )))
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // Close button (dismiss and keep browsing without logging in)
            if (onClose != null) {
                Row(Modifier.fillMaxWidth()) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = White)
                    }
                }
            }
            // App logo
            Spacer(Modifier.height(if (onClose != null) 8.dp else 40.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = White, fontWeight = FontWeight.ExtraBold)) { append("Losti") }
                    withStyle(SpanStyle(color = Amber700, fontWeight = FontWeight.ExtraBold)) { append("Find") }
                },
                fontSize = 40.sp
            )
            Text("Lost & Found · Everywhere", color = White.copy(.7f), fontSize = 13.sp)
            Spacer(Modifier.height(32.dp))

            // Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(White)
            ) {
                // Tabs (hidden during password recovery)
                if (mode != "forgot") {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("login" to "Sign In", "register" to "Create Account").forEach { (id, label) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { mode = id; error = "" }
                                    .background(if (mode == id) White else Gray50)
                                    .padding(vertical = 14.dp)
                                    .then(if (mode == id) Modifier.border(
                                        BorderStroke(0.dp, White),
                                        RoundedCornerShape(0.dp)
                                    ) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        label,
                                        fontWeight = if (mode == id) FontWeight.Bold else FontWeight.Normal,
                                        color      = if (mode == id) Green700 else Gray500,
                                        fontSize   = 13.sp
                                    )
                                    if (mode == id) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(Modifier.width(32.dp).height(2.dp).background(Green700, RoundedCornerShape(2.dp)))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { mode = "login"; resetForgotState() }) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back to Sign In", tint = Gray500)
                        }
                        Text(stringResource(com.dl.lostifind.R.string.forgot_password_title), fontWeight = FontWeight.Bold, color = Green900, fontSize = 15.sp)
                    }
                }
                HorizontalDivider(color = Gray100)

                Column(Modifier.padding(24.dp)) {
                  if (mode == "forgot") {
                    // ── Forgot password flow ─────────────────────────────────
                    AnimatedVisibility(forgotError.isNotEmpty()) {
                        Column {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Coral100)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ErrorOutline, null, tint = Coral600, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(forgotError, color = Coral600, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    if (forgotSuccess) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.CheckCircle, null, tint = Green700, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(com.dl.lostifind.R.string.forgot_password_success_title),
                                fontWeight = FontWeight.Bold, color = Green900, fontSize = 14.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(com.dl.lostifind.R.string.forgot_password_success_body),
                                color = Gray500, fontSize = 12.sp)
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    username = forgotUsername
                                    password = ""
                                    mode = "login"
                                    resetForgotState()
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape  = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Green700)
                            ) {
                                Text(stringResource(com.dl.lostifind.R.string.action_back_to_sign_in), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    } else if (forgotStep == 1) {
                        Text(
                            stringResource(com.dl.lostifind.R.string.forgot_password_intro),
                            color = Gray500, fontSize = 12.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        AuthField(
                            label = "Username",
                            value = forgotUsername,
                            onValue = { forgotUsername = it },
                            placeholder = "Enter your username",
                            imeAction = ImeAction.Done,
                            onDone = { focus.clearFocus() }
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                forgotError = ""
                                val q = vm.getSecurityQuestion(forgotUsername)
                                if (q == null) {
                                    forgotError = noAccountMsg
                                } else {
                                    forgotQuestion = q
                                    forgotStep = 2
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape  = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Green700)
                        ) {
                            Text(stringResource(com.dl.lostifind.R.string.action_continue), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    } else {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(Green50).padding(12.dp)
                        ) {
                            Text("SECURITY QUESTION", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                color = Green900, letterSpacing = 0.5.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(forgotQuestion, color = Green900, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        AuthField(
                            label = "Your Answer",
                            value = forgotAnswer,
                            onValue = { forgotAnswer = it },
                            placeholder = stringResource(com.dl.lostifind.R.string.forgot_password_answer_hint),
                            imeAction = ImeAction.Next,
                            onNext = { focus.moveFocus(FocusDirection.Down) }
                        )
                        Spacer(Modifier.height(12.dp))
                        AuthField(
                            label = "New Password",
                            value = forgotNewPw,
                            onValue = { forgotNewPw = it },
                            placeholder = "Min. 6 characters",
                            isPassword = true,
                            imeAction = ImeAction.Next,
                            onNext = { focus.moveFocus(FocusDirection.Down) }
                        )
                        Spacer(Modifier.height(12.dp))
                        AuthField(
                            label = "Confirm New Password",
                            value = forgotConfirmPw,
                            onValue = { forgotConfirmPw = it },
                            placeholder = "Re-enter new password",
                            isPassword = true,
                            imeAction = ImeAction.Done,
                            onDone = { focus.clearFocus() }
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                forgotError = ""
                                if (forgotNewPw != forgotConfirmPw) {
                                    forgotError = passwordMismatch
                                } else {
                                    val err = vm.resetPassword(forgotUsername, forgotAnswer, forgotNewPw)
                                    if (err != null) forgotError = err else forgotSuccess = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape  = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Green700)
                        ) {
                            Text("Reset Password", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    return@Column
                  }

                  // ── Normal login / register form ───────────────────────────
                  run {
                    // Error
                    AnimatedVisibility(error.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Coral100)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ErrorOutline, null, tint = Coral600, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(error, color = Coral600, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Full name (register only)
                    AnimatedVisibility(mode == "register") {
                        Column {
                            AuthField(
                                label = "Full Name",
                                value = name,
                                onValue = { name = it },
                                placeholder = "e.g. Prince Agyenim",
                                imeAction = ImeAction.Next,
                                onNext = { focus.moveFocus(FocusDirection.Down) }
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    // Username
                    AuthField(
                        label = "Username",
                        value = username,
                        onValue = { username = it },
                        placeholder = "Enter your username",
                        imeAction = ImeAction.Next,
                        onNext = { focus.moveFocus(FocusDirection.Down) }
                    )
                    Spacer(Modifier.height(12.dp))

                    // Password
                    AuthField(
                        label = "Password",
                        value = password,
                        onValue = { password = it },
                        placeholder = if (mode == "register") "Min. 6 characters" else "Enter password",
                        isPassword = true,
                        showPassword = showPass,
                        onToggleShow = { showPass = !showPass },
                        imeAction = if (mode == "register") ImeAction.Next else ImeAction.Done,
                        onNext = { focus.moveFocus(FocusDirection.Down) },
                        onDone = { focus.clearFocus(); attempt() }
                    )

                    // Security question (register only) — used later to recover a forgotten password
                    AnimatedVisibility(mode == "register") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Column {
                                Text("SECURITY QUESTION", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    color = Gray500, letterSpacing = 0.5.sp)
                                Spacer(Modifier.height(5.dp))
                                ExposedDropdownMenuBox(
                                    expanded = questionMenuOpen,
                                    onExpandedChange = { questionMenuOpen = it }
                                ) {
                                    OutlinedTextField(
                                        value = securityQuestion,
                                        onValueChange = {},
                                        readOnly = true,
                                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                                        shape = RoundedCornerShape(10.dp),
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = questionMenuOpen) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Green700, unfocusedBorderColor = Gray300
                                        )
                                    )
                                    ExposedDropdownMenu(
                                        expanded = questionMenuOpen,
                                        onDismissRequest = { questionMenuOpen = false }
                                    ) {
                                        SECURITY_QUESTIONS.forEach { q ->
                                            DropdownMenuItem(
                                                text = { Text(q, fontSize = 13.sp) },
                                                onClick = { securityQuestion = q; questionMenuOpen = false }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            AuthField(
                                label = "Your Answer",
                                value = securityAnswer,
                                onValue = { securityAnswer = it },
                                placeholder = "Used only to reset your password",
                                imeAction = ImeAction.Done,
                                onDone = { focus.clearFocus(); attempt() }
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))

                    // Submit
                    Button(
                        onClick = { focus.clearFocus(); attempt() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape  = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green700)
                    ) {
                        Icon(
                            if (mode == "login") Icons.Filled.Login else Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (mode == "login") "Sign In" else "Create Account",
                            fontSize = 15.sp, fontWeight = FontWeight.Bold
                        )
                    }

                    if (mode == "login") {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                stringResource(com.dl.lostifind.R.string.forgot_password_link),
                                color = Green700,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    resetForgotState()
                                    forgotUsername = username
                                    mode = "forgot"
                                }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Green50)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Info, null, tint = Green700, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("New here? Tap Create Account to register.", color = Green900, fontSize = 11.sp)
                        }
                    }
                  }
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("Data Link Institute of Business & Technology", color = White.copy(.45f), fontSize = 10.sp)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun AuthField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onToggleShow: (() -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Next,
    onNext: (() -> Unit)? = null,
    onDone: (() -> Unit)? = null
) {
    Column {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            color = Gray500, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            placeholder = { Text(placeholder, color = Gray300, fontSize = 13.sp) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            singleLine = true,
            visualTransformation = if (isPassword && !showPassword)
                PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onNext = { onNext?.invoke() },
                onDone = { onDone?.invoke() }
            ),
            trailingIcon = if (isPassword && onToggleShow != null) ({
                IconButton(onClick = onToggleShow) {
                    Icon(
                        if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = Gray300
                    )
                }
            }) else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = Green700,
                unfocusedBorderColor = Gray300,
                cursorColor          = Green700
            )
        )
    }
}
