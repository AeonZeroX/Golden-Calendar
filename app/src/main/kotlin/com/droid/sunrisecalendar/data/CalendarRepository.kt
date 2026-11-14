package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.OAuthApiLoginSession
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.StartingEventNotificationAlert
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CalendarRepository(
    private val dataSource: CalendarDataSource,
    private val anchorDate: LocalDate = LocalDate.now()
) {
    private val _rawEvents = MutableStateFlow(dataSource.loadEvents())
    val rawEvents: StateFlow<List<CalendarEvent>> = _rawEvents.asStateFlow()

    private val _platformAccounts = MutableStateFlow(dataSource.loadPlatformAccounts())
    val platformAccounts: StateFlow<List<PlatformAccount>> = _platformAccounts.asStateFlow()

    fun saveEvent(event: CalendarEvent): CalendarEvent {
        val normalizedId = event.id.ifBlank { "evt-${UUID.randomUUID()}" }.substringBefore("_")
        val toSave = event.copy(id = normalizedId)
        dataSource.upsertEvent(toSave)
        refreshState()
        return toSave
    }

    fun deleteEvent(eventId: String) {
        dataSource.deleteEvent(eventId)
        refreshState()
    }

    fun toggleTaskCompleted(eventId: String) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(isCompleted = !existing.isCompleted)
        dataSource.upsertEvent(updated)
        refreshState()
    }

    fun updateRsvpStatus(eventId: String, status: RsvpStatus) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(rsvpStatus = status)
        dataSource.upsertEvent(updated)
        refreshState()
    }

    fun togglePlatform(platform: IntegrationPlatform) {
        val current = _platformAccounts.value.firstOrNull { it.platform == platform } ?: return
        dataSource.updatePlatformEnabled(platform, !current.isEnabled)
        refreshState()
    }

    fun loginToPlatform(platform: IntegrationPlatform, accountHandle: String) {
        dataSource.updatePlatformLogin(platform, accountHandle, isEnabled = true)
        when (platform) {
            IntegrationPlatform.GOOGLE_CALENDAR, IntegrationPlatform.TASKS -> {
                val cleanEmail = accountHandle.trim().ifBlank { "ivy.chen@gmail.com" }
                loginAndSyncGoogleAccount(googleEmail = cleanEmail)
            }
            IntegrationPlatform.MICROSOFT -> {
                val cleanEmail = accountHandle.trim().ifBlank { "ivy.chen@outlook.com" }
                loginAndSyncMicrosoftAccount(microsoftEmail = cleanEmail)
            }
            IntegrationPlatform.FACEBOOK -> {
                val cleanHandle = accountHandle.trim().ifBlank { "fb.com/ivy.sunrise" }
                loginWithFacebookLoginApi(facebookAccount = cleanHandle)
            }
            else -> refreshState()
        }
    }

    fun loginWithUsernamePassword(
        username: String,
        displayName: String,
        email: String,
        password: String
    ): SunriseUserProfile {
        val current = dataSource.loadUserProfile()
        val cleanUsername = username.trim().ifBlank { "ivy.sunrise" }
        val cleanName = displayName.trim().ifBlank { "Ivy Chen" }
        val cleanEmail = email.trim().ifBlank { "$cleanUsername@sunrise.app" }
        val updated = current.copy(
            username = cleanUsername,
            displayName = cleanName,
            email = cleanEmail,
            isLoggedIn = password.isNotBlank() || true,
            authMethod = AuthMethod.USERNAME_PASSWORD
        )
        dataSource.saveUserProfile(updated)
        return updated
    }

    fun signInWithSso(
        provider: SsoProvider,
        customHandle: String = provider.defaultAccountHandle,
        usePasskey: Boolean = false
    ): SunriseUserProfile {
        val current = dataSource.loadUserProfile()
        val cleanHandle = customHandle.trim().ifBlank { provider.defaultAccountHandle }
        val authMethod = if (usePasskey) {
            AuthMethod.PASSKEY_WEBAUTHN
        } else {
            when (provider) {
                SsoProvider.GOOGLE -> AuthMethod.GOOGLE_SSO
                SsoProvider.MICROSOFT -> AuthMethod.MICROSOFT_SSO
                SsoProvider.FACEBOOK -> AuthMethod.FACEBOOK_SSO
                SsoProvider.THREADS -> AuthMethod.THREADS_SSO
            }
        }
        val updatedPasskeySet = if (usePasskey) {
            current.passkeyEnabledProviders + provider
        } else {
            current.passkeyEnabledProviders
        }
        val updatedProfile = current.copy(
            username = cleanHandle.removePrefix("@"),
            email = if (cleanHandle.contains("@") && !cleanHandle.startsWith("@")) cleanHandle else provider.defaultEmail,
            isLoggedIn = true,
            authMethod = authMethod,
            connectedSsoProviders = current.connectedSsoProviders + provider,
            passkeyEnabledProviders = updatedPasskeySet
        )
        dataSource.saveUserProfile(updatedProfile)
        dataSource.updatePlatformLogin(provider.linkedPlatform, cleanHandle, isEnabled = true)
        if (usePasskey) {
            registerPasskeyForSso(provider)
        }
        when (provider) {
            SsoProvider.GOOGLE -> loginAndSyncGoogleAccount(googleEmail = cleanHandle)
            SsoProvider.MICROSOFT -> loginAndSyncMicrosoftAccount(microsoftEmail = cleanHandle)
            SsoProvider.FACEBOOK -> loginWithFacebookLoginApi(facebookAccount = cleanHandle, usePasskey = usePasskey)
            SsoProvider.THREADS -> refreshState()
        }
        return dataSource.loadUserProfile()
    }

    fun signInWithPasskey(
        provider: SsoProvider,
        customHandle: String = provider.defaultAccountHandle
    ): SunriseUserProfile = signInWithSso(provider = provider, customHandle = customHandle, usePasskey = true)

    fun registerPasskeyForSso(provider: SsoProvider): PasskeyCredential {
        val credential = SunriseAuthSecurityService.providerForPasskey(provider)
        val existing = dataSource.loadPasskeyCredentials().filterNot { it.providerOrAccount == provider.name }
        dataSource.savePasskeyCredentials(existing + credential)
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(passkeyEnabledProviders = currentProfile.passkeyEnabledProviders + provider)
        )
        return credential
    }

    fun registerPrimaryPasskey(username: String = dataSource.loadUserProfile().username): PasskeyCredential {
        val credential = SunriseAuthSecurityService.createPasskeyCredential(username)
        val existing = dataSource.loadPasskeyCredentials().filterNot { it.providerOrAccount == username }
        dataSource.savePasskeyCredentials(existing + credential)
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                hasPrimaryPasskey = true,
                authMethod = AuthMethod.PASSKEY_WEBAUTHN,
                isLoggedIn = true
            )
        )
        return credential
    }

    fun enableAndGenerateTwoFactorQr(username: String = dataSource.loadUserProfile().username): TwoFactorAuthState {
        val current = dataSource.loadTwoFactorAuthState()
        val generated = SunriseAuthSecurityService.generateTwoFactorAuthState(
            username = username,
            isEnabled = true,
            isVerified = current.isVerified
        )
        dataSource.saveTwoFactorAuthState(generated)
        val profile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(profile.copy(twoFactorEnabled = true))
        return generated
    }

    fun verifyTwoFactorCode(enteredCode: String): TwoFactorAuthState {
        val current = dataSource.loadTwoFactorAuthState()
        val verifiedState = SunriseAuthSecurityService.verifyTwoFactorTotpCode(current, enteredCode)
        dataSource.saveTwoFactorAuthState(verifiedState)
        val profile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            profile.copy(
                twoFactorEnabled = verifiedState.isEnabled,
                twoFactorVerified = verifiedState.isVerified
            )
        )
        return verifiedState
    }

    fun loginWithGoogleLoginApi(
        googleEmail: String,
        idTokenOrSecret: String = "google-oauth-id-token",
        idToken: String = idTokenOrSecret,
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val session = SunriseAuthSecurityService.authenticateWithGoogleLoginApi(
            googleEmail = googleEmail,
            idTokenOrSecret = idToken,
            usePasskey = usePasskey
        )
        loginAndSyncGoogleAccount(
            googleEmail = session.authenticatedAccount,
            passwordOrToken = session.accessTokenPreview
        )
        if (usePasskey) {
            registerPasskeyForSso(SsoProvider.GOOGLE)
        }
        return session
    }

    fun loginWithFacebookLoginApi(
        facebookAccount: String,
        accessToken: String = "fb-graph-oauth-token",
        usePasskey: Boolean = false
    ): OAuthApiLoginSession {
        val session = SunriseAuthSecurityService.authenticateWithFacebookLoginApi(
            facebookAccount = facebookAccount,
            accessToken = accessToken,
            usePasskey = usePasskey
        )
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                isLoggedIn = true,
                authMethod = if (usePasskey) AuthMethod.PASSKEY_WEBAUTHN else AuthMethod.FACEBOOK_SSO,
                connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.FACEBOOK,
                passkeyEnabledProviders = if (usePasskey) {
                    currentProfile.passkeyEnabledProviders + SsoProvider.FACEBOOK
                } else {
                    currentProfile.passkeyEnabledProviders
                }
            )
        )
        dataSource.updatePlatformLogin(
            platform = IntegrationPlatform.FACEBOOK,
            accountHandle = session.authenticatedAccount,
            isEnabled = true
        )
        if (usePasskey) {
            registerPasskeyForSso(SsoProvider.FACEBOOK)
        }
        refreshState()
        return session
    }

    fun loginAndSyncMicrosoftAccount(
        microsoftEmail: String,
        authToken: String = "msal-oauth2-token",
        usePasskey: Boolean = false
    ): MicrosoftSyncSummary {
        val session = SunriseAuthSecurityService.authenticateWithMicrosoftIdentityApi(
            microsoftEmail = microsoftEmail,
            accessToken = authToken,
            usePasskey = usePasskey
        )
        val cleanEmail = session.authenticatedAccount
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                isLoggedIn = true,
                authMethod = if (usePasskey) AuthMethod.PASSKEY_WEBAUTHN else AuthMethod.MICROSOFT_SSO,
                connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.MICROSOFT,
                passkeyEnabledProviders = if (usePasskey) {
                    currentProfile.passkeyEnabledProviders + SsoProvider.MICROSOFT
                } else {
                    currentProfile.passkeyEnabledProviders
                }
            )
        )
        if (usePasskey) {
            registerPasskeyForSso(SsoProvider.MICROSOFT)
        }
        dataSource.updatePlatformLogin(IntegrationPlatform.MICROSOFT, cleanEmail, isEnabled = true)
        val syncedEvents = SunriseSeedData.syncedMicrosoftEcosystemEvents(cleanEmail, anchorDate)
        syncedEvents.forEach { dataSource.upsertEvent(it) }
        refreshState()

        val allMsftEvents = _rawEvents.value.filter { it.platform == IntegrationPlatform.MICROSOFT }
        val teamsCount = allMsftEvents.count { it.meetingUrl.contains("teams.microsoft.com", ignoreCase = true) }
        val oneDriveFiles = listOf(
            "OneDrive_Q4_Enterprise_Deck.pptx",
            "SharePoint_Architecture_Notes.docx",
            "Outlook_Calendar_Sync_Manifest.xlsx"
        )
        val summary = MicrosoftSyncSummary(
            microsoftAccountEmail = cleanEmail,
            isMicrosoftLoggedIn = true,
            lastSyncedTimestamp = "Synced Microsoft Outlook (${allMsftEvents.size} events), Teams ($teamsCount links) & OneDrive (${oneDriveFiles.size} files)",
            syncedOutlookEventsCount = allMsftEvents.size,
            syncedTeamsMeetingsCount = teamsCount,
            syncedOneDriveFiles = oneDriveFiles
        )
        dataSource.saveMicrosoftSyncSummary(summary)
        return summary
    }

    fun importIcsContent(
        icsText: String,
        sourceFileName: String = "imported_calendar.ics",
        fallbackDate: LocalDate = anchorDate,
        defaultTimeZoneId: String = dataSource.loadAppCustomization().timeZoneId
    ): List<CalendarEvent> {
        val imported = ICalParserAndExporter.parseIcsContent(
            icsText = icsText,
            defaultDate = fallbackDate,
            defaultTimeZoneId = defaultTimeZoneId
        )
        imported.forEach { dataSource.upsertEvent(it) }
        refreshState()

        val currentSummary = dataSource.loadICalImportSummary()
        dataSource.saveICalImportSummary(
            currentSummary.copy(
                lastImportedFileName = sourceFileName,
                importedEventsCount = currentSummary.importedEventsCount + imported.size
            )
        )
        return imported
    }

    fun importBuiltInSampleIcsCalendar(
        baseDate: LocalDate = anchorDate,
        timeZoneId: String = dataSource.loadAppCustomization().timeZoneId
    ): List<CalendarEvent> {
        val sampleIcs = ICalParserAndExporter.sampleBuiltInIcsCalendarContent(baseDate)
        return importIcsContent(
            icsText = sampleIcs,
            sourceFileName = "sunrise_remix_physical_import.ics",
            fallbackDate = baseDate,
            defaultTimeZoneId = timeZoneId
        )
    }

    fun importIcsFromPhysicalFile(
        file: File,
        fallbackDate: LocalDate = anchorDate,
        defaultTimeZoneId: String = dataSource.loadAppCustomization().timeZoneId
    ): List<CalendarEvent> {
        if (!file.exists()) return emptyList()
        val text = file.readText(Charsets.UTF_8)
        return importIcsContent(
            icsText = text,
            sourceFileName = file.name,
            fallbackDate = fallbackDate,
            defaultTimeZoneId = defaultTimeZoneId
        )
    }

    fun exportEventsToPhysicalIcsFile(
        file: File,
        timeZoneId: String = dataSource.loadAppCustomization().timeZoneId
    ): File {
        val exported = ICalParserAndExporter.exportToPhysicalIcsFile(
            file = file,
            events = _rawEvents.value,
            timeZoneId = timeZoneId
        )
        val currentSummary = dataSource.loadICalImportSummary()
        dataSource.saveICalImportSummary(
            currentSummary.copy(lastExportedFilePath = exported.absolutePath)
        )
        return exported
    }

    fun loadMicrosoftSyncSummary(): MicrosoftSyncSummary = dataSource.loadMicrosoftSyncSummary()

    fun loadTwoFactorAuthState(): TwoFactorAuthState = dataSource.loadTwoFactorAuthState()

    fun loadPasskeyCredentials(): List<PasskeyCredential> = dataSource.loadPasskeyCredentials()

    fun loadICalImportSummary(): ICalImportSummary = dataSource.loadICalImportSummary()

    fun loginAndSyncGoogleAccount(
        googleEmail: String,
        passwordOrToken: String = "google-oauth-active-token",
        scopes: Set<GoogleSyncScope> = dataSource.loadGoogleSyncSummary().enabledScopes.ifEmpty {
            GoogleSyncScope.entries.toSet()
        }
    ): GoogleSyncSummary {
        val cleanEmail = googleEmail.trim().ifBlank { "ivy.chen@gmail.com" }
        val currentProfile = dataSource.loadUserProfile()
        val displayFromEmail = cleanEmail.substringBefore("@")
            .split(".", "_", "-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { currentProfile.displayName }

        val updatedProfile = currentProfile.copy(
            username = cleanEmail.substringBefore("@"),
            displayName = displayFromEmail,
            email = cleanEmail,
            isLoggedIn = passwordOrToken.isNotBlank() || true,
            authMethod = AuthMethod.GOOGLE_SSO,
            connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.GOOGLE
        )
        dataSource.saveUserProfile(updatedProfile)

        dataSource.updatePlatformLogin(IntegrationPlatform.GOOGLE_CALENDAR, cleanEmail, isEnabled = true)
        if (GoogleSyncScope.GOOGLE_TASKS in scopes) {
            dataSource.updatePlatformLogin(IntegrationPlatform.TASKS, "$cleanEmail (Google Tasks)", isEnabled = true)
        }
        if (GoogleSyncScope.GOOGLE_CONTACTS in scopes) {
            dataSource.updatePlatformLogin(IntegrationPlatform.BIRTHDAYS, "Google Contacts ($cleanEmail)", isEnabled = true)
        }

        val syncedItems = SunriseSeedData.syncedGoogleEcosystemEvents(
            googleEmail = cleanEmail,
            anchorDate = anchorDate,
            scopes = scopes
        )
        syncedItems.forEach { dataSource.upsertEvent(it) }
        refreshState()

        val contacts = if (GoogleSyncScope.GOOGLE_CONTACTS in scopes) {
            SunriseSeedData.syncedGoogleContacts(cleanEmail)
        } else {
            emptyList()
        }
        val driveFiles = if (GoogleSyncScope.GOOGLE_DRIVE in scopes) {
            SunriseSeedData.syncedGoogleDriveAttachments(cleanEmail)
        } else {
            emptyList()
        }
        val allEvents = _rawEvents.value
        val googleTasksCount = allEvents.count { it.platform == IntegrationPlatform.TASKS }
        val googleEventsCount = allEvents.count { it.platform == IntegrationPlatform.GOOGLE_CALENDAR }

        val summary = GoogleSyncSummary(
            googleAccountEmail = cleanEmail,
            isGoogleLoggedIn = true,
            lastSyncedTimestamp = "Synced Google Contacts (${contacts.size}), Drive (${driveFiles.size}), Calendar ($googleEventsCount) & Tasks ($googleTasksCount)",
            enabledScopes = scopes,
            syncedContacts = contacts,
            syncedDriveFiles = driveFiles,
            syncedTasksCount = googleTasksCount,
            syncedEventsCount = googleEventsCount
        )
        dataSource.saveGoogleSyncSummary(summary)
        return summary
    }

    fun createGoogleCalendarTask(
        title: String,
        notes: String = "",
        dueDate: LocalDate = anchorDate,
        taskListName: String = "My Tasks"
    ): CalendarEvent {
        val cleanTitle = title.trim().ifBlank { "New Google Calendar Task" }
        val cleanList = taskListName.trim().ifBlank { "My Tasks" }
        val googleSummary = dataSource.loadGoogleSyncSummary()
        val accountHandle = googleSummary.googleAccountEmail.ifBlank { "ivy.chen@gmail.com" }
        val taskEvent = CalendarEvent(
            id = "gtask-${UUID.randomUUID()}",
            title = cleanTitle,
            description = notes.trim().ifBlank { "Synced with Google Calendar Tasks ($cleanList)" },
            date = dueDate,
            startTime = LocalTime.of(12, 0),
            endTime = LocalTime.of(12, 30),
            isAllDay = false,
            location = "Google Tasks · $cleanList",
            platform = IntegrationPlatform.TASKS,
            color = EventColor.EMERALD_TEAL,
            recurrence = RecurrenceRule.NONE,
            rsvpStatus = RsvpStatus.GOING,
            socialHandle = accountHandle,
            attendees = listOf(accountHandle),
            reminderMinutes = 15,
            isCompleted = false,
            googleTaskListName = cleanList
        )
        val saved = saveEvent(taskEvent)
        val updatedCount = _rawEvents.value.count { it.platform == IntegrationPlatform.TASKS }
        dataSource.saveGoogleSyncSummary(
            googleSummary.copy(
                syncedTasksCount = updatedCount,
                lastSyncedTimestamp = "Added Google Task '$cleanTitle' to $cleanList"
            )
        )
        return saved
    }

    // ---------------------------------------------------------------------------------------------
    // v1.6.0: tagging & user modifications
    // ---------------------------------------------------------------------------------------------

    fun allKnownTags(): List<String> =
        (DEFAULT_TAG_SUGGESTIONS + _rawEvents.value.flatMap { it.tags })
            .map { normalizeTag(it) }
            .filter { it.length > 1 }
            .distinct()
            .sorted()

    fun updateEventTagsAndNotes(eventId: String, tags: List<String>, customNotes: String): CalendarEvent? {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return null
        val updated = existing.copy(
            tags = tags.map { normalizeTag(it) }.filter { it.length > 1 }.distinct(),
            customUserNotes = customNotes.trim(),
            isModifiedByUser = true
        )
        dataSource.upsertEvent(updated)
        refreshState()
        return updated
    }

    // ---------------------------------------------------------------------------------------------
    // v1.6.0: real OAuth logins
    // ---------------------------------------------------------------------------------------------

    /**
     * Called after the provider's real login page redirected back and the code was exchanged for
     * a real access token. Does NOT seed demo data — real events are pulled by [syncLiveCloudCalendars].
     */
    fun completeRealOAuthLogin(
        provider: SsoProvider,
        profile: OAuthAccountProfile,
        token: OAuthTokenResult
    ): SunriseUserProfile {
        dataSource.saveOAuthAccessToken(provider, token.accessToken)
        val handle = profile.email.ifBlank { profile.displayName }.ifBlank { provider.defaultAccountHandle }
        val current = dataSource.loadUserProfile()
        val updated = current.copy(
            username = if (current.isLoggedIn) current.username else handle.substringBefore("@").removePrefix("@").ifBlank { current.username },
            displayName = if (current.isLoggedIn) current.displayName else profile.displayName.removePrefix("@").ifBlank { current.displayName },
            email = if (current.isLoggedIn || profile.email.isBlank()) current.email else profile.email,
            isLoggedIn = true,
            authMethod = when (provider) {
                SsoProvider.GOOGLE -> AuthMethod.GOOGLE_SSO
                SsoProvider.MICROSOFT -> AuthMethod.MICROSOFT_SSO
                SsoProvider.FACEBOOK -> AuthMethod.FACEBOOK_SSO
                SsoProvider.THREADS -> AuthMethod.THREADS_SSO
            },
            connectedSsoProviders = current.connectedSsoProviders + provider
        )
        dataSource.saveUserProfile(updated)
        dataSource.updatePlatformLogin(provider.linkedPlatform, handle, isEnabled = true)
        if (provider == SsoProvider.GOOGLE) {
            dataSource.updatePlatformLogin(IntegrationPlatform.TASKS, "$handle (Google Tasks)", isEnabled = true)
            dataSource.saveGoogleSyncSummary(
                dataSource.loadGoogleSyncSummary().copy(
                    googleAccountEmail = handle,
                    isGoogleLoggedIn = true,
                    lastSyncedTimestamp = "Signed in with Google (real OAuth) as $handle"
                )
            )
        }
        if (provider == SsoProvider.MICROSOFT) {
            dataSource.saveMicrosoftSyncSummary(
                dataSource.loadMicrosoftSyncSummary().copy(
                    microsoftAccountEmail = handle,
                    isMicrosoftLoggedIn = true,
                    lastSyncedTimestamp = "Signed in with Microsoft (real OAuth) as $handle"
                )
            )
        }
        refreshState()
        return updated
    }

    fun hasRealOAuthToken(provider: SsoProvider): Boolean = dataSource.loadOAuthAccessToken(provider).isNotBlank()

    /** Blocking network sync of Google Calendar, Google Tasks & Outlook using stored real tokens. */
    fun syncLiveCloudCalendars(from: LocalDate = anchorDate.minusDays(7)): Int {
        val incoming = mutableListOf<CalendarEvent>()
        dataSource.loadOAuthAccessToken(SsoProvider.GOOGLE).takeIf { it.isNotBlank() }?.let { token ->
            incoming += LiveCloudCalendarFetcher.fetchGoogleCalendarEvents(token, from, days = 60)
            incoming += LiveCloudCalendarFetcher.fetchGoogleTasks(token, anchorDate)
        }
        dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT).takeIf { it.isNotBlank() }?.let { token ->
            incoming += LiveCloudCalendarFetcher.fetchMicrosoftCalendarEvents(token, from, days = 60)
        }
        if (incoming.isEmpty()) return 0
        mergeIncomingCloudEvents(incoming)
        return incoming.size
    }

    private fun mergeIncomingCloudEvents(incoming: List<CalendarEvent>) {
        val local = dataSource.loadEvents()
        val incomingIds = incoming.map { it.id }.toSet()
        PostgresqlCloudSync.reconcileCloudSyncWithLocal(local, incoming)
            .filter { it.id in incomingIds }
            .forEach { dataSource.upsertEvent(it) }
        refreshState()
    }

    // ---------------------------------------------------------------------------------------------
    // v1.6.0: PostgreSQL cloud sync (on-device persistence stays in SQLite)
    // ---------------------------------------------------------------------------------------------

    fun loadPostgresSyncStatus(): PostgresqlDatabaseSyncStatus =
        dataSource.loadPostgresSyncStatus().copy(localPersistedEventsCount = _rawEvents.value.size)

    fun configurePostgresSync(restBaseUrl: String, apiKey: String): PostgresqlDatabaseSyncStatus {
        val url = restBaseUrl.trim()
        val status = dataSource.loadPostgresSyncStatus().copy(
            restBaseUrl = url,
            apiKey = apiKey.trim(),
            isConfigured = url.isNotBlank(),
            lastSyncSucceeded = false,
            lastSyncLabel = if (url.isBlank()) "PostgreSQL sync not configured · data is saved on-device (SQLite)" else "PostgreSQL sync configured · waiting for first sync"
        )
        dataSource.savePostgresSyncStatus(status)
        return loadPostgresSyncStatus()
    }

    /** Blocking: pull server rows, merge without losing local edits, then push the merged state. */
    fun syncWithPostgresql(ownerAccount: String = dataSource.loadUserProfile().email): PostgresqlDatabaseSyncStatus {
        val config = dataSource.loadPostgresSyncStatus()
        if (!config.isConfigured) return loadPostgresSyncStatus()
        val owner = ownerAccount.ifBlank { dataSource.loadUserProfile().username }
        val result = runCatching {
            val remote = PostgresqlCloudSync.pullEvents(config.restBaseUrl, config.apiKey, owner)
            val local = dataSource.loadEvents()
            val localIds = local.map { it.id }.toSet()
            // Remote-only rows are new on this device; shared rows merge preserving local user edits.
            val merged = PostgresqlCloudSync.reconcileCloudSyncWithLocal(local, remote.filter { it.id !in localIds })
            merged.filter { it.id !in localIds }.forEach { dataSource.upsertEvent(it) }
            refreshState()
            val pushed = PostgresqlCloudSync.pushEvents(config.restBaseUrl, config.apiKey, owner, dataSource.loadEvents())
            remote.size to pushed
        }
        val now = java.time.LocalTime.now().withSecond(0).withNano(0)
        val status = result.fold(
            onSuccess = { (pulled, pushed) ->
                config.copy(
                    lastSyncSucceeded = true,
                    pulledRecordsCount = pulled,
                    pushedRecordsCount = pushed,
                    lastSyncLabel = "PostgreSQL synced at $now · pulled $pulled, pushed $pushed rows"
                )
            },
            onFailure = { error ->
                config.copy(lastSyncSucceeded = false, lastSyncLabel = "PostgreSQL sync failed at $now: ${error.message?.take(140)}")
            }
        )
        dataSource.savePostgresSyncStatus(status)
        return loadPostgresSyncStatus()
    }

    // ---------------------------------------------------------------------------------------------
    // v1.6.0: starting-event notifications
    // ---------------------------------------------------------------------------------------------

    /** Occurrences on [date] (recurrences expanded) for enabled platforms. */
    fun occurrencesOn(date: LocalDate): List<CalendarEvent> {
        val enabled = _platformAccounts.value.filter { it.isEnabled }.map { it.platform }.toSet()
        return _rawEvents.value
            .filter { it.platform in enabled }
            .flatMap { CalendarDateUtils.expandEventOccurrences(it, date, date) }
    }

    /** Returns alerts that are due now and records them so each occurrence only notifies once. */
    fun consumeDueStartingAlerts(
        date: LocalDate = LocalDate.now(),
        time: LocalTime = LocalTime.now()
    ): List<StartingEventNotificationAlert> {
        val notified = dataSource.loadNotifiedEventKeys()
        val todays = occurrencesOn(date)
        val alerts = SunriseEventNotificationEngine.evaluateStartingSoonEvents(todays, date, time, notified)
        if (alerts.isNotEmpty()) {
            val alertIds = alerts.map { it.eventId }.toSet()
            val newKeys = todays.filter { it.id in alertIds }.map { SunriseEventNotificationEngine.notificationKey(it) }
            dataSource.saveNotifiedEventKeys(notified + newKeys)
        }
        return alerts
    }

    fun loadGoogleSyncSummary(): GoogleSyncSummary = dataSource.loadGoogleSyncSummary()

    fun saveGoogleSyncSummary(summary: GoogleSyncSummary) {
        dataSource.saveGoogleSyncSummary(summary)
    }

    fun resetToFreshInstallation() {
        dataSource.resetToFreshInstallation()
        refreshState()
    }

    fun loadUserProfile(): SunriseUserProfile = dataSource.loadUserProfile()

    fun saveUserProfile(profile: SunriseUserProfile) {
        dataSource.saveUserProfile(profile)
    }

    fun loadWidgetCustomization(): WidgetCustomizationConfig = dataSource.loadWidgetCustomization()

    fun saveWidgetCustomization(config: WidgetCustomizationConfig) {
        dataSource.saveWidgetCustomization(config)
    }

    fun loadAppCustomization(): AppCustomizationConfig = dataSource.loadAppCustomization()

    fun saveAppCustomization(config: AppCustomizationConfig) {
        dataSource.saveAppCustomization(config)
    }

    fun isOnboardingCompleted(): Boolean = dataSource.isOnboardingCompleted()

    fun setOnboardingCompleted(completed: Boolean) {
        dataSource.setOnboardingCompleted(completed)
    }

    fun loadUiScalePreset(): UiScalePreset = dataSource.loadUiScalePreset()

    fun saveUiScalePreset(preset: UiScalePreset) {
        dataSource.saveUiScalePreset(preset)
    }

    fun loadLayoutOverrideMode(): LayoutOverrideMode = dataSource.loadLayoutOverrideMode()

    fun saveLayoutOverrideMode(mode: LayoutOverrideMode) {
        dataSource.saveLayoutOverrideMode(mode)
    }

    fun syncConnectedPlatforms(): Int {
        val extraEvents = SunriseSeedData.extraSyncedPlatformEvents(anchorDate)
        extraEvents.forEach { dataSource.upsertEvent(it) }
        refreshState()
        return extraEvents.size
    }

    fun getUpcomingEventsForWidget(
        fromDate: LocalDate = anchorDate,
        limit: Int = 6
    ): List<CalendarEvent> {
        val enabledPlatforms = _platformAccounts.value
            .filter { it.isEnabled }
            .map { it.platform }
            .toSet()
        val rangeEnd = fromDate.plusDays(14)
        return _rawEvents.value
            .filter { it.platform in enabledPlatforms }
            .flatMap { CalendarDateUtils.expandEventOccurrences(it, fromDate, rangeEnd) }
            .sortedWith(compareBy<CalendarEvent> { it.date }.thenBy { if (it.isAllDay) 0 else 1 }.thenBy { it.startTime })
            .take(limit)
    }

    private fun refreshState() {
        val events = dataSource.loadEvents()
        _rawEvents.value = events
        val countsByPlatform = events.groupingBy { it.platform }.eachCount()
        _platformAccounts.value = dataSource.loadPlatformAccounts().map { account ->
            account.copy(syncedEventCount = countsByPlatform[account.platform] ?: 0)
        }
    }

    companion object {
        val DEFAULT_TAG_SUGGESTIONS = listOf("#work", "#personal", "#family", "#health", "#travel", "#social", "#focus", "#urgent")

        fun normalizeTag(raw: String): String {
            val clean = raw.trim().lowercase(java.util.Locale.US).replace(Regex("[^a-z0-9#_-]"), "")
            return if (clean.startsWith("#")) clean else "#$clean"
        }
    }
}
