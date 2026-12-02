package com.example.auth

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.BrightTeal
import com.example.ui.theme.DeepNavy
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var phoneInput by remember { mutableStateOf("") }
    var formattedPhone by remember { mutableStateOf<String?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(350L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1000L)
            resendCooldownSec -= 1
        }
    }

    val anyBusy = isSigningIn || isSendingOtp || isVerifyingOtp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepNavy,
                        Color(0xFF0F3154),
                        MaterialTheme.colorScheme.background,
                    ),
                    startY = 0f,
                    endY = 900f,
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrightTeal.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = "GaadiGang emblem",
                        tint = BrightTeal,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp),
                    )
                }
                Column {
                    Text(
                        text = "GaadiGang",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Pan-India Corporate & Intercity Carpooling",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_corridor_1796224840404),
                        contentDescription = "GaadiGang corporate carpool corridor illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(DeepNavy.copy(alpha = 0.25f), DeepNavy.copy(alpha = 0.86f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BrightTeal,
                        ) {
                            Text(
                                text = "FOR TEAMS, FOUNDERS & COMMUTERS",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Daily City & Pan-India Intercity Carpools",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            if (infoMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = infoMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = "Mobile OTP login",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Column {
                            Text(
                                text = "Sign In with Mobile OTP",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (verificationId == null) {
                                    "Enter 10-digit Indian mobile or E.164 (+91…)."
                                } else {
                                    "Enter 6-digit OTP sent to ${formattedPhone.orEmpty()}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (verificationId == null) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Mobile Number") },
                            placeholder = { Text("9876543210 or +91 9876543210") },
                            prefix = {
                                if (!phoneInput.trim().startsWith("+")) {
                                    Text("+91 ")
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            enabled = !anyBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_number_input"),
                        )

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                val e164 = formatIndianOrE164Phone(phoneInput)
                                if (e164 == null) {
                                    errorMessage = "Please enter a valid 10-digit mobile number or +country code number."
                                    return@OutlinedButton
                                }
                                formattedPhone = e164
                                isSendingOtp = true
                                sendPhoneOtp(
                                    context = context,
                                    phoneNumberE164 = e164,
                                    resendToken = null,
                                    onCodeSent = { verId, token ->
                                        isSendingOtp = false
                                        verificationId = verId
                                        resendToken = token
                                        resendCooldownSec = 30
                                        infoMessage = "OTP sent to $e164."
                                    },
                                    onAutoVerified = {
                                        isSendingOtp = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isSendingOtp = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                )
                            },
                            enabled = !anyBusy && phoneInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("send_otp_button"),
                        ) {
                            if (isSendingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Sending OTP…")
                            } else {
                                Text(stringResource(R.string.send_otp))
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { input ->
                                otpCode = input.filter(Char::isDigit).take(6)
                            },
                            label = { Text("6-Digit OTP") },
                            placeholder = { Text("123456") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Pin, contentDescription = "OTP code")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            enabled = !anyBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input"),
                        )

                        Button(
                            onClick = {
                                val verId = verificationId ?: return@Button
                                errorMessage = null
                                infoMessage = null
                                isVerifyingOtp = true
                                verifyPhoneOtp(
                                    verificationId = verId,
                                    otpCode = otpCode,
                                    onAuthSuccess = {
                                        isVerifyingOtp = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isVerifyingOtp = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                )
                            },
                            enabled = !anyBusy && otpCode.length == 6,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("verify_otp_button"),
                        ) {
                            if (isVerifyingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Verifying…")
                            } else {
                                Text(stringResource(R.string.verify_otp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                    infoMessage = null
                                },
                                enabled = !anyBusy,
                                modifier = Modifier.testTag("change_phone_button"),
                            ) {
                                Text("Change Number")
                            }

                            TextButton(
                                onClick = {
                                    val e164 = formattedPhone ?: return@TextButton
                                    errorMessage = null
                                    infoMessage = null
                                    isSendingOtp = true
                                    sendPhoneOtp(
                                        context = context,
                                        phoneNumberE164 = e164,
                                        resendToken = resendToken,
                                        onCodeSent = { verId, token ->
                                            isSendingOtp = false
                                            verificationId = verId
                                            resendToken = token
                                            resendCooldownSec = 30
                                            infoMessage = "New OTP sent to $e164."
                                        },
                                        onAutoVerified = {
                                            isSendingOtp = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isSendingOtp = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                    )
                                },
                                enabled = !anyBusy && resendCooldownSec == 0,
                                modifier = Modifier.testTag("resend_otp_button"),
                            ) {
                                Text(
                                    if (resendCooldownSec > 0) "Resend in ${resendCooldownSec}s"
                                    else "Resend OTP"
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "OR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                            )
                        },
                        enabled = !anyBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                text = "Signing in…",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.sign_in_with_google),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FeatureRow(
                        icon = Icons.Rounded.GpsFixed,
                        title = "Live Corridor Telemetry",
                        subtitle = "Track city hub pickups & expressway checkpoints in real time.",
                    )
                    FeatureRow(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "UPI & Corporate Wallet",
                        subtitle = "Instant INR fare settlement with GST-ready ledger receipts.",
                    )
                    FeatureRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Safety Ratings & OTP Boarding",
                        subtitle = "Verified corporate profiles, 4-digit boarding OTP & safety scores.",
                    )
                    FeatureRow(
                        icon = Icons.Rounded.CloudOff,
                        title = "Offline Queue & Auto-Sync",
                        subtitle = "Log trips in low-network corridors; auto-syncs once online.",
                    )
                    FeatureRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Instant Ride Alerts",
                        subtitle = "Push notifications for seat confirmations & driver arrivals.",
                    )
                }
            }

            Text(
                text = "Secured via Google Identity, Mobile OTP & Enterprise Firestore isolation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
