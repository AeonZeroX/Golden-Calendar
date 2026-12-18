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
    @Published var useCelsius: Bool = false
    @Published var themeMode: AppThemeMode = .system
    @Published var uiScaleFactor: Double = 1.0

    @Published var googleEmail: String = ""
    @Published var microsoftEmail: String = ""
    @Published var appleEmail: String = ""
    @Published var facebookHandle: String = ""
    @Published var instagramHandle: String = ""
    @Published var threadsHandle: String = ""

    @Published var passkeys: [StoredPasskey] = []
    @Published var statusBanner: String = "Ready · Sync Apple iCloud, Google, Outlook & Social Events"

    private let eventKit = EventKitSyncService()
    private let passkeyService = ApplePasskeyService()
    private let defaults = UserDefaults.standard
    private let eventsStorageKey = "golden_calendar_ios_events_v1"

    init() {
        loadPersisted()
        if events.isEmpty {
            events = Self.starterEvents()
        }
        publishWidgetSnapshot()
    }

    var primaryAccountDisplay: PrimaryAccountDisplay {
        PrimaryAccountDisplay.resolve(
            googleEmail: googleEmail,
            microsoftEmail: microsoftEmail,
            appleEmail: appleEmail
        )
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
        statusBanner = "RSVP updated to \(status.label)"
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
        guard force || age >= LiveWeatherService.hourlyRefreshInterval else { return }
        weather = await LiveWeatherService.fetchWeather(locationName: weather.locationName)
        publishWidgetSnapshot()
        if force {
            statusBanner = "Live weather updated: \(weather.locationName)"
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
        defaults.set(googleEmail, forKey: "gc_google_email")
        defaults.set(microsoftEmail, forKey: "gc_msft_email")
        defaults.set(appleEmail, forKey: "gc_apple_email")
        defaults.set(facebookHandle, forKey: "gc_fb_handle")
        defaults.set(instagramHandle, forKey: "gc_ig_handle")
        defaults.set(threadsHandle, forKey: "gc_threads_handle")
        defaults.set(useCelsius, forKey: "gc_use_celsius")
        defaults.set(themeMode.rawValue, forKey: "gc_theme_mode")
        defaults.set(uiScaleFactor, forKey: "gc_ui_scale")
        if let pkData = try? JSONEncoder().encode(passkeys) {
            defaults.set(pkData, forKey: "gc_passkeys_v1")
        }
    }

    private func loadPersisted() {
        if let data = defaults.data(forKey: eventsStorageKey),
           let decoded = try? JSONDecoder().decode([GoldenEvent].self, from: data) {
            events = decoded
        }
        googleEmail = defaults.string(forKey: "gc_google_email") ?? ""
        microsoftEmail = defaults.string(forKey: "gc_msft_email") ?? ""
        appleEmail = defaults.string(forKey: "gc_apple_email") ?? ""
        facebookHandle = defaults.string(forKey: "gc_fb_handle") ?? ""
        instagramHandle = defaults.string(forKey: "gc_ig_handle") ?? ""
        threadsHandle = defaults.string(forKey: "gc_threads_handle") ?? ""
        useCelsius = defaults.bool(forKey: "gc_use_celsius")
        if let rawTheme = defaults.string(forKey: "gc_theme_mode"),
           let mode = AppThemeMode(rawValue: rawTheme) {
            themeMode = mode
        }
        let savedScale = defaults.double(forKey: "gc_ui_scale")
        uiScaleFactor = savedScale > 0 ? savedScale : 1.0
        if let pkData = defaults.data(forKey: "gc_passkeys_v1"),
           let decodedPk = try? JSONDecoder().decode([StoredPasskey].self, from: pkData) {
            passkeys = decodedPk
        }
    }

    func publishWidgetSnapshot() {
        guard let shared = UserDefaults(suiteName: WidgetSnapshotPayload.appGroupId) else { return }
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
                notes: "Unified across Golden Calendar iOS, Android, Pixel Watch & Web PWA.",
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
