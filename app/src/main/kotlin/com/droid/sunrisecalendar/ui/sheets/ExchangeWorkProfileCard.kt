package com.droid.sunrisecalendar.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droid.sunrisecalendar.data.ExchangeCorporateService
import com.droid.sunrisecalendar.model.ExchangeAccountConfig

private val CorporateBlue = Color(0xFF0078D4)

/**
 * Corporate Exchange (ActiveSync / EWS / Microsoft Graph) & Android Work Profile configuration card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExchangeWorkProfileCard(
    exchangeConfig: ExchangeAccountConfig,
    useWorkProfile: Boolean,
    onToggleWorkProfile: () -> Unit,
    onConnectExchange: (ExchangeAccountConfig) -> String?,
    onSyncExchange: () -> Unit,
    onDisconnectExchange: () -> Unit
) {
    val context = LocalContext.current
    val hasManagedProfile = remember(context) { ExchangeCorporateService.hasManagedWorkProfile(context) }

    var email by remember(exchangeConfig.email) { mutableStateOf(exchangeConfig.email) }
    var domain by remember(exchangeConfig.domain) { mutableStateOf(exchangeConfig.domain) }
    var username by remember(exchangeConfig.username) { mutableStateOf(exchangeConfig.username) }
    var serverUrl by remember(exchangeConfig.serverUrl) { mutableStateOf(exchangeConfig.serverUrl) }
    var tenantId by remember(exchangeConfig.tenantId) { mutableStateOf(exchangeConfig.tenantId) }
    var protocol by remember(exchangeConfig.protocol) { mutableStateOf(exchangeConfig.protocol.ifBlank { "ActiveSync" }) }
    var useModernAuth by remember(exchangeConfig.useModernAuth) { mutableStateOf(exchangeConfig.useModernAuth) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Surface(
        color = CorporateBlue.copy(alpha = 0.07f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CorporateBlue.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .testTag("settings_exchange_work_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = CorporateBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Corporate Exchange & Work Profile",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (exchangeConfig.isConnected) {
                            "Connected · ${exchangeConfig.protocol} · ${exchangeConfig.syncedEventsCount} corp events · ${exchangeConfig.lastSyncedTimestamp}"
                        } else {
                            "ActiveSync (EAS), EWS & Hybrid Microsoft 365 for corporate environments."
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Android Work Profile toggle
            Surface(
                color = if (useWorkProfile) CorporateBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Work,
                            contentDescription = null,
                            tint = if (useWorkProfile) CorporateBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Use Work Profile",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasManagedProfile) {
                                    "Managed Android Work Profile detected · tags meetings with WORK badge."
                                } else {
                                    "Enables corporate WORK profile badges for Exchange meetings & avatars."
                                },
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = useWorkProfile,
                        onCheckedChange = { onToggleWorkProfile() },
                        colors = SwitchDefaults.colors(checkedTrackColor = CorporateBlue),
                        modifier = Modifier.testTag("settings_work_profile_switch")
                    )
                }
            }

            // Protocol chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ActiveSync", "EWS", "Microsoft Graph").forEach { proto ->
                    FilterChip(
                        selected = protocol == proto,
                        onClick = { protocol = proto },
                        label = { Text(proto, fontSize = 11.sp) },
                        modifier = Modifier.testTag("exchange_protocol_${proto.replace(" ", "_")}")
                    )
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; validationError = null },
                label = { Text("Corporate Email (name@company.com)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exchange_email_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("Domain (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it; validationError = null },
                label = { Text("Server URL (leave blank for Office 365)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = tenantId,
                onValueChange = { tenantId = it },
                label = { Text("Entra ID Tenant ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Use Modern Auth (OAuth2 / Passkey)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Switch(
                    checked = useModernAuth,
                    onCheckedChange = { useModernAuth = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = CorporateBlue)
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val candidate = ExchangeAccountConfig(
                            email = email.trim(),
                            username = username.trim(),
                            domain = domain.trim(),
                            serverUrl = serverUrl.trim(),
                            tenantId = tenantId.trim(),
                            protocol = protocol,
                            useModernAuth = useModernAuth,
                            useWorkProfile = useWorkProfile
                        )
                        validationError = onConnectExchange(candidate)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CorporateBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exchange_connect_button")
                ) {
                    Text(
                        if (exchangeConfig.isConnected) "Update & Sync" else "Connect Exchange",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (exchangeConfig.isConnected) {
                    OutlinedButton(
                        onClick = onSyncExchange,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("exchange_resync_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = CorporateBlue)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync", fontSize = 12.sp, color = CorporateBlue)
                    }
                }
            }

            if (exchangeConfig.isConnected) {
                TextButton(
                    onClick = onDisconnectExchange,
                    modifier = Modifier.testTag("exchange_disconnect_button")
                ) {
                    Text("Disconnect Exchange account", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
