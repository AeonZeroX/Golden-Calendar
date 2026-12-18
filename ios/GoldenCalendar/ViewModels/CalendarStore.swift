import Foundation
import SwiftUI
import WidgetKit

@MainActor
final class CalendarStore: ObservableObject {
    @Published var selectedDate: Date = Date()
    @Published var dateNavigationNonce: Int = 0
    @Published var viewMode: CalendarViewMode = .agenda
    @Published var searchQuery: String = ""
    @Published var events: [GoldenEvent] = []
    @Published var enabledPlatforms: Set<GoldenPlatform> = Set(GoldenPlatform.allCases)
    @Published var weather: DailyWeather = .placeholder
    @Published var dailyForecastByIsoDate: [String: DailyWeather] = [:]
    @Published var weatherLocationName: String = "San Francisco, CA"
    @Published var weatherZipCode: String = ""
    @Published var weatherLatitude: Double = 37.7749
    @Published var weatherLongitude: Double = -122.4194
    @Published var syncDayToDayCalendarWeather: Bool = true
    @Published var useCelsius: Bool = false
    @Published var themeMode: AppThemeMode = .system
    @Published var uiScaleFactor: Double = 1.0
    @Published var layoutOverride: AppleLayoutOverride = .autoDetect
    @Published var foldableThirdPanelDock: AppleFoldableThirdPanelDock = .bottomDock
    @Published var watchSyncEnabled: Bool = true
    @Published var watchShowWeatherOnComplication: Bool = true
    @Published var watchHapticReminders: Bool = true
    @Published var watchQuickActionsEnabled: Bool = true
    @Published var watchComplicationStyle: WatchComplicationStyle = .weatherAndNext

    @Published var userProfile: UserProfileData = UserProfileData()
    @Published var googleEmail: String = ""
    @Published var microsoftEmail: String = ""
    @Published var appleEmail: String = ""
    @Published var facebookHandle: String = ""
    @Published var instagramHandle: String = ""
    @Published var threadsHandle: String = ""

    @Published var passkeys: [StoredPasskey] = []
    @Published var statusBanner: String = "Ready · Sync Apple iCloud, Google, Outlook & Social Events"

    let watchBridge = WatchCompanionBridge()
    private let eventKit = EventKitSyncService()
    private let passkeyService = ApplePasskeyService()
    private let defaults = UserDefaults.standard
    private let eventsStorageKey = "golden_calendar_ios_events_v1"

    init() {
        loadPersisted()
        if events.isEmpty {
            events = Self.starterEvents()
        }
        watchBridge.onReceiveAction = { [weak self] action in
            guard let self else { return }
            let summary = self.applyWatchAction(action)
            self.statusBanner = summary
        }
        publishWidgetSnapshot()
    }

    var primaryAccountDisplay: PrimaryAccountDisplay {
        let profileEmail = userProfile.email.trimmingCharacters(in: .whitespacesAndNewlines)
        let effectiveGoogle = googleEmail.isEmpty && profileEmail.lowercased().hasSuffix("@gmail.com")
            ? profileEmail
            : googleEmail
        let resolved = PrimaryAccountDisplay.resolve(
            googleEmail: effectiveGoogle,
            microsoftEmail: microsoftEmail,
            appleEmail: appleEmail
        )
        if resolved.hasAccount { return resolved }
        if !profileEmail.isEmpty && profileEmail.contains("@") {
            return PrimaryAccountDisplay(
                email: profileEmail,
                providerBadge: "Primary Email",
                isGoogleGmail: false,
                hasAccount: true
            )
        }
        return resolved
    }

    var selectedDateWeather: DailyWeather {
        weather(for: selectedDate)
    }

    func weather(for date: Date, referenceToday: Date = Date()) -> DailyWeather {
        guard LiveWeatherService.isWithinSevenDayWindow(date, referenceToday: referenceToday) else {
            return DailyWeather.beyondHorizon(
                for: date,
                referenceToday: referenceToday,
                locationName: weather.locationName
            )
        }
        let key = LiveWeatherService.isoDayKey(for: date)
        if let exact = dailyForecastByIsoDate[key] {
            return exact
        }
        return weather
    }

    var filteredEvents: [GoldenEvent] {
        let query = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return events
            .filter { enabledPlatforms.contains($0.platform) }
            .filter { evt in
                guard !query.isEmpty else { return true }
                return evt.title.lowercased().contains(query) ||
                    evt.notes.lowercased().contains(query) ||
                    evt.location.lowercased().contains(query) ||
                    evt.tags.contains { $0.lowercased().contains(query) } ||
                    evt.platform.displayName.lowercased().contains(query)
            }
            .sorted { $0.startDate < $1.startDate }
    }

    func jumpToToday() {
        selectedDate = Date()
        dateNavigationNonce += 1
        statusBanner = "Jumped to Today across Mini Calendar & Schedule"
    }

    func selectDate(_ date: Date) {
        selectedDate = date
        dateNavigationNonce += 1
    }

    func updateUserProfile(_ updated: UserProfileData) {
        userProfile = updated
        if updated.email.lowercased().hasSuffix("@gmail.com") && googleEmail.isEmpty {
            googleEmail = updated.email
        }
        persist()
        statusBanner = "Saved profile\(updated.displayName.isEmpty ? "" : " for \(updated.displayName)") ✓"
    }

    func saveEvent(_ event: GoldenEvent, alsoSaveToAppleCalendar: Bool = false) {
        if let idx = events.firstIndex(where: { $0.id == event.id }) {
            events[idx] = event
        } else {
            events.append(event)
        }
        persist()
        publishWidgetSnapshot()
        statusBanner = "Saved \"\(event.title)\""
        if alsoSaveToAppleCalendar {
            Task {
                let ok = await eventKit.saveEventToAppleCalendar(event)
                if ok { statusBanner = "Saved \"\(event.title)\" to Apple Calendar ✓" }
            }
        }
    }

    func deleteEvent(_ event: GoldenEvent) {
        events.removeAll { $0.id == event.id }
        persist()
        publishWidgetSnapshot()
        statusBanner = "Deleted \"\(event.title)\""
    }

    func toggleTaskCompleted(_ event: GoldenEvent) {
        guard let idx = events.firstIndex(where: { $0.id == event.id }) else { return }
        events[idx].isCompleted.toggle()
        persist()
        publishWidgetSnapshot()
    }

    func updateRsvp(_ event: GoldenEvent, status: RsvpStatus) {
        guard let idx = events.firstIndex(where: { $0.id == event.id }) else { return }
        events[idx].rsvpStatus = status
        persist()
        publishWidgetSnapshot()
        statusBanner = "RSVP updated to \(status.label)"
    }

    func buildWatchSnapshot(now: Date = Date()) -> WatchCalendarSnapshot {
        let cal = Calendar.current
        let startToday = cal.startOfDay(for: now)
        let windowEnd = cal.date(byAdding: .day, value: 4, to: startToday) ?? now.addingTimeInterval(3 * 86400)
        let upcoming = filteredEvents
            .filter { $0.endDate >= startToday && $0.startDate <= windowEnd }
            .prefix(24)
            .map { ev in
                WatchCalendarEvent(
                    id: ev.id,
                    title: ev.title,
                    startDate: ev.startDate,
                    endDate: ev.endDate,
                    isAllDay: ev.isAllDay,
                    location: ev.location,
                    platform: ev.platform.rawValue,
                    platformLabel: ev.platform.shortLabel,
                    rsvpStatus: ev.rsvpStatus.rawValue,
                    isTask: ev.isTask,
                    isCompleted: ev.isCompleted,
                    meetingURL: ev.meetingURL
                )
            }

        let tempStr = weather.formattedTemp(weather.afternoonTempF, useCelsius: useCelsius)
        let watchWeather = WatchWeatherSnapshot(
            location: weather.locationName,
            tempDisplay: tempStr,
            symbolName: weather.symbolName,
            condition: weather.condition,
            summary: "\(tempStr) · \(weather.condition)"
        )
        return WatchCalendarSnapshot(
            version: 1,
            updatedAt: now,
            useCelsius: useCelsius,
            showWeatherOnComplication: watchShowWeatherOnComplication,
            hapticReminders: watchHapticReminders,
            quickActionsEnabled: watchQuickActionsEnabled,
            complicationStyle: watchComplicationStyle,
            weather: watchWeather,
            events: Array(upcoming)
        )
    }

    func syncToAppleWatchNow() {
        guard watchSyncEnabled else {
            watchBridge.lastSyncedLabel = "watchOS companion sync paused in settings"
            return
        }
        let snapshot = buildWatchSnapshot()
        watchBridge.pushSnapshot(snapshot)
        statusBanner = watchBridge.lastSyncedLabel
    }

    @discardableResult
    func applyWatchAction(_ action: WatchCompanionAction, now: Date = Date()) -> String {
        let summary: String
        switch action.type {
        case .rsvp:
            if let status = RsvpStatus(rawValue: action.rsvpStatus.uppercased()),
               let idx = events.firstIndex(where: { $0.id == action.eventId }) {
                events[idx].rsvpStatus = status
                persist()
                summary = "watchOS RSVP updated to \(status.label)"
            } else {
                summary = "Ignored invalid watch RSVP"
            }
        case .toggleTask:
            if let idx = events.firstIndex(where: { $0.id == action.eventId }) {
                events[idx].isCompleted.toggle()
                persist()
                summary = "watchOS updated task completion"
            } else {
                summary = "Missing task for watch toggle"
            }
        case .quickEvent:
            let rawTitle = action.quickTitle.trimmingCharacters(in: .whitespacesAndNewlines)
            let title = rawTitle.isEmpty ? "Quick Watch Reminder" : rawTitle
            let isTask = title.lowercased().hasPrefix("task:")
            let cleanTitle = isTask
                ? String(title.dropFirst(5)).trimmingCharacters(in: .whitespacesAndNewlines)
                : title
            let start = now.addingTimeInterval(5 * 60)
            let mins = max(15, min(240, action.durationMinutes))
            let created = GoldenEvent(
                title: cleanTitle.isEmpty ? title : cleanTitle,
                startDate: start,
                endDate: start.addingTimeInterval(TimeInterval(mins * 60)),
                platform: isTask ? .tasks : .appleICloud,
                isTask: isTask,
                notes: "Added from watchOS Companion App",
                tags: ["#watchos", "#companion"]
            )
            events.append(created)
            persist()
            summary = "Added \"\(created.title)\" from watchOS"
        case .snooze:
            summary = "Snoozed watchOS reminder by \(max(5, min(60, action.snoozeMinutes))) min"
        case .requestSync:
            summary = "Synced with watchOS Companion"
        }
        publishWidgetSnapshot()
        return summary
    }

    func syncAppleEventKitCalendars() async {
        let (granted, loaded) = await eventKit.requestAccessAndLoadUpcomingEvents()
        guard granted else {
            statusBanner = "Grant Calendar permission in iOS Settings to sync iCloud / Google / Outlook calendars"
            return
        }
        let existingIds = Set(events.map { $0.id })
        let fresh = loaded.filter { !existingIds.contains($0.id) }
        events.append(contentsOf: fresh)
        persist()
        publishWidgetSnapshot()
        statusBanner = "Synced \(loaded.count) events from iOS Calendars ✓"
    }

    func refreshLiveWeather(force: Bool = false) async {
        let age = Date().timeIntervalSince(weather.fetchedAt)
        guard force || dailyForecastByIsoDate.isEmpty || age >= LiveWeatherService.hourlyRefreshInterval else { return }
        let fetchedMap = await LiveWeatherService.fetchSevenDayForecast(
            latitude: weatherLatitude,
            longitude: weatherLongitude,
            locationName: weatherLocationName
        )
        if !fetchedMap.isEmpty {
            dailyForecastByIsoDate = fetchedMap
            let todayKey = LiveWeatherService.isoDayKey(for: Date())
            if let todayW = fetchedMap[todayKey] ?? fetchedMap.values.first {
                weather = todayW
            }
            publishWidgetSnapshot()
            if force {
                statusBanner = "7-day calendar weather synced for \(weatherLocationName) ✓"
            }
        }
    }

    func updateWeatherLocation(query: String) async {
        let clean = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        if let resolved = await LiveWeatherService.resolveLocation(query: clean) {
            weatherLocationName = resolved.locationName
            weatherZipCode = resolved.zipCode
            weatherLatitude = resolved.latitude
            weatherLongitude = resolved.longitude
            persist()
            await refreshLiveWeather(force: true)
        } else {
            weatherLocationName = clean
            if clean.count == 5 && clean.allSatisfy({ $0.isNumber }) {
                weatherZipCode = clean
            }
            persist()
            statusBanner = "Saved weather location: \(clean)"
        }
    }

    func createSystemPasskey(provider: PasskeyProviderSystem) async {
        let username = primaryAccountDisplay.email.isEmpty ? "golden.user@goldencalendar.app" : primaryAccountDisplay.email
        let result = await passkeyService.createPasskey(username: username, provider: provider)
        switch result {
        case .success(let stored):
            passkeys.removeAll { $0.id == stored.id }
            passkeys.append(stored)
            persist()
            statusBanner = "\(provider.displayName) created & verified ✓"
        case .failure(let error):
            statusBanner = "\(provider.displayName): \(error.localizedDescription)"
        }
    }

    func signInSystemPasskey(provider: PasskeyProviderSystem) async {
        let result = await passkeyService.signInWithPasskey(provider: provider)
        switch result {
        case .success:
            statusBanner = "Signed in via \(provider.displayName) ✓"
        case .failure(let error):
            statusBanner = "\(provider.displayName) sign-in: \(error.localizedDescription)"
        }
    }

    func purgeAllConnectedAccounts() {
        googleEmail = ""
        microsoftEmail = ""
        appleEmail = ""
        facebookHandle = ""
        instagramHandle = ""
        threadsHandle = ""
        passkeys = []
        persist()
        statusBanner = "Purged all connected accounts & passkeys"
    }

    func persist() {
        if let data = try? JSONEncoder().encode(events) {
            defaults.set(data, forKey: eventsStorageKey)
        }
        if let profileData = try? JSONEncoder().encode(userProfile) {
            defaults.set(profileData, forKey: "gc_user_profile_v1")
        }
        defaults.set(googleEmail, forKey: "gc_google_email")
        defaults.set(microsoftEmail, forKey: "gc_msft_email")
        defaults.set(appleEmail, forKey: "gc_apple_email")
        defaults.set(facebookHandle, forKey: "gc_fb_handle")
        defaults.set(instagramHandle, forKey: "gc_ig_handle")
        defaults.set(threadsHandle, forKey: "gc_threads_handle")
        defaults.set(useCelsius, forKey: "gc_use_celsius")
        defaults.set(weatherLocationName, forKey: "gc_weather_location")
        defaults.set(weatherZipCode, forKey: "gc_weather_zip")
        defaults.set(weatherLatitude, forKey: "gc_weather_lat")
        defaults.set(weatherLongitude, forKey: "gc_weather_lon")
        defaults.set(syncDayToDayCalendarWeather, forKey: "gc_sync_day_weather")
        defaults.set(themeMode.rawValue, forKey: "gc_theme_mode")
        defaults.set(uiScaleFactor, forKey: "gc_ui_scale")
        defaults.set(layoutOverride.rawValue, forKey: "gc_layout_override")
        defaults.set(foldableThirdPanelDock.rawValue, forKey: "gc_foldable_dock")
        defaults.set(watchSyncEnabled, forKey: "gc_watch_sync_enabled")
        defaults.set(watchShowWeatherOnComplication, forKey: "gc_watch_show_weather")
        defaults.set(watchHapticReminders, forKey: "gc_watch_haptic_reminders")
        defaults.set(watchQuickActionsEnabled, forKey: "gc_watch_quick_actions")
        defaults.set(watchComplicationStyle.rawValue, forKey: "gc_watch_complication_style")
        if let pkData = try? JSONEncoder().encode(passkeys) {
            defaults.set(pkData, forKey: "gc_passkeys_v1")
        }
    }

    private func loadPersisted() {
        if let data = defaults.data(forKey: eventsStorageKey),
           let decoded = try? JSONDecoder().decode([GoldenEvent].self, from: data) {
            events = decoded
        }
        if let profileData = defaults.data(forKey: "gc_user_profile_v1"),
           let decodedProfile = try? JSONDecoder().decode(UserProfileData.self, from: profileData) {
            userProfile = decodedProfile
        }
        googleEmail = defaults.string(forKey: "gc_google_email") ?? ""
        microsoftEmail = defaults.string(forKey: "gc_msft_email") ?? ""
        appleEmail = defaults.string(forKey: "gc_apple_email") ?? ""
        facebookHandle = defaults.string(forKey: "gc_fb_handle") ?? ""
        instagramHandle = defaults.string(forKey: "gc_ig_handle") ?? ""
        threadsHandle = defaults.string(forKey: "gc_threads_handle") ?? ""
        useCelsius = defaults.bool(forKey: "gc_use_celsius")
        weatherLocationName = defaults.string(forKey: "gc_weather_location") ?? "San Francisco, CA"
        weatherZipCode = defaults.string(forKey: "gc_weather_zip") ?? ""
        let savedLat = defaults.double(forKey: "gc_weather_lat")
        let savedLon = defaults.double(forKey: "gc_weather_lon")
        if savedLat != 0 || savedLon != 0 {
            weatherLatitude = savedLat
            weatherLongitude = savedLon
        }
        if defaults.object(forKey: "gc_sync_day_weather") != nil {
            syncDayToDayCalendarWeather = defaults.bool(forKey: "gc_sync_day_weather")
        }
        if let rawTheme = defaults.string(forKey: "gc_theme_mode"),
           let mode = AppThemeMode(rawValue: rawTheme) {
            themeMode = mode
        }
        if let rawLayout = defaults.string(forKey: "gc_layout_override"),
           let ov = AppleLayoutOverride(rawValue: rawLayout) {
            layoutOverride = ov
        }
        if let rawDock = defaults.string(forKey: "gc_foldable_dock"),
           let dk = AppleFoldableThirdPanelDock(rawValue: rawDock) {
            foldableThirdPanelDock = dk
        }
        if defaults.object(forKey: "gc_watch_sync_enabled") != nil {
            watchSyncEnabled = defaults.bool(forKey: "gc_watch_sync_enabled")
        }
        if defaults.object(forKey: "gc_watch_show_weather") != nil {
            watchShowWeatherOnComplication = defaults.bool(forKey: "gc_watch_show_weather")
        }
        if defaults.object(forKey: "gc_watch_haptic_reminders") != nil {
            watchHapticReminders = defaults.bool(forKey: "gc_watch_haptic_reminders")
        }
        if defaults.object(forKey: "gc_watch_quick_actions") != nil {
            watchQuickActionsEnabled = defaults.bool(forKey: "gc_watch_quick_actions")
        }
        if let rawStyle = defaults.string(forKey: "gc_watch_complication_style"),
           let style = WatchComplicationStyle(rawValue: rawStyle) {
            watchComplicationStyle = style
        }
        let savedScale = defaults.double(forKey: "gc_ui_scale")
        uiScaleFactor = savedScale > 0 ? savedScale : 1.0
        if let pkData = defaults.data(forKey: "gc_passkeys_v1"),
           let decodedPk = try? JSONDecoder().decode([StoredPasskey].self, from: pkData) {
            passkeys = decodedPk
        }
    }

    func publishWidgetSnapshot() {
        if let shared = UserDefaults(suiteName: WidgetSnapshotPayload.appGroupId) {
            let payload = WidgetSnapshotPayload(
                generatedAt: Date(),
                weather: weather,
                events: Array(filteredEvents.prefix(6))
            )
            if let data = try? JSONEncoder().encode(payload) {
                shared.set(data, forKey: WidgetSnapshotPayload.storageKey)
                WidgetCenter.shared.reloadAllTimelines()
            }
        }
        if watchSyncEnabled {
            watchBridge.pushSnapshot(buildWatchSnapshot())
        }
    }

    static func starterEvents(now: Date = Date()) -> [GoldenEvent] {
        let cal = Calendar.current
        let today930 = cal.date(bySettingHour: 9, minute: 30, second: 0, of: now) ?? now
        let today1400 = cal.date(bySettingHour: 14, minute: 0, second: 0, of: now) ?? now
        let tomorrow1800 = cal.date(byAdding: .day, value: 1, to: today930) ?? now
        return [
            GoldenEvent(
                id: "ios-welcome-1",
                title: "Morning Kickoff & Daily Priorities",
                startDate: today930,
                endDate: today930.addingTimeInterval(2700),
                platform: .googleCalendar,
                location: "San Francisco, CA",
                notes: "Unified across Golden Calendar iPhone, Apple Foldable, iPad, watchOS, Android, Wear OS & Web PWA.",
                meetingURL: "https://calendar.google.com/",
                tags: ["#work", "#focus"]
            ),
            GoldenEvent(
                id: "ios-task-1",
                title: "Enable Apple, Google or 1Password Passkey",
                startDate: today930.addingTimeInterval(3600),
                endDate: today930.addingTimeInterval(5400),
                platform: .tasks,
                isTask: true,
                notes: "Open Settings → Passkeys to set up Face ID / Touch ID passwordless sign-in.",
                tags: ["#passkeys", "#security"]
            ),
            GoldenEvent(
                id: "ios-msft-1",
                title: "Product Sync (Microsoft Teams)",
                startDate: today1400,
                endDate: today1400.addingTimeInterval(2700),
                platform: .microsoft,
                location: "Microsoft Teams",
                meetingURL: "https://outlook.live.com/calendar/",
                tags: ["#outlook"]
            ),
            GoldenEvent(
                id: "ios-social-1",
                title: "Golden Hour Design Meetup",
                startDate: tomorrow1800,
                endDate: tomorrow1800.addingTimeInterval(7200),
                platform: .facebook,
                location: "Ferry Building, San Francisco, CA",
                notes: "Synced from Facebook Events & Threads.",
                meetingURL: "https://www.facebook.com/events/",
                rsvpStatus: .maybe,
                tags: ["#facebook", "#community"]
            )
        ]
    }
}
