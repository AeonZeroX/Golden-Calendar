package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.droid.sunrisecalendar.data.SocialSsoPlumbingService
import com.droid.sunrisecalendar.model.BrowserLoginHandoff
import com.droid.sunrisecalendar.model.SocialLoginConfirmation
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.ui.theme.SunriseCoral
import com.droid.sunrisecalendar.ui.theme.SunriseDivider
import com.droid.sunrisecalendar.ui.theme.SunriseTextPrimary
import com.droid.sunrisecalendar.ui.theme.SunriseTextSecondary

/**
 * Unmistakable, friendly confirmation dialog presented whenever a social media login succeeds
 * (Facebook, Instagram, Threads, Google, or Microsoft 365) via in-app SSO, external browser, or passkey.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialLoginConfirmationDialog(
    confirmation: SocialLoginConfirmation,
    connectedProviders: Set<SsoProvider>,
    onLinkAllMetaSocials: (String, SsoProvider) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val provider = confirmation.provider
    val brandColor = Color(provider.brandColorHex)
    val instagramGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
    )
    val isMetaSocial = SocialSsoPlumbingService.isMetaSocialProvider(provider)
    val missingMetaProviders = if (isMetaSocial) {
        SocialSsoPlumbingService.META_SOCIAL_PROVIDERS.filter { it !in connectedProviders && it !in confirmation.linkedProviders }
    } else {
        emptyList()
    }

    val isDarkConfirm = com.droid.sunrisecalendar.ui.theme.LocalSunriseDarkTheme.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("social_login_confirmation_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Branded Success Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (provider == SsoProvider.INSTAGRAM) {
                                Modifier.background(instagramGradient)
                            } else {
                                Modifier.background(brandColor)
                            }
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Login Successful",
                                tint = Color(0xFF00897B),
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Text(
                            text = "LOGIN SUCCESSFUL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White.copy(alpha = 0.92f),
                            letterSpacing = 1.2.sp
                        )

                        Text(
                            text = if (confirmation.linkedProviders.size > 1) {
                                "Meta Social SSO Connected!"
                            } else {
                                "Connected to ${provider.providerName}!"
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Verified Account Details Card
                    Surface(
                        color = if (isDarkConfirm) Color(0xFF13332F) else Color(0xFFE8F8F5),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF00897B).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isDarkConfirm) Color(0xFF4DB6AC) else Color(0xFF00897B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = confirmation.accountHandle,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SunriseTextPrimary
                                    )
                                    Text(
                                        text = confirmation.authMethodLabel,
                                        fontSize = 11.sp,
                                        color = if (isDarkConfirm) Color(0xFF80CBC4) else Color(0xFF00796B),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "✓ ${confirmation.ssoTokenStatus}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkConfirm) Color(0xFF80CBC4) else Color(0xFF00897B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (confirmation.viaExternalBrowser) {
                                    Surface(
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "🌐 Browser SSO",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EventAvailable,
                                            contentDescription = null,
                                            tint = SunriseCoral,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (confirmation.syncedEventsCount > 0) {
                                                "${confirmation.syncedEventsCount} event(s) synced"
                                            } else {
                                                "Ready to sync events"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SunriseTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Linked Apps Strip
                    if (confirmation.linkedProviders.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            confirmation.linkedProviders.forEach { linked ->
                                Surface(
                                    color = Color(linked.brandColorHex).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "✓ ${linked.providerName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(linked.brandColorHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // One-Tap Cross-Link remaining Meta social apps (Facebook, Instagram, Threads)
                    if (missingMetaProviders.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onLinkAllMetaSocials(confirmation.accountHandle, provider) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirmation_link_all_meta_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = Color(0xFF7C4DFF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Also Link ${missingMetaProviders.joinToString(" & ") { it.providerName }} (1-Tap Meta SSO)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C4DFF)
                            )
                        }
                    }

                    HorizontalDivider(color = SunriseDivider)

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_login_confirmation_done_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Done · Back to Golden Calendar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shown when a user pushes social sign-in out into their external browser and returns to Sunrise.
 * If OAuth redirected automatically via deep link, this closes automatically; otherwise the user
 * can confirm their signed-in handle in 1 tap or reopen the browser.
 */
@Composable
fun BrowserHandoffReturnDialog(
    handoff: BrowserLoginHandoff,
    onConfirmBrowserLogin: (SsoProvider, String) -> Unit,
    onReopenInBrowser: (SsoProvider, String) -> Unit,
    onDismiss: () -> Unit
) {
    val provider = handoff.provider
    val brandColor = Color(provider.brandColorHex)
    var handleInput by remember(handoff) { mutableStateOf(handoff.suggestedHandle) }
    val placeholder = when (provider) {
        SsoProvider.FACEBOOK -> "your Facebook name or email"
        SsoProvider.INSTAGRAM -> "@your_instagram_handle"
        SsoProvider.THREADS -> "@your_threads_handle"
        SsoProvider.GOOGLE -> "you@gmail.com"
        SsoProvider.MICROSOFT -> "you@outlook.com"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("browser_handoff_return_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brandColor)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "BROWSER SIGN-IN IN PROGRESS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White.copy(alpha = 0.88f),
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "Confirm ${provider.providerName} Login",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (handoff.usesRealOAuth) {
                            "Complete sign-in in your browser and you'll be redirected back automatically — or tap Confirm below once signed in."
                        } else {
                            "Finished signing into ${provider.providerName} in your browser? Enter or confirm your handle below to activate your SSO session in Golden Calendar."
                        },
                        fontSize = 12.sp,
                        color = SunriseTextSecondary,
                        lineHeight = 17.sp
                    )

                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("${provider.providerName} Handle or Email") },
                        placeholder = { Text(placeholder, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = brandColor) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browser_handoff_handle_input")
                    )

                    Button(
                        onClick = { onConfirmBrowserLogin(provider, handleInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_browser_handoff_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("I Signed In · Confirm ${provider.providerName} SSO", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onReopenInBrowser(provider, handoff.launchedUrl) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reopen_browser_handoff_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = brandColor)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reopen Browser", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = brandColor)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
