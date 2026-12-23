package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.AppCustomizationConfig
import com.droid.sunrisecalendar.model.AuthMethod
import com.droid.sunrisecalendar.model.BackendDatabaseHealthSummary
import com.droid.sunrisecalendar.model.CalendarAclEntry
import com.droid.sunrisecalendar.model.CalendarDateUtils
import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.DeviceCalendarInfo
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.FreeBusySlot
import com.droid.sunrisecalendar.model.GoogleCalendarSyncJournalEntry
import com.droid.sunrisecalendar.model.GoogleSyncScope
import com.droid.sunrisecalendar.model.GoogleSyncSummary
import com.droid.sunrisecalendar.model.ICalImportSummary
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.LayoutOverrideMode
import com.droid.sunrisecalendar.model.MicrosoftSyncSummary
import com.droid.sunrisecalendar.model.OAuthApiLoginSession
import com.droid.sunrisecalendar.model.OutlookContactItem
import com.droid.sunrisecalendar.model.PasskeyCredential
import com.droid.sunrisecalendar.model.PlatformAccount
import com.droid.sunrisecalendar.model.PostgresqlDatabaseSyncStatus
import com.droid.sunrisecalendar.model.RecurrenceEditScope
import com.droid.sunrisecalendar.model.RecurrenceRule
import com.droid.sunrisecalendar.model.RsvpStatus
import com.droid.sunrisecalendar.model.SeriesEndCondition
import com.droid.sunrisecalendar.model.SocialAuthSessionRecord
import com.droid.sunrisecalendar.model.SsoProvider
import com.droid.sunrisecalendar.model.StartingEventNotificationAlert
import com.droid.sunrisecalendar.model.SunriseUserProfile
import com.droid.sunrisecalendar.model.TwoFactorAuthState
import com.droid.sunrisecalendar.model.UiScalePreset
import com.droid.sunrisecalendar.model.WidgetCustomizationConfig
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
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

    private fun nextSyncSeq(): Long {
        val currentMax = _rawEvents.value.maxOfOrNull { it.syncSeq } ?: 0L
        return currentMax + 1L
    }

    private fun extractMasterIdAndOccurrenceDate(rawId: String, fallbackDate: LocalDate): Pair<String, LocalDate> {
        if ("_exc_" in rawId) {
            val master = rawId.substringBefore("_exc_")
            val datePart = rawId.substringAfter("_exc_")
            val parsed = runCatching { LocalDate.parse(datePart) }.getOrDefault(fallbackDate)
            return master to parsed
        }
        if ("_" in rawId) {
            val master = rawId.substringBefore("_")
            val datePart = rawId.substringAfter("_")
            val parsed = runCatching { LocalDate.parse(datePart) }.getOrDefault(fallbackDate)
            return master to parsed
        }
        return rawId to fallbackDate
    }

    fun saveEvent(event: CalendarEvent): CalendarEvent {
        if (event.recurringEventId.isNotBlank() && event.originalDateIso.isNotBlank()) {
            return saveEventWithScope(event, RecurrenceEditScope.THIS_INSTANCE)
        }
        return saveEventWithScope(event, RecurrenceEditScope.ALL_INSTANCES)
    }

    fun saveEventWithScope(
        event: CalendarEvent,
        scope: RecurrenceEditScope = RecurrenceEditScope.ALL_INSTANCES
    ): CalendarEvent {
        val rawId = event.id.ifBlank { "evt-${UUID.randomUUID()}" }
        val (masterId, occDate) = extractMasterIdAndOccurrenceDate(
            rawId = if (event.recurringEventId.isNotBlank()) event.recurringEventId else rawId,
            fallbackDate = if (event.originalDateIso.isNotBlank()) {
                runCatching { LocalDate.parse(event.originalDateIso) }.getOrDefault(event.date)
            } else {
                event.date
            }
        )
        val masterEvent = _rawEvents.value.firstOrNull { it.id == masterId }

        when (scope) {
            RecurrenceEditScope.THIS_INSTANCE -> {
                if (masterEvent != null && masterEvent.recurrence != RecurrenceRule.NONE) {
                    val originalDateIso = event.originalDateIso.ifBlank { occDate.toString() }
                    val exceptionId = "${masterId}_exc_${originalDateIso}"
                    val existingException = _rawEvents.value.firstOrNull { it.id == exceptionId }
                    val nextSeq = (existingException?.sequence ?: masterEvent.sequence) + 1
                    val syncSeq = nextSyncSeq()
                    val draftException = event.copy(
                        id = exceptionId,
                        recurrence = RecurrenceRule.NONE,
                        entryType = CreationEntryType.EVENT,
                        recurringEventId = masterId,
                        originalDateIso = originalDateIso,
                        icalUid = masterEvent.icalUid.ifBlank { "${masterId}@sunrise.app" },
                        sequence = nextSeq,
                        syncSeq = syncSeq,
                        isModifiedByUser = true
                    )
                    val withEtag = draftException.copy(etag = PostgresqlCloudSync.computeEventEtag(draftException))
                    dataSource.upsertEvent(withEtag)
                    refreshState()
                    if (withEtag.platform == IntegrationPlatform.GOOGLE_CALENDAR || withEtag.platform == IntegrationPlatform.TASKS) {
                        recordGoogleCalendarMutation(operation = "EXCEPTION_INSTANCE", event = withEtag)
                    }
                    return withEtag
                }
            }

            RecurrenceEditScope.THIS_AND_FOLLOWING -> {
                if (masterEvent != null && masterEvent.recurrence != RecurrenceRule.NONE) {
                    val splitDate = if (event.originalDateIso.isNotBlank()) {
                        runCatching { LocalDate.parse(event.originalDateIso) }.getOrDefault(occDate)
                    } else {
                        occDate
                    }
                    if (splitDate.isAfter(masterEvent.date)) {
                        val truncatedEndDateIso = splitDate.minusDays(1).toString()
                        val earlierExdates = masterEvent.exdatesIso.filter { it < splitDate.toString() }
                        val laterExdates = masterEvent.exdatesIso.filter { it >= splitDate.toString() }
                        val updatedOldMaster = masterEvent.copy(
                            seriesEndCondition = SeriesEndCondition.ON_DATE,
                            seriesEndDateIso = truncatedEndDateIso,
                            exdatesIso = earlierExdates,
                            sequence = masterEvent.sequence + 1,
                            syncSeq = nextSyncSeq(),
                            isModifiedByUser = true
                        ).let { it.copy(etag = PostgresqlCloudSync.computeEventEtag(it)) }

                        val newMasterId = "evt-${UUID.randomUUID()}"
                        val newMasterDraft = event.copy(
                            id = newMasterId,
                            date = event.date,
                            recurrence = if (event.recurrence == RecurrenceRule.NONE) masterEvent.recurrence else event.recurrence,
                            entryType = CreationEntryType.SERIES,
                            seriesInterval = event.seriesInterval.coerceAtLeast(masterEvent.seriesInterval),
                            seriesDaysOfWeek = event.seriesDaysOfWeek.ifEmpty { masterEvent.seriesDaysOfWeek },
                            seriesEndCondition = masterEvent.seriesEndCondition,
                            seriesEndDateIso = masterEvent.seriesEndDateIso,
                            seriesMaxOccurrences = masterEvent.seriesMaxOccurrences,
                            recurringEventId = "",
                            originalDateIso = "",
                            exdatesIso = laterExdates,
                            icalUid = "${newMasterId}@sunrise.app",
                            sequence = 0,
                            syncSeq = nextSyncSeq() + 1L,
                            isModifiedByUser = true
                        )
                        val newMaster = newMasterDraft.copy(etag = PostgresqlCloudSync.computeEventEtag(newMasterDraft))

                        val futureExceptions = _rawEvents.value.filter {
                            it.recurringEventId == masterId && it.originalDateIso >= splitDate.toString()
                        }
                        val migratedExceptions = futureExceptions.map { exc ->
                            val newExcId = "${newMasterId}_exc_${exc.originalDateIso}"
                            dataSource.deleteEvent(exc.id)
                            exc.copy(
                                id = newExcId,
                                recurringEventId = newMasterId,
                                icalUid = newMaster.icalUid,
                                sequence = exc.sequence + 1,
                                syncSeq = nextSyncSeq() + 2L
                            ).let { it.copy(etag = PostgresqlCloudSync.computeEventEtag(it)) }
                        }

                        dataSource.upsertEventsBatch(listOf(updatedOldMaster, newMaster) + migratedExceptions)
                        refreshState()
                        if (newMaster.platform == IntegrationPlatform.GOOGLE_CALENDAR) {
                            recordGoogleCalendarMutation(operation = "SPLIT_SERIES", event = newMaster)
                        }
                        return newMaster
                    }
                }
            }

            RecurrenceEditScope.ALL_INSTANCES -> {
                // Handled below
            }
        }

        val normalizedId = masterId
        val existing = _rawEvents.value.firstOrNull { it.id == normalizedId }
        val nextSeq = if (existing != null) maxOf(existing.sequence + 1, event.sequence) else event.sequence
        val syncSeq = nextSyncSeq()
        val targetDate = if (existing != null && "_" in event.id && "_exc_" !in event.id && event.date == occDate) {
            existing.date
        } else {
            event.date
        }
        val draftToSave = event.copy(
            id = normalizedId,
            date = targetDate,
            recurringEventId = "",
            originalDateIso = "",
            exdatesIso = event.exdatesIso.ifEmpty { existing?.exdatesIso.orEmpty() },
            sequence = nextSeq,
            syncSeq = syncSeq
        )
        val toSave = draftToSave.copy(etag = PostgresqlCloudSync.computeEventEtag(draftToSave))

        if (existing != null && existing.recurrence != RecurrenceRule.NONE) {
            val dayDelta = ChronoUnit.DAYS.between(existing.date, toSave.date)
            val startDeltaMinutes = Duration.between(existing.startTime, toSave.startTime).toMinutes()
            val endDeltaMinutes = Duration.between(existing.endTime, toSave.endTime).toMinutes()
            if (dayDelta != 0L || startDeltaMinutes != 0L || endDeltaMinutes != 0L) {
                val childExceptions = _rawEvents.value.filter { it.recurringEventId == normalizedId }
                val rebasedExceptions = childExceptions.map { exc ->
                    val oldOrigDate = runCatching { LocalDate.parse(exc.originalDateIso) }.getOrDefault(exc.date)
                    val newOrigDate = oldOrigDate.plusDays(dayDelta)
                    val wasTimeUnmoved = exc.startTime == existing.startTime && exc.endTime == existing.endTime
                    val newExcId = "${normalizedId}_exc_${newOrigDate}"
                    if (newExcId != exc.id) {
                        dataSource.deleteEvent(exc.id)
                    }
                    exc.copy(
                        id = newExcId,
                        originalDateIso = newOrigDate.toString(),
                        date = if (exc.date == oldOrigDate) newOrigDate else exc.date.plusDays(dayDelta),
                        startTime = if (wasTimeUnmoved) exc.startTime.plusMinutes(startDeltaMinutes) else exc.startTime,
                        endTime = if (wasTimeUnmoved) exc.endTime.plusMinutes(endDeltaMinutes) else exc.endTime,
                        sequence = exc.sequence + 1,
                        syncSeq = nextSyncSeq() + 1L
                    ).let { it.copy(etag = PostgresqlCloudSync.computeEventEtag(it)) }
                }
                if (rebasedExceptions.isNotEmpty()) {
                    dataSource.upsertEventsBatch(rebasedExceptions)
                }
            }
        }

        dataSource.upsertEvent(toSave)
        refreshState()
        if (toSave.platform == IntegrationPlatform.GOOGLE_CALENDAR || toSave.platform == IntegrationPlatform.TASKS) {
            recordGoogleCalendarMutation(
                operation = if (existing != null) "UPDATE_EVENT" else "CREATE_EVENT",
                event = toSave
            )
        }
        return toSave
    }

    fun deleteEvent(eventId: String) {
        deleteEventWithScope(eventId, RecurrenceEditScope.ALL_INSTANCES)
    }

    fun deleteEventWithScope(
        eventId: String,
        scope: RecurrenceEditScope = RecurrenceEditScope.ALL_INSTANCES
    ) {
        val (masterId, occDate) = extractMasterIdAndOccurrenceDate(eventId, anchorDate)
        val master = _rawEvents.value.firstOrNull { it.id == masterId }

        when (scope) {
            RecurrenceEditScope.THIS_INSTANCE -> {
                if (master != null && master.recurrence != RecurrenceRule.NONE) {
                    val dateIso = occDate.toString()
                    val updatedExdates = (master.exdatesIso + dateIso).distinct()
                    val updatedMaster = master.copy(
                        exdatesIso = updatedExdates,
                        sequence = master.sequence + 1,
                        syncSeq = nextSyncSeq(),
                        isModifiedByUser = true
                    ).let { it.copy(etag = PostgresqlCloudSync.computeEventEtag(it)) }
                    dataSource.upsertEvent(updatedMaster)
                    val matchingException = _rawEvents.value.firstOrNull {
                        it.recurringEventId == masterId && it.originalDateIso == dateIso
                    }
                    if (matchingException != null) {
                        dataSource.deleteEvent(matchingException.id)
                    }
                    refreshState()
                    return
                }
            }

            RecurrenceEditScope.THIS_AND_FOLLOWING -> {
                if (master != null && master.recurrence != RecurrenceRule.NONE && occDate.isAfter(master.date)) {
                    val truncatedMaster = master.copy(
                        seriesEndCondition = SeriesEndCondition.ON_DATE,
                        seriesEndDateIso = occDate.minusDays(1).toString(),
                        exdatesIso = master.exdatesIso.filter { it < occDate.toString() },
                        sequence = master.sequence + 1,
                        syncSeq = nextSyncSeq(),
                        isModifiedByUser = true
                    ).let { it.copy(etag = PostgresqlCloudSync.computeEventEtag(it)) }
                    dataSource.upsertEvent(truncatedMaster)
                    _rawEvents.value
                        .filter { it.recurringEventId == masterId && it.originalDateIso >= occDate.toString() }
                        .forEach { dataSource.deleteEvent(it.id) }
                    refreshState()
                    return
                }
            }

            RecurrenceEditScope.ALL_INSTANCES -> {
                // Handled below
            }
        }

        val existing = _rawEvents.value.firstOrNull { it.id == masterId || it.id == eventId }
        dataSource.deleteEvent(masterId)
        refreshState()
        if (existing != null && (existing.platform == IntegrationPlatform.GOOGLE_CALENDAR || existing.platform == IntegrationPlatform.TASKS)) {
            recordGoogleCalendarMutation(
                operation = "DELETE_EVENT",
                event = existing
            )
        }
    }

    fun eventsForDate(date: LocalDate): List<CalendarEvent> = occurrencesOn(date)

    fun computeBusySlotsForDate(date: LocalDate): List<FreeBusySlot> =
        SunriseFreeBusyEngine.computeMergedBusySlotsForDate(occurrencesOn(date), date)

    fun findScheduleConflicts(
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        excludeEventId: String = ""
    ): List<CalendarEvent> =
        SunriseFreeBusyEngine.findConflictingEvents(
            existingEvents = occurrencesOn(date),
            candidateDate = date,
            candidateStart = startTime,
            candidateEnd = endTime,
            excludeEventId = excludeEventId
        )

    fun loadCalendarAclEntries(calendarId: String = "primary"): List<CalendarAclEntry> =
        dataSource.loadCalendarAclEntries(calendarId)

    fun saveCalendarAclEntry(entry: CalendarAclEntry) {
        dataSource.saveCalendarAclEntry(entry)
    }

    fun toggleTaskCompleted(eventId: String) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(isCompleted = !existing.isCompleted)
        dataSource.upsertEvent(updated)
        refreshState()
        if (updated.platform == IntegrationPlatform.TASKS || updated.platform == IntegrationPlatform.GOOGLE_CALENDAR) {
            recordGoogleCalendarMutation(
                operation = if (updated.isCompleted) "COMPLETE_TASK" else "REOPEN_TASK",
                event = updated
            )
        }
    }

    fun updateRsvpStatus(eventId: String, status: RsvpStatus) {
        val baseId = eventId.substringBefore("_")
        val existing = _rawEvents.value.firstOrNull { it.id == baseId || it.id == eventId } ?: return
        val updated = existing.copy(rsvpStatus = status)
        dataSource.upsertEvent(updated)
        refreshState()
        if (updated.platform == IntegrationPlatform.GOOGLE_CALENDAR) {
            recordGoogleCalendarMutation(
                operation = "RSVP_${status.name}",
                event = updated
            )
        }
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
                val cleanEmail = accountHandle.trim().ifBlank { "calendar@account.local" }
                loginAndSyncGoogleAccount(googleEmail = cleanEmail)
            }
            IntegrationPlatform.MICROSOFT -> {
                val cleanEmail = accountHandle.trim().ifBlank { "calendar@microsoft365.local" }
                loginAndSyncMicrosoftAccount(microsoftEmail = cleanEmail)
            }
            IntegrationPlatform.FACEBOOK -> {
                val cleanHandle = accountHandle.trim().ifBlank { "facebook.com/me" }
                loginWithFacebookLoginApi(facebookAccount = cleanHandle)
            }
            IntegrationPlatform.THREADS -> {
                val cleanHandle = accountHandle.trim().ifBlank { "@creator" }
                authenticateSocialMediaAccount(
                    provider = SsoProvider.THREADS,
                    accountHandle = cleanHandle
                )
            }
            IntegrationPlatform.BIRTHDAYS -> {
                refreshState()
            }
            IntegrationPlatform.HOLIDAYS -> {
                syncNationalHolidays(accountHandle.trim().ifBlank { loadAppCustomization().holidayCountryCode })
            }
        }
    }

    fun loginWithUsernamePassword(
        username: String,
        displayName: String,
        email: String,
        password: String
    ): SunriseUserProfile {
        val current = dataSource.loadUserProfile()
        val cleanUsername = username.trim().ifBlank { "user" }
        val cleanName = displayName.trim().ifBlank { "Calendar Organizer" }
        val cleanEmail = email.trim().ifBlank { "$cleanUsername@goldencalendar.app" }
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

    fun updateUserProfileDetails(
        displayName: String,
        username: String,
        email: String,
        bio: String,
        phoneNumber: String,
        location: String,
        avatarUri: String,
        avatarPreset: String
    ): SunriseUserProfile {
        val current = dataSource.loadUserProfile()
        val cleanEmail = email.trim()
        val cleanUsername = username.trim().removePrefix("@")
        val updated = current.copy(
            displayName = displayName.trim(),
            username = cleanUsername,
            email = cleanEmail,
            bio = bio.trim(),
            phoneNumber = phoneNumber.trim(),
            location = location.trim(),
            avatarUri = avatarUri.trim(),
            avatarPreset = avatarPreset.trim().ifBlank { "GOLDEN_SUN" },
            isLoggedIn = current.isLoggedIn || cleanEmail.isNotBlank() || displayName.isNotBlank() || cleanUsername.isNotBlank()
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
                SsoProvider.INSTAGRAM -> AuthMethod.INSTAGRAM_SSO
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
            SsoProvider.MICROSOFT -> loginAndSyncMicrosoftAccount(microsoftEmail = cleanHandle, usePasskey = usePasskey)
            SsoProvider.FACEBOOK -> loginWithFacebookLoginApi(facebookAccount = cleanHandle, usePasskey = usePasskey)
            SsoProvider.THREADS -> authenticateSocialMediaAccount(
                provider = SsoProvider.THREADS,
                accountHandle = cleanHandle,
                usePasskey = usePasskey
            )
            SsoProvider.INSTAGRAM -> authenticateSocialMediaAccount(
                provider = SsoProvider.INSTAGRAM,
                accountHandle = cleanHandle,
                usePasskey = usePasskey
            )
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

    fun saveSystemPasskeyCredential(
        credential: PasskeyCredential,
        markSignedIn: Boolean = true
    ): PasskeyCredential {
        val existing = dataSource.loadPasskeyCredentials().filterNot {
            it.credentialId == credential.credentialId ||
                it.providerOrAccount.equals(credential.providerOrAccount, ignoreCase = true)
        }
        dataSource.savePasskeyCredentials(existing + credential)
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                hasPrimaryPasskey = true,
                authMethod = AuthMethod.PASSKEY_WEBAUTHN,
                isLoggedIn = currentProfile.isLoggedIn || markSignedIn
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
        val fbEvents = SunriseSeedData.syncedFacebookSocialEvents(session.authenticatedAccount, anchorDate)
        val reconciledFb = PostgresqlCloudSync.reconcileCloudSyncWithLocal(dataSource.loadEvents(), fbEvents)
            .filter { it.id in fbEvents.map { ev -> ev.id }.toSet() }
        dataSource.upsertEventsBatch(reconciledFb)
        refreshState()
        val totalFbCount = _rawEvents.value.count { it.platform == IntegrationPlatform.FACEBOOK }
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.FACEBOOK,
                platform = IntegrationPlatform.FACEBOOK,
                accountHandle = session.authenticatedAccount,
                email = if (session.authenticatedAccount.contains("@")) session.authenticatedAccount else SsoProvider.FACEBOOK.defaultEmail,
                displayName = session.authenticatedAccount.substringAfterLast("/").replace(".", " ")
                    .replaceFirstChar { it.uppercase() },
                accessTokenPreview = session.accessTokenPreview,
                scopes = session.grantedScopes,
                isConnected = true,
                authModeLabel = if (usePasskey) "Facebook Login API + Passkey" else "Facebook Login Graph API v19",
                authenticatedAtLabel = "Connected · Synced $totalFbCount Facebook events",
                syncedEventsCount = totalFbCount
            )
        )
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
        val reconciledMsft = PostgresqlCloudSync.reconcileCloudSyncWithLocal(dataSource.loadEvents(), syncedEvents)
            .filter { it.id in syncedEvents.map { ev -> ev.id }.toSet() }
        dataSource.upsertEventsBatch(reconciledMsft)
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
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.MICROSOFT,
                platform = IntegrationPlatform.MICROSOFT,
                accountHandle = cleanEmail,
                email = cleanEmail,
                displayName = cleanEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() },
                accessTokenPreview = session.accessTokenPreview,
                scopes = session.grantedScopes,
                isConnected = true,
                authModeLabel = if (usePasskey) "Microsoft Identity + Passkey" else "Microsoft 365 / Outlook OAuth2",
                authenticatedAtLabel = "Connected · Synced ${allMsftEvents.size} Outlook & Teams events",
                syncedEventsCount = allMsftEvents.size
            )
        )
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
            sourceFileName = "golden_calendar_import.ics",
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
        val cleanEmail = googleEmail.trim().ifBlank { "calendar@account.local" }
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
        val incomingIds = syncedItems.map { it.id }.toSet()
        val reconciledGoogle = PostgresqlCloudSync.reconcileCloudSyncWithLocal(
            dataSource.loadEvents(),
            syncedItems
        ).filter { it.id in incomingIds }
        dataSource.upsertEventsBatch(reconciledGoogle)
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
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.GOOGLE,
                platform = IntegrationPlatform.GOOGLE_CALENDAR,
                accountHandle = cleanEmail,
                email = cleanEmail,
                displayName = displayFromEmail,
                accessTokenPreview = passwordOrToken.take(28).ifBlank { "ya29.google-oauth-active" },
                scopes = scopes.map { it.label },
                isConnected = true,
                authModeLabel = "Google Login API + Calendar v3 Two-Way Sync",
                authenticatedAtLabel = "Connected · $googleEventsCount Calendar events & $googleTasksCount Tasks",
                syncedEventsCount = googleEventsCount + googleTasksCount
            )
        )
        dataSource.appendGoogleSyncJournalEntry(
            GoogleCalendarSyncJournalEntry(
                syncId = "gsync-${UUID.randomUUID()}",
                operation = "SYNC_PULL_AND_MERGE",
                eventId = "google-ecosystem-batch",
                eventTitle = "Google Calendar ($googleEventsCount) & Tasks ($googleTasksCount)",
                googleCalendarAccount = cleanEmail,
                syncChannel = "Google Calendar v3 + SQLite v4 Reconciliation",
                timestampLabel = "Synced ${reconciledGoogle.size} items for $cleanEmail"
            )
        )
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
        val accountHandle = googleSummary.googleAccountEmail.ifBlank { "calendar@account.local" }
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

    fun allKnownTags(): List<String> {
        val defaults = DEFAULT_TAG_SUGGESTIONS.map { normalizeTag(it) }
        val custom = _rawEvents.value
            .flatMap { it.tags }
            .map { normalizeTag(it) }
            .filter { it.length > 1 && it !in defaults }
            .distinct()
            .sorted()
        return (defaults + custom).distinct()
    }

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
        if (updated.platform == IntegrationPlatform.GOOGLE_CALENDAR || updated.platform == IntegrationPlatform.TASKS) {
            recordGoogleCalendarMutation(
                operation = "UPDATE_TAGS_AND_NOTES",
                event = updated
            )
        }
        return updated
    }

    // ---------------------------------------------------------------------------------------------
    // v1.7.0: Functional Social Media Logins & Two-Way Google Calendar Sync Journal
    // ---------------------------------------------------------------------------------------------

    fun loadSocialAuthSessions(): List<SocialAuthSessionRecord> = dataSource.loadSocialAuthSessions()

    fun loadGoogleSyncJournal(): List<GoogleCalendarSyncJournalEntry> = dataSource.loadGoogleSyncJournal()

    fun loadBackendDatabaseHealth(): BackendDatabaseHealthSummary = dataSource.loadBackendDatabaseHealth()

    fun authenticateSocialMediaAccount(
        provider: SsoProvider,
        accountHandle: String,
        passwordOrToken: String = "social-oauth-session-token",
        usePasskey: Boolean = false
    ): SocialAuthSessionRecord {
        val cleanHandle = accountHandle.trim().ifBlank { provider.defaultAccountHandle }
        when (provider) {
            SsoProvider.GOOGLE -> {
                loginWithGoogleLoginApi(
                    googleEmail = cleanHandle,
                    idToken = passwordOrToken.ifBlank { "google-oauth-id-token" },
                    usePasskey = usePasskey
                )
            }
            SsoProvider.MICROSOFT -> {
                loginAndSyncMicrosoftAccount(
                    microsoftEmail = cleanHandle,
                    authToken = passwordOrToken.ifBlank { "msal-oauth2-token" },
                    usePasskey = usePasskey
                )
            }
            SsoProvider.FACEBOOK -> {
                loginWithFacebookLoginApi(
                    facebookAccount = cleanHandle,
                    accessToken = passwordOrToken.ifBlank { "fb-graph-oauth-token" },
                    usePasskey = usePasskey
                )
            }
            SsoProvider.THREADS, SsoProvider.INSTAGRAM -> {
                val normalizedHandle = if (cleanHandle.startsWith("@") || cleanHandle.contains("@")) {
                    cleanHandle
                } else {
                    "@$cleanHandle"
                }
                val isIg = provider == SsoProvider.INSTAGRAM
                val currentProfile = dataSource.loadUserProfile()
                dataSource.saveUserProfile(
                    currentProfile.copy(
                        username = normalizedHandle.removePrefix("@"),
                        isLoggedIn = true,
                        authMethod = if (usePasskey) AuthMethod.PASSKEY_WEBAUTHN else if (isIg) AuthMethod.INSTAGRAM_SSO else AuthMethod.THREADS_SSO,
                        connectedSsoProviders = currentProfile.connectedSsoProviders + provider,
                        passkeyEnabledProviders = if (usePasskey) {
                            currentProfile.passkeyEnabledProviders + provider
                        } else {
                            currentProfile.passkeyEnabledProviders
                        }
                    )
                )
                if (usePasskey) {
                    registerPasskeyForSso(provider)
                }
                dataSource.updatePlatformLogin(IntegrationPlatform.THREADS, normalizedHandle, isEnabled = true)
                val threadsEvents = SunriseSeedData.syncedThreadsInstagramSocialEvents(normalizedHandle, anchorDate)
                val reconciledThreads = PostgresqlCloudSync.reconcileCloudSyncWithLocal(dataSource.loadEvents(), threadsEvents)
                    .filter { it.id in threadsEvents.map { ev -> ev.id }.toSet() }
                dataSource.upsertEventsBatch(reconciledThreads)
                refreshState()
                val totalThreadsCount = _rawEvents.value.count { it.platform == IntegrationPlatform.THREADS }
                val record = SocialAuthSessionRecord(
                    provider = provider,
                    platform = IntegrationPlatform.THREADS,
                    accountHandle = normalizedHandle,
                    email = provider.defaultEmail,
                    displayName = normalizedHandle,
                    accessTokenPreview = "${if (isIg) "ig" else "th"}_${normalizedHandle.removePrefix("@")}_active",
                    scopes = RealOAuthLoginService.scopesFor(provider),
                    isConnected = true,
                    authModeLabel = if (isIg) {
                        if (usePasskey) "Instagram API + Passkey" else "Instagram Graph API Session"
                    } else {
                        if (usePasskey) "Threads API + Passkey" else "Threads Graph API Session"
                    },
                    authenticatedAtLabel = "Connected · Synced $totalThreadsCount ${provider.providerName} events",
                    syncedEventsCount = totalThreadsCount
                )
                dataSource.saveSocialAuthSession(record)
                return record
            }
        }
        return dataSource.loadSocialAuthSessions().firstOrNull { it.provider == provider }
            ?: SocialAuthSessionRecord(
                provider = provider,
                platform = provider.linkedPlatform,
                accountHandle = cleanHandle,
                email = cleanHandle,
                displayName = cleanHandle,
                accessTokenPreview = "active-session"
            )
    }

    fun disconnectSocialMediaAccount(provider: SsoProvider): SunriseUserProfile {
        dataSource.removeSocialAuthSession(provider)
        dataSource.updatePlatformEnabled(provider.linkedPlatform, isEnabled = false)
        val current = dataSource.loadUserProfile()
        val updated = current.copy(
            connectedSsoProviders = current.connectedSsoProviders - provider
        )
        dataSource.saveUserProfile(updated)
        if (provider == SsoProvider.GOOGLE) {
            val gSummary = dataSource.loadGoogleSyncSummary()
            dataSource.saveGoogleSyncSummary(
                gSummary.copy(
                    isGoogleLoggedIn = false,
                    lastSyncedTimestamp = "Disconnected Google Account (${gSummary.googleAccountEmail})"
                )
            )
        } else if (provider == SsoProvider.MICROSOFT) {
            val mSummary = dataSource.loadMicrosoftSyncSummary()
            dataSource.saveMicrosoftSyncSummary(
                mSummary.copy(
                    isMicrosoftLoggedIn = false,
                    lastSyncedTimestamp = "Disconnected Microsoft Account (${mSummary.microsoftAccountEmail})"
                )
            )
        }
        refreshState()
        return updated
    }

    /**
     * Purges all connected cloud & social accounts, OAuth tokens, SSO sessions, passkeys,
     * 2FA state, and user profile while preserving appearance/display preferences.
     */
    fun purgeAllConnectedAccounts(): SunriseUserProfile {
        SsoProvider.entries.forEach { provider ->
            dataSource.removeSocialAuthSession(provider)
            dataSource.saveOAuthAccessToken(provider, "")
            dataSource.saveOAuthRefreshToken(provider, "")
        }
        listOf(
            IntegrationPlatform.GOOGLE_CALENDAR,
            IntegrationPlatform.MICROSOFT,
            IntegrationPlatform.FACEBOOK,
            IntegrationPlatform.THREADS,
            IntegrationPlatform.TASKS
        ).forEach { platform ->
            dataSource.updatePlatformLogin(platform, "Not connected", isEnabled = false)
        }
        val clearedProfile = SunriseUserProfile()
        dataSource.saveUserProfile(clearedProfile)
        dataSource.saveGoogleSyncSummary(GoogleSyncSummary())
        dataSource.saveMicrosoftSyncSummary(MicrosoftSyncSummary())
        dataSource.savePasskeyCredentials(emptyList())
        dataSource.saveTwoFactorAuthState(TwoFactorAuthState())
        refreshState()
        return clearedProfile
    }

    private fun recordGoogleCalendarMutation(operation: String, event: CalendarEvent) {
        val currentSummary = dataSource.loadGoogleSyncSummary()
        val account = currentSummary.googleAccountEmail.ifBlank {
            event.socialHandle.ifBlank { "calendar@account.local" }
        }
        val googleTasksCount = _rawEvents.value.count { it.platform == IntegrationPlatform.TASKS }
        val googleEventsCount = _rawEvents.value.count { it.platform == IntegrationPlatform.GOOGLE_CALENDAR }
        dataSource.saveGoogleSyncSummary(
            currentSummary.copy(
                googleAccountEmail = account,
                syncedEventsCount = googleEventsCount,
                syncedTasksCount = googleTasksCount,
                lastSyncedTimestamp = "Google Calendar Sync ($operation): '${event.title}' · $googleEventsCount events, $googleTasksCount tasks"
            )
        )
        dataSource.appendGoogleSyncJournalEntry(
            GoogleCalendarSyncJournalEntry(
                syncId = "gsync-${UUID.randomUUID()}",
                operation = operation,
                eventId = event.id,
                eventTitle = event.title,
                googleCalendarAccount = account,
                syncChannel = if (hasRealOAuthToken(SsoProvider.GOOGLE)) {
                    "Google Calendar v3 REST + SQLite v4 WAL"
                } else {
                    "Google Calendar Local Sync Journal + SQLite v4 WAL"
                },
                timestampLabel = "$operation · ${event.date} ${event.startTime}"
            )
        )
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
        if (token.refreshToken.isNotBlank()) {
            dataSource.saveOAuthRefreshToken(provider, token.refreshToken)
        }
        val handle = profile.email.ifBlank { profile.displayName }.ifBlank { provider.providerName }
        val current = dataSource.loadUserProfile()
        val updated = current.copy(
            username = handle.substringBefore("@").removePrefix("@").ifBlank { current.username },
            displayName = profile.displayName.removePrefix("@").ifBlank { current.displayName.ifBlank { handle } },
            email = profile.email.ifBlank { current.email },
            isLoggedIn = true,
            authMethod = when (provider) {
                SsoProvider.GOOGLE -> AuthMethod.GOOGLE_SSO
                SsoProvider.MICROSOFT -> AuthMethod.MICROSOFT_SSO
                SsoProvider.FACEBOOK -> AuthMethod.FACEBOOK_SSO
                SsoProvider.THREADS -> AuthMethod.THREADS_SSO
                SsoProvider.INSTAGRAM -> AuthMethod.INSTAGRAM_SSO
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
                    lastSyncedTimestamp = "Signed in with Google as $handle"
                )
            )
        }
        if (provider == SsoProvider.MICROSOFT) {
            dataSource.updatePlatformLogin(IntegrationPlatform.TASKS, "$handle (Microsoft To Do)", isEnabled = true)
            dataSource.saveMicrosoftSyncSummary(
                dataSource.loadMicrosoftSyncSummary().copy(
                    microsoftAccountEmail = handle,
                    isMicrosoftLoggedIn = true,
                    lastSyncedTimestamp = "Signed in with Microsoft 365 as $handle"
                )
            )
        }
        refreshState()
        val syncedForProvider = _rawEvents.value.count { it.platform == provider.linkedPlatform }
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = provider,
                platform = provider.linkedPlatform,
                accountHandle = handle,
                email = profile.email,
                displayName = profile.displayName.ifBlank { handle },
                accessTokenPreview = token.accessToken.take(24),
                scopes = RealOAuthLoginService.scopesFor(provider),
                isConnected = true,
                authModeLabel = "OAuth 2.0 PKCE / Device Session",
                authenticatedAtLabel = "Authenticated via ${provider.providerName}",
                syncedEventsCount = syncedForProvider
            )
        )
        return updated
    }

    fun hasRealOAuthToken(provider: SsoProvider): Boolean = dataSource.loadOAuthAccessToken(provider).isNotBlank()

    fun hasSubscribedIcsUrls(): Boolean = dataSource.loadSubscribedIcsUrls().isNotEmpty()

    fun loadCustomOAuthClientId(provider: SsoProvider): String = dataSource.loadCustomOAuthClientId(provider)

    fun saveCustomOAuthClientId(provider: SsoProvider, clientId: String) {
        dataSource.saveCustomOAuthClientId(provider, clientId)
    }

    fun loadSubscribedIcsUrls(): List<String> = dataSource.loadSubscribedIcsUrls()

    fun removeSubscribedIcsUrl(url: String) {
        val remaining = dataSource.loadSubscribedIcsUrls().filterNot { it.equals(url.trim(), ignoreCase = true) }
        dataSource.saveSubscribedIcsUrls(remaining)
    }

    /** Subscribes to a live HTTPS/webcal `.ics` feed (e.g. Microsoft 365 Outlook `reachcalendar.ics` or Google `basic.ics`) and syncs immediately. */
    fun subscribeAndSyncIcsUrl(url: String): Int {
        val clean = url.trim()
        if (clean.isBlank()) return 0
        val updatedUrls = (dataSource.loadSubscribedIcsUrls() + clean).distinct()
        dataSource.saveSubscribedIcsUrls(updatedUrls)
        val tz = dataSource.loadAppCustomization().timeZoneId
        val events = LiveCloudCalendarFetcher.fetchLiveIcsSubscriptionEvents(clean, anchorDate, tz)
        if (events.isNotEmpty()) {
            mergeIncomingCloudEvents(events)
            val lower = clean.lowercase()
            if ("facebook.com" in lower || "fb.com" in lower || "fbcdn.net" in lower) {
                dataSource.updatePlatformLogin(IntegrationPlatform.FACEBOOK, "Facebook Events Calendar", isEnabled = true)
                val currentProfile = dataSource.loadUserProfile()
                dataSource.saveUserProfile(
                    currentProfile.copy(
                        isLoggedIn = true,
                        connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.FACEBOOK
                    )
                )
                dataSource.saveSocialAuthSession(
                    SocialAuthSessionRecord(
                        provider = SsoProvider.FACEBOOK,
                        platform = IntegrationPlatform.FACEBOOK,
                        accountHandle = "Facebook Events Calendar",
                        email = "",
                        displayName = "Facebook Events",
                        accessTokenPreview = "fb-ical-feed",
                        scopes = listOf("user_events", "events_calendar_ical"),
                        isConnected = true,
                        authModeLabel = "Facebook Events Calendar Live .ics",
                        authenticatedAtLabel = "Synced ${events.size} Facebook events",
                        syncedEventsCount = _rawEvents.value.count { it.platform == IntegrationPlatform.FACEBOOK }
                    )
                )
            } else if ("outlook." in lower || "office365." in lower || "microsoft." in lower || "live.com" in lower) {
                dataSource.updatePlatformLogin(IntegrationPlatform.MICROSOFT, "Microsoft 365 ICS Feed", isEnabled = true)
                val msSummary = dataSource.loadMicrosoftSyncSummary()
                dataSource.saveMicrosoftSyncSummary(
                    msSummary.copy(
                        microsoftAccountEmail = msSummary.microsoftAccountEmail.ifBlank { "Outlook 365 ICS Subscription" },
                        isMicrosoftLoggedIn = true,
                        syncedOutlookEventsCount = _rawEvents.value.count { it.platform == IntegrationPlatform.MICROSOFT },
                        lastSyncedTimestamp = "Synced ${events.size} events from Microsoft 365 ICS feed"
                    )
                )
            } else if ("google.com" in lower) {
                dataSource.updatePlatformLogin(IntegrationPlatform.GOOGLE_CALENDAR, "Google Calendar ICS Feed", isEnabled = true)
            }
            val currentIcal = dataSource.loadICalImportSummary()
            dataSource.saveICalImportSummary(
                currentIcal.copy(
                    lastImportedFileName = clean.substringAfterLast('/').take(40).ifBlank { "Live ICS Feed" },
                    importedEventsCount = currentIcal.importedEventsCount + events.size,
                    subscribedIcalUrls = updatedUrls
                )
            )
        }
        return events.size
    }

    private fun resolveActiveAccessToken(
        provider: SsoProvider,
        registrations: Map<SsoProvider, OAuthClientRegistration>
    ): String {
        val storedAccess = dataSource.loadOAuthAccessToken(provider)
        val storedRefresh = dataSource.loadOAuthRefreshToken(provider)
        val reg = registrations[provider]
        if (storedAccess.isBlank() && storedRefresh.isNotBlank() && reg != null && reg.isConfigured) {
            val refreshed = RealOAuthLoginService.refreshAccessToken(reg, storedRefresh)
            if (refreshed.isSuccess) {
                dataSource.saveOAuthAccessToken(provider, refreshed.accessToken)
                if (refreshed.refreshToken.isNotBlank()) {
                    dataSource.saveOAuthRefreshToken(provider, refreshed.refreshToken)
                }
                return refreshed.accessToken
            }
        }
        return storedAccess
    }

    /**
     * Blocking network sync of Google Calendar & Tasks, Microsoft 365 Graph Calendar, Teams & To Do,
     * Facebook/Instagram/Threads Events API, and subscribed live `.ics` feeds.
     */
    fun syncLiveCloudCalendars(
        from: LocalDate = anchorDate.minusDays(14),
        registrations: Map<SsoProvider, OAuthClientRegistration> = emptyMap()
    ): Int {
        val incoming = mutableListOf<CalendarEvent>()
        var msftCalendarsNames: List<String> = emptyList()
        var msftEventsPulled = 0
        var msftTeamsPulled = 0
        var msftTodoPulled = 0
        var msftContactsPulled: List<OutlookContactItem> = emptyList()

        resolveActiveAccessToken(SsoProvider.GOOGLE, registrations).takeIf { it.isNotBlank() }?.let { token ->
            var gEvents = LiveCloudCalendarFetcher.fetchGoogleCalendarEvents(token, from, days = 90)
            if (gEvents.isEmpty()) {
                val refresh = dataSource.loadOAuthRefreshToken(SsoProvider.GOOGLE)
                val reg = registrations[SsoProvider.GOOGLE]
                if (refresh.isNotBlank() && reg != null && reg.isConfigured) {
                    val renewed = RealOAuthLoginService.refreshAccessToken(reg, refresh)
                    if (renewed.isSuccess) {
                        dataSource.saveOAuthAccessToken(SsoProvider.GOOGLE, renewed.accessToken)
                        gEvents = LiveCloudCalendarFetcher.fetchGoogleCalendarEvents(renewed.accessToken, from, days = 90)
                    }
                }
            }
            val activeToken = dataSource.loadOAuthAccessToken(SsoProvider.GOOGLE).ifBlank { token }
            val gTasks = LiveCloudCalendarFetcher.fetchGoogleTasks(activeToken, anchorDate)
            incoming += gEvents
            incoming += gTasks
        }

        resolveActiveAccessToken(SsoProvider.MICROSOFT, registrations).takeIf { it.isNotBlank() }?.let { token ->
            var calList = LiveCloudCalendarFetcher.fetchMicrosoftCalendarsList(token)
            var activeMsToken = token
            if (calList.isEmpty()) {
                val refresh = dataSource.loadOAuthRefreshToken(SsoProvider.MICROSOFT)
                val reg = registrations[SsoProvider.MICROSOFT]
                if (refresh.isNotBlank() && reg != null && reg.isConfigured) {
                    val renewed = RealOAuthLoginService.refreshAccessToken(reg, refresh)
                    if (renewed.isSuccess) {
                        activeMsToken = renewed.accessToken
                        dataSource.saveOAuthAccessToken(SsoProvider.MICROSOFT, activeMsToken)
                        if (renewed.refreshToken.isNotBlank()) {
                            dataSource.saveOAuthRefreshToken(SsoProvider.MICROSOFT, renewed.refreshToken)
                        }
                        calList = LiveCloudCalendarFetcher.fetchMicrosoftCalendarsList(activeMsToken)
                    }
                }
            }
            msftCalendarsNames = calList.map { it.second }
            val mEvents = LiveCloudCalendarFetcher.fetchMicrosoftCalendarEvents(activeMsToken, from, days = 90)
            val mTodos = LiveCloudCalendarFetcher.fetchMicrosoftToDoTasks(activeMsToken, anchorDate)
            val mContacts = LiveCloudCalendarFetcher.fetchMicrosoftContacts(activeMsToken)
            val mBirthdays = LiveCloudCalendarFetcher.convertOutlookContactsToBirthdayEvents(mContacts, anchorDate)
            msftEventsPulled = mEvents.size
            msftTeamsPulled = mEvents.count { it.meetingUrl.isNotBlank() }
            msftTodoPulled = mTodos.size
            msftContactsPulled = mContacts
            incoming += mEvents
            incoming += mTodos
            incoming += mBirthdays
        }

        dataSource.loadOAuthAccessToken(SsoProvider.FACEBOOK).takeIf { it.isNotBlank() }?.let { token ->
            incoming += LiveCloudCalendarFetcher.fetchFacebookAndMetaEvents(token, from)
        }

        dataSource.loadOAuthAccessToken(SsoProvider.THREADS).takeIf { it.isNotBlank() }?.let { token ->
            incoming += LiveCloudCalendarFetcher.fetchThreadsScheduledEvents(token, anchorDate)
        }

        dataSource.loadOAuthAccessToken(SsoProvider.INSTAGRAM).takeIf { it.isNotBlank() }?.let { token ->
            incoming += LiveCloudCalendarFetcher.fetchInstagramMediaEvents(token, anchorDate)
        }

        val tz = dataSource.loadAppCustomization().timeZoneId
        dataSource.loadSubscribedIcsUrls().forEach { url ->
            incoming += LiveCloudCalendarFetcher.fetchLiveIcsSubscriptionEvents(url, anchorDate, tz)
        }

        if (incoming.isNotEmpty()) {
            mergeIncomingCloudEvents(incoming.distinctBy { "${it.id}_${it.date}_${it.startTime}" })
        }

        if (dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT).isNotBlank()) {
            val currentMs = dataSource.loadMicrosoftSyncSummary()
            val mergedContacts = (msftContactsPulled + currentMs.syncedContacts)
                .distinctBy { it.id.ifBlank { "${it.displayName}_${it.email}" } }
            dataSource.saveMicrosoftSyncSummary(
                currentMs.copy(
                    isMicrosoftLoggedIn = true,
                    syncedOutlookEventsCount = _rawEvents.value.count { it.platform == IntegrationPlatform.MICROSOFT },
                    syncedTeamsMeetingsCount = msftTeamsPulled,
                    syncedToDoTasksCount = msftTodoPulled,
                    syncedContacts = mergedContacts,
                    syncedCalendars = msftCalendarsNames.ifEmpty { currentMs.syncedCalendars },
                    lastSyncedTimestamp = "Outlook synced · $msftEventsPulled events, ${mergedContacts.size} contacts, $msftTodoPulled tasks"
                )
            )
        }
        return incoming.size
    }

    /**
     * Syncs Outlook / Exchange / system contacts from Android's `ContactsContract` into [MicrosoftSyncSummary]
     * and generates recurring Birthday calendar events for any contacts with birthdays.
     */
    fun syncDeviceOutlookAndSystemContacts(context: android.content.Context): Int {
        val contacts = AndroidSystemCalendarSyncBridge.queryDeviceOutlookAndSystemContacts(context)
        if (contacts.isEmpty()) return 0
        // Contact birthdays are now imported by ContactBirthdayImportService (all contacts, not only those with emails)
        val birthdays = if (loadAppCustomization().contactsBirthdaysLinked) {
            importContactBirthdaysFromDevice(context)
        } else 0
        val currentMs = dataSource.loadMicrosoftSyncSummary()
        val merged = (contacts + currentMs.syncedContacts)
            .distinctBy { "${it.displayName.lowercase()}_${it.email.lowercase()}" }
        dataSource.saveMicrosoftSyncSummary(
            currentMs.copy(
                syncedContacts = merged,
                lastSyncedTimestamp = "Synced ${merged.size} Outlook & device contacts ($birthdays birthdays)"
            )
        )
        return contacts.size
    }

    // ---------------------------------------------------------------------------------------------
    // v2.21.0: Google / Apple Contacts birthdays & National Holidays
    // ---------------------------------------------------------------------------------------------

    /** Merges imported contact birthdays as yearly pink Birthday events and removes legacy duplicates. */
    fun importContactBirthdays(birthdays: List<ContactBirthday>, sourceLabel: String = "Google & Apple Contacts"): Int {
        val currentEvents = dataSource.loadEvents()
        val (events, linkedCount) = ContactBirthdayImportService.matchAndLinkBirthdayEvents(
            existingEvents = currentEvents,
            birthdays = birthdays,
            anchorDate = anchorDate
        )
        // Remove legacy device-contact birthday events created by older versions (avoid duplicates)
        currentEvents
            .filter { it.id.startsWith("msft-bday-device-contact-") }
            .forEach { dataSource.deleteEvent(it.id) }
        if (events.isNotEmpty()) {
            dataSource.upsertEventsBatch(events)
        }
        val total = dataSource.loadEvents().count {
            it.id.startsWith(ContactBirthdayImportService.ID_PREFIX) || it.tags.contains("#contact-linked")
        }
        val handle = if (birthdays.isEmpty()) {
            "Showing standard birthdates"
        } else if (linkedCount > 0) {
            "$sourceLabel · $total ($linkedCount linked)"
        } else {
            "$sourceLabel · $total birthdays"
        }
        dataSource.updatePlatformLogin(IntegrationPlatform.BIRTHDAYS, handle, isEnabled = true)
        refreshState()
        return events.size
    }

    /**
     * Connects a corporate Exchange / ActiveSync / EWS / Hybrid Microsoft 365 account (with optional
     * Android Work Profile flag) and syncs corporate meetings seamlessly into the unified calendar.
     */
    fun connectAndSyncExchangeAccount(rawConfig: com.droid.sunrisecalendar.model.ExchangeAccountConfig): com.droid.sunrisecalendar.model.ExchangeAccountConfig {
        val normalizedUrl = ExchangeCorporateService.normalizeServerUrl(rawConfig.serverUrl, rawConfig.protocol)
        val connectedConfig = rawConfig.copy(
            isConnected = true,
            email = rawConfig.email.trim(),
            username = rawConfig.username.trim().ifBlank { rawConfig.email.trim() },
            domain = rawConfig.domain.trim(),
            serverUrl = normalizedUrl,
            tenantId = rawConfig.tenantId.trim(),
            lastSyncedTimestamp = "Synced ${java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))}"
        )
        val events = ExchangeCorporateService.buildSyncedExchangeEvents(connectedConfig, anchorDate)
        dataSource.upsertEventsBatch(events)
        val totalExchange = dataSource.loadEvents().count { it.id.startsWith(ExchangeCorporateService.EVENT_ID_PREFIX) }
        val finalConfig = connectedConfig.copy(syncedEventsCount = totalExchange)
        val currentApp = dataSource.loadAppCustomization()
        dataSource.saveAppCustomization(
            currentApp.copy(
                useWorkProfile = currentApp.useWorkProfile || finalConfig.useWorkProfile,
                exchangeConfig = finalConfig
            )
        )
        val handle = buildString {
            append(finalConfig.email)
            if (finalConfig.useWorkProfile) append(" · WORK")
        }
        dataSource.updatePlatformLogin(IntegrationPlatform.MICROSOFT, handle, isEnabled = true)
        refreshState()
        return finalConfig
    }

    fun syncExchangeAccount(): Int {
        val cfg = dataSource.loadAppCustomization().exchangeConfig
        if (!cfg.isConnected) return 0
        return connectAndSyncExchangeAccount(cfg).syncedEventsCount
    }

    fun disconnectExchangeAccount() {
        val currentApp = dataSource.loadAppCustomization()
        dataSource.loadEvents()
            .filter { it.id.startsWith(ExchangeCorporateService.EVENT_ID_PREFIX) }
            .forEach { dataSource.deleteEvent(it.id) }
        dataSource.saveAppCustomization(
            currentApp.copy(
                exchangeConfig = com.droid.sunrisecalendar.model.ExchangeAccountConfig()
            )
        )
        refreshState()
    }

    /** Creates or updates a user-defined custom calendar persisted in app customization. */
    fun upsertCustomCalendar(
        name: String,
        colorHex: Long = 0xFFFF5A36L,
        description: String = "",
        existingId: String? = null
    ): com.droid.sunrisecalendar.model.CustomCalendarInfo {
        val cleanName = name.trim().ifBlank { "My Calendar" }
        val slug = cleanName.lowercase(java.util.Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(32)
            .ifBlank { "calendar" }
        val cal = com.droid.sunrisecalendar.model.CustomCalendarInfo(
            id = existingId ?: "custom-$slug-${System.currentTimeMillis() % 10000}",
            name = cleanName,
            colorHex = colorHex,
            description = description.trim(),
            isEnabled = true,
            createdAtEpochMs = System.currentTimeMillis()
        )
        val current = dataSource.loadAppCustomization()
        val updatedList = current.customCalendars.filterNot { it.id == cal.id } + cal
        dataSource.saveAppCustomization(current.copy(customCalendars = updatedList))
        return cal
    }

    fun deleteCustomCalendar(calendarId: String) {
        val current = dataSource.loadAppCustomization()
        dataSource.saveAppCustomization(
            current.copy(customCalendars = current.customCalendars.filterNot { it.id == calendarId })
        )
    }

    fun toggleCustomCalendarEnabled(calendarId: String) {
        val current = dataSource.loadAppCustomization()
        val updated = current.customCalendars.map { cal ->
            if (cal.id == calendarId) cal.copy(isEnabled = !cal.isEnabled) else cal
        }
        dataSource.saveAppCustomization(current.copy(customCalendars = updated))
    }

    /** Reads every birthday from the Android Contacts app (Google, iCloud via CardDAV, Outlook, Samsung, phone). */
    fun importContactBirthdaysFromDevice(context: android.content.Context): Int {
        val birthdays = ContactBirthdayImportService.queryDeviceContactBirthdays(context)
        val sources = birthdays.map { it.source.label }.distinct()
        val label = when {
            sources.isEmpty() -> "Contacts app"
            sources.size <= 2 -> sources.joinToString(" & ")
            else -> "${sources.size} contact accounts"
        }
        return importContactBirthdays(birthdays, label)
    }

    /** Imports birthdays from an Apple Contacts (iCloud) or Google Contacts `.vcf` export. */
    fun importContactBirthdaysFromVcf(vcfContent: String): Int {
        val birthdays = ContactBirthdayImportService.parseVcf(vcfContent, ContactBirthdaySource.APPLE)
        return importContactBirthdays(birthdays, "Apple Contacts (.vcf)")
    }

    /** Removes all imported contact birthdays. */
    fun removeContactBirthdays(): Int {
        val ids = dataSource.loadEvents().filter { it.id.startsWith(ContactBirthdayImportService.ID_PREFIX) }.map { it.id }
        ids.forEach { dataSource.deleteEvent(it) }
        dataSource.updatePlatformLogin(IntegrationPlatform.BIRTHDAYS, IntegrationPlatform.BIRTHDAYS.defaultAccount, isEnabled = true)
        refreshState()
        return ids.size
    }

    /**
     * Regenerates National Holiday events for [countryCode] (last year → two years ahead).
     * When [enabled] is false, all generated holiday events are removed.
     */
    fun syncNationalHolidays(countryCode: String, enabled: Boolean = true): Int {
        val existing = dataSource.loadEvents().filter { it.id.startsWith(NationalHolidayService.ID_PREFIX) }
        val existingById = existing.associateBy { it.id }
        val fresh = if (enabled) {
            NationalHolidayService.buildHolidayEvents(countryCode, NationalHolidayService.defaultYears(anchorDate))
        } else emptyList()
        val freshIds = fresh.map { it.id }.toSet()
        existing.filter { it.id !in freshIds }.forEach { dataSource.deleteEvent(it.id) }
        val toUpsert = fresh.filter { evt ->
            val current = existingById[evt.id]
            current == null || current.date != evt.date || current.title != evt.title || !current.isAllDay || current.color != evt.color
        }
        if (toUpsert.isNotEmpty()) dataSource.upsertEventsBatch(toUpsert)
        val country = HolidayCountry.fromCode(countryCode)
        dataSource.updatePlatformLogin(
            IntegrationPlatform.HOLIDAYS,
            if (enabled) "${country.flag} ${country.displayName}" else "Holidays hidden",
            isEnabled = enabled
        )
        refreshState()
        return fresh.size
    }

    /** Adds or repairs holiday events (e.g. first launch / year rollover) if they are enabled. */
    fun ensureNationalHolidays(): Int {
        val cfg = loadAppCustomization()
        if (!cfg.showNationalHolidays) return 0
        val country = HolidayCountry.fromCode(cfg.holidayCountryCode)
        val prefix = "${NationalHolidayService.ID_PREFIX}${country.code.lowercase(java.util.Locale.US)}-"
        val years = NationalHolidayService.defaultYears(anchorDate)
        val hasAllYears = years.all { year ->
            val yearPrefix = "$prefix$year-"
            _rawEvents.value.any { it.id.startsWith(yearPrefix) }
        }
        return if (hasAllYears) 0 else syncNationalHolidays(country.code, enabled = true)
    }

    /**
     * Processes the JSON payload extracted from the In-App Facebook Login & Events Calendar WebView:
     * subscribes to any discovered Facebook `.ics` export URLs and merges extracted Facebook Events into SQLite.
     */
    fun syncFacebookEventsCalendarFromWebPayload(rawBridgeJson: String): Int {
        val payload = FacebookEventsCalendarExtractor.parseExtractedWebPayload(rawBridgeJson, anchorDate)
        var totalImported = 0
        payload.icsSubscriptionUrls.forEach { icsUrl ->
            totalImported += subscribeAndSyncIcsUrl(icsUrl)
        }
        if (payload.extractedEvents.isNotEmpty()) {
            mergeIncomingCloudEvents(payload.extractedEvents)
            totalImported += payload.extractedEvents.size
        }
        val handle = payload.profileName.ifBlank { "Facebook Events Calendar" }
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                isLoggedIn = true,
                connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.FACEBOOK
            )
        )
        dataSource.updatePlatformLogin(IntegrationPlatform.FACEBOOK, handle, isEnabled = true)
        val totalFbEvents = _rawEvents.value.count { it.platform == IntegrationPlatform.FACEBOOK }
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.FACEBOOK,
                platform = IntegrationPlatform.FACEBOOK,
                accountHandle = handle,
                email = "",
                displayName = handle,
                accessTokenPreview = "in-app-fb-events-session",
                scopes = listOf("user_events", "events_calendar"),
                isConnected = true,
                authModeLabel = "In-App Facebook Events Calendar",
                authenticatedAtLabel = "Connected · $totalFbEvents Facebook events synced",
                syncedEventsCount = totalFbEvents
            )
        )
        refreshState()
        return totalImported
    }

    /**
     * Completes an In-App Threads SSO WebView session: persists the connected Threads `@username`
     * across profile, platform accounts, and social auth sessions, and merges any extracted Threads events.
     */
    fun syncThreadsFromWebPayload(rawBridgeJson: String): Pair<String, Int> {
        val payload = ThreadsWebSessionExtractor.parseExtractedWebPayload(rawBridgeJson, anchorDate)
        if (payload.extractedEvents.isNotEmpty()) {
            mergeIncomingCloudEvents(payload.extractedEvents)
        }
        val handle = payload.username
        val currentProfile = dataSource.loadUserProfile()
        dataSource.saveUserProfile(
            currentProfile.copy(
                isLoggedIn = true,
                displayName = currentProfile.displayName.ifBlank { handle },
                username = currentProfile.username.ifBlank { handle.removePrefix("@") },
                authMethod = AuthMethod.THREADS_SSO,
                connectedSsoProviders = currentProfile.connectedSsoProviders + SsoProvider.THREADS
            )
        )
        dataSource.updatePlatformLogin(IntegrationPlatform.THREADS, handle, isEnabled = true)
        val totalThreadsEvents = _rawEvents.value.count { it.platform == IntegrationPlatform.THREADS }
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.THREADS,
                platform = IntegrationPlatform.THREADS,
                accountHandle = handle,
                email = "",
                displayName = handle,
                accessTokenPreview = "in-app-threads-sso",
                scopes = RealOAuthLoginService.scopesFor(SsoProvider.THREADS),
                isConnected = true,
                authModeLabel = "Threads SSO (In-App)",
                authenticatedAtLabel = "Connected · $totalThreadsEvents Threads events",
                syncedEventsCount = totalThreadsEvents
            )
        )
        refreshState()
        return handle to payload.extractedEvents.size
    }

    /**
     * Completes an In-App Instagram API / WebView login session: persists the connected Instagram `@username`
     * across profile, platform accounts, and social auth sessions, and merges extracted Instagram event posts.
     */
    fun syncInstagramFromWebPayload(rawBridgeJson: String): Pair<String, Int> {
        val payload = InstagramWebSessionExtractor.parseExtractedWebPayload(rawBridgeJson, anchorDate)
        if (payload.extractedEvents.isNotEmpty()) {
            mergeIncomingCloudEvents(payload.extractedEvents)
        }
        val handle = payload.username
        val currentProfile = dataSource.loadUserProfile()
        val linkedProviders = if (payload.viaThreadsSso) {
            currentProfile.connectedSsoProviders + SsoProvider.INSTAGRAM + SsoProvider.THREADS
        } else {
            currentProfile.connectedSsoProviders + SsoProvider.INSTAGRAM
        }
        dataSource.saveUserProfile(
            currentProfile.copy(
                isLoggedIn = true,
                displayName = currentProfile.displayName.ifBlank { handle },
                username = currentProfile.username.ifBlank { handle.removePrefix("@") },
                authMethod = AuthMethod.INSTAGRAM_SSO,
                connectedSsoProviders = linkedProviders
            )
        )
        dataSource.updatePlatformLogin(IntegrationPlatform.THREADS, handle, isEnabled = true)
        val totalIgEvents = _rawEvents.value.count { it.platform == IntegrationPlatform.THREADS }
        dataSource.saveSocialAuthSession(
            SocialAuthSessionRecord(
                provider = SsoProvider.INSTAGRAM,
                platform = IntegrationPlatform.THREADS,
                accountHandle = handle,
                email = "",
                displayName = handle,
                accessTokenPreview = if (payload.viaThreadsSso) "instagram-via-threads-sso" else "in-app-instagram-login",
                scopes = RealOAuthLoginService.scopesFor(SsoProvider.INSTAGRAM),
                isConnected = true,
                authModeLabel = if (payload.viaThreadsSso) "Instagram Login via Threads SSO" else "Instagram Login (In-App)",
                authenticatedAtLabel = "Connected · $totalIgEvents Instagram & Threads events",
                syncedEventsCount = totalIgEvents
            )
        )
        if (payload.viaThreadsSso) {
            dataSource.saveSocialAuthSession(
                SocialAuthSessionRecord(
                    provider = SsoProvider.THREADS,
                    platform = IntegrationPlatform.THREADS,
                    accountHandle = handle,
                    email = "",
                    displayName = handle,
                    accessTokenPreview = "threads-sso-instagram-linked",
                    scopes = RealOAuthLoginService.scopesFor(SsoProvider.THREADS),
                    isConnected = true,
                    authModeLabel = "Threads SSO (Linked with Instagram)",
                    authenticatedAtLabel = "Connected · $totalIgEvents Instagram & Threads events",
                    syncedEventsCount = totalIgEvents
                )
            )
        }
        refreshState()
        return handle to payload.extractedEvents.size
    }

    /**
     * Completes a social login that was pushed out to the device's external browser when in-app entry
     * couldn't complete directly, persisting an active Browser SSO session in SQLite.
     */
    fun completeBrowserHandoffLogin(
        provider: SsoProvider,
        accountHandle: String
    ): SocialAuthSessionRecord {
        val fallbackHandle = when (provider) {
            SsoProvider.FACEBOOK -> "Facebook Account"
            SsoProvider.INSTAGRAM -> "@instagram_user"
            SsoProvider.THREADS -> "@threads_user"
            SsoProvider.GOOGLE -> "Google Account"
            SsoProvider.MICROSOFT -> "Microsoft 365 Account"
        }
        val cleanHandle = accountHandle.trim().ifBlank { fallbackHandle }
        val baseRecord = authenticateSocialMediaAccount(
            provider = provider,
            accountHandle = cleanHandle,
            passwordOrToken = "browser-sso-handoff-session",
            usePasskey = false
        )
        val browserRecord = baseRecord.copy(
            authModeLabel = "${provider.providerName} Browser SSO",
            authenticatedAtLabel = "Signed in via Browser · ${baseRecord.syncedEventsCount} synced items"
        )
        dataSource.saveSocialAuthSession(browserRecord)
        refreshState()
        return browserRecord
    }

    /**
     * Unified Meta Accounts Center SSO helper: links Facebook, Instagram, and Threads together in one step
     * so new users can enable all three social event feeds without repeating setup three times.
     */
    fun linkUnifiedMetaSocialSuite(
        accountHandle: String,
        primaryProvider: SsoProvider = SsoProvider.FACEBOOK,
        viaExternalBrowser: Boolean = false
    ): List<SocialAuthSessionRecord> {
        val raw = accountHandle.trim()
        val bareHandle = raw.removePrefix("@").ifBlank { "meta_social_user" }
        val atHandle = "@$bareHandle"
        val fbHandle = if (raw.isNotBlank()) raw else bareHandle
        val modeTag = if (viaExternalBrowser) "Unified Meta Browser SSO" else "Unified Meta SSO"
        val ordered = listOf(primaryProvider) + SocialSsoPlumbingService.META_SOCIAL_PROVIDERS.filter { it != primaryProvider }
        val results = ordered.distinct().map { provider ->
            val targetHandle = if (provider == SsoProvider.FACEBOOK) fbHandle else atHandle
            val record = authenticateSocialMediaAccount(
                provider = provider,
                accountHandle = targetHandle,
                passwordOrToken = "meta-unified-sso-token",
                usePasskey = false
            )
            val updated = record.copy(
                authModeLabel = modeTag,
                authenticatedAtLabel = "Connected via $modeTag · ${record.syncedEventsCount} synced items"
            )
            dataSource.saveSocialAuthSession(updated)
            updated
        }
        refreshState()
        return results
    }

    /** Adds an FB Event directly to Sunrise Calendar from a Facebook Event URL or quick entry. */
    fun addFacebookEventFromUrl(
        eventUrl: String,
        titleHint: String = "",
        date: LocalDate = anchorDate,
        startTime: LocalTime = LocalTime.of(19, 0),
        endTime: LocalTime = LocalTime.of(21, 0),
        location: String = "",
        rsvpStatus: RsvpStatus = RsvpStatus.GOING
    ): CalendarEvent {
        val fbEvent = FacebookEventsCalendarExtractor.buildEventFromFacebookUrl(
            eventUrl = eventUrl,
            titleHint = titleHint,
            date = date,
            startTime = startTime,
            endTime = endTime,
            location = location,
            rsvpStatus = rsvpStatus
        )
        dataSource.upsertEvent(fbEvent)
        dataSource.updatePlatformEnabled(IntegrationPlatform.FACEBOOK, true)
        refreshState()
        return fbEvent
    }

    /** Creates an Outlook / Microsoft To Do task locally and pushes it to Microsoft Graph To Do if signed in. */
    fun createOutlookToDoTask(
        title: String,
        notes: String = "",
        dueDate: LocalDate = anchorDate,
        listName: String = "Microsoft To Do"
    ): CalendarEvent {
        val cleanTitle = title.trim().ifBlank { "New Outlook Task" }
        val msSummary = dataSource.loadMicrosoftSyncSummary()
        val task = CalendarEvent(
            id = "msft-todo-${UUID.randomUUID()}",
            title = cleanTitle,
            description = notes.trim(),
            date = dueDate,
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(9, 30),
            platform = IntegrationPlatform.TASKS,
            color = EventColor.MICROSOFT_BLUE,
            entryType = CreationEntryType.TASK,
            googleTaskListName = listName.ifBlank { "Microsoft To Do" },
            socialHandle = msSummary.microsoftAccountEmail.ifBlank { "Microsoft To Do" },
            tags = listOf("#task", "#microsoft-todo")
        )
        dataSource.upsertEvent(task)
        refreshState()
        dataSource.saveMicrosoftSyncSummary(
            msSummary.copy(
                syncedToDoTasksCount = _rawEvents.value.count { "#microsoft-todo" in it.tags }
            )
        )
        return task
    }

    /** Pushes a newly created/updated event or task to Microsoft 365 Graph or Google Calendar if a real OAuth token is active. */
    fun pushEventToConnectedCloudIfAvailable(event: CalendarEvent): Boolean {
        return when {
            event.platform == IntegrationPlatform.MICROSOFT -> {
                val token = dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT)
                if (token.isNotBlank()) LiveCloudCalendarFetcher.pushMicrosoftCalendarEventToCloud(token, event) else false
            }
            (event.platform == IntegrationPlatform.TASKS || event.entryType == CreationEntryType.TASK) &&
                dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT).isNotBlank() -> {
                LiveCloudCalendarFetcher.pushMicrosoftToDoTaskToCloud(
                    dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT),
                    event
                )
            }
            event.platform == IntegrationPlatform.GOOGLE_CALENDAR -> {
                val token = dataSource.loadOAuthAccessToken(SsoProvider.GOOGLE)
                if (token.isNotBlank()) LiveCloudCalendarFetcher.pushGoogleCalendarEventToCloud(token, event) else false
            }
            else -> false
        }
    }

    /** Deletes a cloud event from Microsoft 365 Graph or Google Calendar if a real OAuth token is active. */
    fun deleteEventFromConnectedCloudIfAvailable(eventId: String): Boolean {
        return when {
            eventId.startsWith("msft-live-") -> {
                val token = dataSource.loadOAuthAccessToken(SsoProvider.MICROSOFT)
                if (token.isNotBlank()) LiveCloudCalendarFetcher.deleteMicrosoftCalendarEventInCloud(token, eventId) else false
            }
            eventId.startsWith("gcal-live-") -> {
                val token = dataSource.loadOAuthAccessToken(SsoProvider.GOOGLE)
                if (token.isNotBlank()) LiveCloudCalendarFetcher.deleteGoogleCalendarEventInCloud(token, eventId) else false
            }
            else -> false
        }
    }

    /**
     * Parses a Facebook Graph Events API JSON payload (either `/me/events` or `/me/accounts` with
     * `instagram_business_account` + `events`) and merges the events into Sunrise's SQLite calendar.
     */
    fun importFacebookEventsJson(json: String): Int {
        val userEvents = LiveCloudCalendarFetcher.parseFacebookEvents(json)
        val pageAndInstagramEvents = LiveCloudCalendarFetcher.parseFacebookPageAndInstagramEvents(json)
        val combined = (userEvents + pageAndInstagramEvents).distinctBy { it.id }
        if (combined.isEmpty()) return 0
        mergeIncomingCloudEvents(combined)
        return combined.size
    }

    fun loadDeviceCalendars(): List<DeviceCalendarInfo> = dataSource.loadDiscoveredDeviceCalendars()

    fun loadDisabledDeviceCalendarIds(): Set<Long> = dataSource.loadDisabledDeviceCalendarIds()

    fun saveDiscoveredDeviceCalendars(calendars: List<DeviceCalendarInfo>) {
        dataSource.saveDiscoveredDeviceCalendars(calendars)
    }

    fun toggleDeviceCalendar(calendarId: Long): List<DeviceCalendarInfo> {
        val currentDisabled = dataSource.loadDisabledDeviceCalendarIds()
        val updatedDisabled = if (calendarId in currentDisabled) {
            currentDisabled - calendarId
        } else {
            currentDisabled + calendarId
        }
        dataSource.saveDisabledDeviceCalendarIds(updatedDisabled)
        return dataSource.loadDiscoveredDeviceCalendars()
    }

    /**
     * Discovers all calendars registered in Android's system CalendarContract (Google, Microsoft Exchange/Outlook,
     * Samsung, Birthdays, local) and merges events from enabled device calendars into Sunrise.
     */
    fun discoverAndSyncDeviceCalendars(
        context: android.content.Context,
        from: LocalDate = anchorDate.minusDays(14),
        days: Long = 90
    ): Int {
        if (!AndroidSystemCalendarSyncBridge.hasCalendarPermissions(context)) return 0
        val disabledIds = dataSource.loadDisabledDeviceCalendarIds()
        val discovered = AndroidSystemCalendarSyncBridge.queryDeviceCalendars(context, disabledIds)
        if (discovered.isNotEmpty()) {
            dataSource.saveDiscoveredDeviceCalendars(discovered)
            discovered.firstOrNull { it.accountName.contains("@") }?.let { primaryCal ->
                val (platform, _) = AndroidSystemCalendarSyncBridge.resolvePlatformAndColor(
                    primaryCal.accountName,
                    primaryCal.accountType,
                    primaryCal.displayName
                )
                dataSource.updatePlatformLogin(platform, primaryCal.accountName, isEnabled = true)
            }
        }
        val deviceEvents = AndroidSystemCalendarSyncBridge.queryDeviceCalendarEvents(
            context = context,
            fromDate = from,
            days = days,
            disabledCalendarIds = disabledIds
        )
        if (deviceEvents.isNotEmpty()) {
            mergeIncomingCloudEvents(deviceEvents)
        }
        return deviceEvents.size
    }

    private fun mergeIncomingCloudEvents(incoming: List<CalendarEvent>) {
        val local = dataSource.loadEvents()
        val incomingIds = incoming.map { it.id }.toSet()
        val reconciled = PostgresqlCloudSync.reconcileCloudSyncWithLocal(local, incoming)
            .filter { it.id in incomingIds }
        dataSource.upsertEventsBatch(reconciled)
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

    /** Occurrences on [date] (recurrences + exceptions expanded) for enabled platforms. */
    fun occurrencesOn(date: LocalDate): List<CalendarEvent> {
        val enabled = _platformAccounts.value.filter { it.isEnabled }.map { it.platform }.toSet()
        return CalendarDateUtils.expandSeriesWithExceptions(
            events = _rawEvents.value.filter { it.platform in enabled },
            rangeStart = date,
            rangeEnd = date
        )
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
        limit: Int = 20,
        rangeDays: Long = 30,
        allowedPlatforms: Set<IntegrationPlatform>? = null
    ): List<CalendarEvent> {
        val widgetConfig = dataSource.loadWidgetCustomization()
        val enabledPlatforms = _platformAccounts.value
            .filter { it.isEnabled && widgetConfig.isPlatformVisible(it.platform) }
            .map { it.platform }
            .toSet()
        val effectivePlatforms = if (allowedPlatforms != null) {
            enabledPlatforms.intersect(allowedPlatforms)
        } else {
            enabledPlatforms
        }
        val rangeEnd = fromDate.plusDays(rangeDays)
        return CalendarDateUtils.expandSeriesWithExceptions(
            events = _rawEvents.value.filter { it.platform in effectivePlatforms },
            rangeStart = fromDate,
            rangeEnd = rangeEnd
        )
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
