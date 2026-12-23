import Foundation
import SwiftUI

public enum GoldenPlatform: String, CaseIterable, Codable, Identifiable, Sendable {
    case googleCalendar = "GOOGLE_CALENDAR"
    case microsoft = "MICROSOFT"
    case appleICloud = "APPLE_ICAL"
    case facebook = "FACEBOOK"
    case instagram = "INSTAGRAM"
    case threads = "THREADS"
    case tasks = "TASKS"

    public var id: String { rawValue }

    public var displayName: String {
        switch self {
        case .googleCalendar: return "Google Calendar"
        case .microsoft: return "Microsoft 365 Outlook"
        case .appleICloud: return "Apple iCloud Calendar"
        case .facebook: return "Facebook Events"
        case .instagram: return "Instagram Events"
        case .threads: return "Threads Events"
        case .tasks: return "Tasks & To Do"
        }
    }

    public var shortLabel: String {
        switch self {
        case .googleCalendar: return "Google"
        case .microsoft: return "Outlook"
        case .appleICloud: return "iCloud"
        case .facebook: return "Facebook"
        case .instagram: return "Instagram"
        case .threads: return "Threads"
        case .tasks: return "Tasks"
        }
    }

    public var tintColor: Color {
        switch self {
        case .googleCalendar: return Color(red: 0.26, green: 0.52, blue: 0.96)
        case .microsoft: return Color(red: 0.00, green: 0.47, blue: 0.83)
        case .appleICloud: return Color(red: 0.96, green: 0.62, blue: 0.04)
        case .facebook: return Color(red: 0.09, green: 0.47, blue: 0.95)
        case .instagram: return Color(red: 0.88, green: 0.19, blue: 0.42)
        case .threads: return Color(red: 0.49, green: 0.30, blue: 1.00)
        case .tasks: return Color(red: 0.00, green: 0.54, blue: 0.48)
        }
    }

    public var defaultURL: URL {
        switch self {
        case .googleCalendar: return URL(string: "https://calendar.google.com/")!
        case .microsoft: return URL(string: "https://outlook.live.com/calendar/")!
        case .appleICloud: return URL(string: "https://www.icloud.com/calendar/")!
        case .facebook: return URL(string: "https://www.facebook.com/events/")!
        case .instagram: return URL(string: "https://www.instagram.com/")!
        case .threads: return URL(string: "https://www.threads.net/")!
        case .tasks: return URL(string: "https://tasks.google.com/")!
        }
    }
}

public enum CalendarViewMode: String, CaseIterable, Codable, Identifiable, Sendable {
    case agenda = "Agenda"
    case day = "Day"
    case week = "Week"
    case month = "Month"

    public var id: String { rawValue }
}

public enum RsvpStatus: String, CaseIterable, Codable, Sendable {
    case going = "GOING"
    case maybe = "MAYBE"
    case declined = "DECLINED"

    public var label: String {
        switch self {
        case .going: return "Going"
        case .maybe: return "Maybe"
        case .declined: return "Declined"
        }
    }
}

public enum AppThemeMode: String, CaseIterable, Codable, Identifiable, Sendable {
    case system = "System"
    case light = "Light"
    case dark = "Dark"

    public var id: String { rawValue }

    public var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

public struct GoldenEvent: Identifiable, Codable, Equatable, Sendable {
    public var id: String
    public var title: String
    public var startDate: Date
    public var endDate: Date
    public var isAllDay: Bool
    public var platform: GoldenPlatform
    public var isTask: Bool
    public var isCompleted: Bool
    public var location: String
    public var notes: String
    public var meetingURL: String
    public var rsvpStatus: RsvpStatus
    public var tags: [String]

    public init(
        id: String = UUID().uuidString,
        title: String,
        startDate: Date,
        endDate: Date,
        isAllDay: Bool = false,
        platform: GoldenPlatform = .appleICloud,
        isTask: Bool = false,
        isCompleted: Bool = false,
        location: String = "",
        notes: String = "",
        meetingURL: String = "",
        rsvpStatus: RsvpStatus = .going,
        tags: [String] = []
    ) {
        self.id = id
        self.title = title
        self.startDate = startDate
        self.endDate = endDate
        self.isAllDay = isAllDay
        self.platform = platform
        self.isTask = isTask
        self.isCompleted = isCompleted
        self.location = location
        self.notes = notes
        self.meetingURL = meetingURL
        self.rsvpStatus = rsvpStatus
        self.tags = tags
    }

    public var resolvedExternalURL: URL {
        let trimmed = meetingURL.trimmingCharacters(in: .whitespacesAndNewlines)
        if let url = URL(string: trimmed), trimmed.hasPrefix("http") {
            return url
        }
        return platform.defaultURL
    }

    public var resolvedMapsURL: URL? {
        guard let query = mapSearchQuery else { return nil }
        if let extracted = extractedMapsURL,
           extracted.scheme?.lowercased() == "http" || extracted.scheme?.lowercased() == "https" {
            return extracted
        }
        if let coords = embeddedMapCoordinates {
            return URL(string: "https://maps.apple.com/?ll=\(coords.latitude),\(coords.longitude)&q=\(Self.percentEncode(query))")
        }
        return URL(string: "https://maps.apple.com/?q=\(Self.percentEncode(query))")
    }

    public var isVirtualLocation: Bool {
        let lower = location.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !lower.isEmpty else { return false }
        if Self.firstMapsURL(in: lower) != nil { return false }
        let virtualExact = ["online", "virtual", "zoom", "tbd", "n/a"]
        if virtualExact.contains(lower) { return true }
        let virtualKeywords = [
            "zoom.us", "meet.google.com", "teams.microsoft.com", "webex.com",
            "facetime", "slack huddle", "discord", "google meet",
            "microsoft teams", "zoom meeting", "zoom call", "video call",
            "phone call", "online only", "virtual event", "online event", "remote"
        ]
        return virtualKeywords.contains { lower.contains($0) }
    }

    public var extractedMapsURL: URL? {
        for text in [location, meetingURL, notes] {
            if let found = Self.firstMapsURL(in: text), let url = URL(string: found) {
                return url
            }
        }
        return nil
    }

    public var hasMapLocation: Bool {
        return mapSearchQuery != nil
    }

    public var mapSearchQuery: String? {
        let loc = location.trimmingCharacters(in: .whitespacesAndNewlines)
        if !loc.isEmpty && !isVirtualLocation {
            if let coords = embeddedMapCoordinates, Self.firstMapsURL(in: loc) != nil {
                return String(format: "%.5f,%.5f", coords.latitude, coords.longitude)
            }
            return loc
        }
        if let url = extractedMapsURL {
            return Self.extractPlaceLabel(from: url) ?? url.absoluteString
        }
        return nil
    }

    public var embeddedMapCoordinates: (latitude: Double, longitude: Double)? {
        guard let url = extractedMapsURL else { return nil }
        return Self.extractCoordinates(from: url.absoluteString)
    }

    public var googleMapsAppURL: URL? {
        if let coords = embeddedMapCoordinates {
            return URL(string: "comgooglemaps://?q=\(coords.latitude),\(coords.longitude)&center=\(coords.latitude),\(coords.longitude)&zoom=15")
        }
        guard let query = mapSearchQuery else { return nil }
        return URL(string: "comgooglemaps://?q=\(Self.percentEncode(query))")
    }

    public var googleMapsWebURL: URL? {
        if let coords = embeddedMapCoordinates {
            return URL(string: "https://www.google.com/maps/search/?api=1&query=\(coords.latitude),\(coords.longitude)")
        }
        guard let query = mapSearchQuery else { return nil }
        return URL(string: "https://www.google.com/maps/search/?api=1&query=\(Self.percentEncode(query))")
    }

    public var wazeAppURL: URL? {
        if let coords = embeddedMapCoordinates {
            return URL(string: "waze://?ll=\(coords.latitude),\(coords.longitude)&navigate=yes")
        }
        guard let query = mapSearchQuery else { return nil }
        return URL(string: "waze://?q=\(Self.percentEncode(query))&navigate=yes")
    }

    public var appleMapsURL: URL? {
        if let coords = embeddedMapCoordinates {
            let label = Self.percentEncode(mapSearchQuery ?? "Event Location")
            return URL(string: "https://maps.apple.com/?ll=\(coords.latitude),\(coords.longitude)&q=\(label)")
        }
        guard let query = mapSearchQuery else { return nil }
        return URL(string: "https://maps.apple.com/?q=\(Self.percentEncode(query))")
    }

    private static func percentEncode(_ raw: String) -> String {
        raw.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? raw
    }

    private static func firstMapsURL(in text: String) -> String? {
        guard !text.isEmpty else { return nil }
        let pattern = #"(?:https?://(?:www\.|m\.)?(?:google\.[a-z.]+/maps[^\s<>"'\)]*|maps\.google\.[a-z.]+/[^\s<>"'\)]*|maps\.app\.goo\.gl/[^\s<>"'\)]*|goo\.gl/maps/[^\s<>"'\)]*|maps\.apple\.com/[^\s<>"'\)]*)|geo:[-+]?\d+(?:\.\d+)?,[-+]?\d+(?:\.\d+)?[^\s<>"'\)]*)"#
        guard let regex = try? NSRegularExpression(pattern: pattern, options: [.caseInsensitive]) else {
            return nil
        }
        let range = NSRange(text.startIndex..., in: text)
        guard let match = regex.firstMatch(in: text, options: [], range: range),
              let matchRange = Range(match.range, in: text) else {
            return nil
        }
        return String(text[matchRange]).trimmingCharacters(in: CharacterSet(charactersIn: ".,;)]>\"'"))
    }

    private static func extractCoordinates(from raw: String) -> (latitude: Double, longitude: Double)? {
        let patterns = [
            #"!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)"#,
            #"@(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)"#,
            #"^geo:(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)"#,
            #"[?&](?:q|query|ll|center|destination|daddr)=(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)"#
        ]
        for pattern in patterns {
            guard let regex = try? NSRegularExpression(pattern: pattern, options: [.caseInsensitive]) else { continue }
            let range = NSRange(raw.startIndex..., in: raw)
            if let match = regex.firstMatch(in: raw, options: [], range: range),
               let latRange = Range(match.range(at: 1), in: raw),
               let lngRange = Range(match.range(at: 2), in: raw),
               let lat = Double(raw[latRange]),
               let lng = Double(raw[lngRange]),
               (-85.0511...85.0511).contains(lat),
               (-180.0...180.0).contains(lng) {
                return (lat, lng)
            }
        }
        return nil
    }

    private static func extractPlaceLabel(from url: URL) -> String? {
        if let components = URLComponents(url: url, resolvingAgainstBaseURL: false),
           let q = components.queryItems?.first(where: { ["q", "query", "destination", "daddr"].contains($0.name.lowercased()) })?.value,
           !q.isEmpty {
            return q.replacingOccurrences(of: "+", with: " ")
        }
        let path = url.path
        if let range = path.range(of: #"/maps/(?:place|search)/([^/?#@]+)"#, options: [.regularExpression, .caseInsensitive]) {
            let segment = String(path[range]).split(separator: "/").last.map(String.init) ?? ""
            return segment.removingPercentEncoding?.replacingOccurrences(of: "+", with: " ")
        }
        return nil
    }
}

public enum AppleDeviceFormFactor: String, CaseIterable, Codable, Identifiable, Sendable {
    case iphoneCompact = "iPhone Compact"
    case appleFoldable = "Apple Foldable (Unfolded)"
    case ipadTablet = "iPad Tablet (3-Column)"

    public var id: String { rawValue }
}

public enum AppleLayoutOverride: String, CaseIterable, Codable, Identifiable, Sendable {
    case autoDetect = "Auto-Detect"
    case iphoneCompact = "iPhone View"
    case appleFoldable = "Apple Foldable UI"
    case ipadTablet = "iPad Tablet View"

    public var id: String { rawValue }
}

public enum AppleFoldableThirdPanelDock: String, CaseIterable, Codable, Identifiable, Sendable {
    case bottomDock = "Bottom Dock"
    case underCalendar = "Under Calendar"
    case rightSide = "Right Side"
    case hidden = "Hidden"

    public var id: String { rawValue }
}

public enum AppleDeviceLayoutResolver {
    /// Resolves whether the active iOS window should render iPhone Compact, Apple Foldable (hinge-aware
    /// dual-pane with dockable 3rd panel), or iPad Tablet (full 3-column desktop/tablet workspace).
    public static func resolve(
        width: CGFloat,
        height: CGFloat,
        isRegularHorizontal: Bool,
        overrideMode: AppleLayoutOverride = .autoDetect
    ) -> AppleDeviceFormFactor {
        switch overrideMode {
        case .iphoneCompact: return .iphoneCompact
        case .appleFoldable: return .appleFoldable
        case .ipadTablet: return .ipadTablet
        case .autoDetect:
            let safeHeight = max(height, 1)
            let aspect = width / safeHeight
            if width >= 960 {
                return .ipadTablet
            }
            // Apple Foldable unfolded inner screen: near-square 600..959pt width (0.76..1.32 aspect)
            if width >= 600 && aspect >= 0.76 && aspect <= 1.32 {
                return .appleFoldable
            }
            if isRegularHorizontal && width >= 740 {
                return .ipadTablet
            }
            return .iphoneCompact
        }
    }
}

public struct UserProfileData: Codable, Equatable, Sendable {
    public var displayName: String = ""
    public var username: String = ""
    public var email: String = ""
    public var bio: String = ""
    public var phoneNumber: String = ""
    public var location: String = ""
    public var avatarPreset: String = "GOLDEN_SUN"
    public var avatarImageData: Data? = nil

    public init(
        displayName: String = "",
        username: String = "",
        email: String = "",
        bio: String = "",
        phoneNumber: String = "",
        location: String = "",
        avatarPreset: String = "GOLDEN_SUN",
        avatarImageData: Data? = nil
    ) {
        self.displayName = displayName
        self.username = username
        self.email = email
        self.bio = bio
        self.phoneNumber = phoneNumber
        self.location = location
        self.avatarPreset = avatarPreset
        self.avatarImageData = avatarImageData
    }

    public var initials: String {
        let src = displayName.trimmingCharacters(in: .whitespacesAndNewlines)
            .isEmpty ? (username.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                ? String(email.split(separator: "@").first ?? "")
                : username)
            : displayName
        let parts = src.split { $0 == " " || $0 == "." || $0 == "_" || $0 == "-" }.filter { !$0.isEmpty }
        if parts.count >= 2, let f1 = parts[0].first, let f2 = parts[1].first {
            return "\(f1)\(f2)".uppercased()
        }
        return src.isEmpty ? "GC" : String(src.prefix(2)).uppercased()
    }
}

public struct DailyWeather: Codable, Equatable, Sendable {
    public var locationName: String
    public var currentTempF: Int
    public var morningTempF: Int
    public var afternoonTempF: Int
    public var eveningTempF: Int
    public var condition: String
    public var symbolName: String
    public var fetchedAt: Date
    public var isForecastAvailable: Bool
    public var horizonNote: String

    public init(
        locationName: String,
        currentTempF: Int,
        morningTempF: Int,
        afternoonTempF: Int,
        eveningTempF: Int,
        condition: String,
        symbolName: String,
        fetchedAt: Date,
        isForecastAvailable: Bool = true,
        horizonNote: String = ""
    ) {
        self.locationName = locationName
        self.currentTempF = currentTempF
        self.morningTempF = morningTempF
        self.afternoonTempF = afternoonTempF
        self.eveningTempF = eveningTempF
        self.condition = condition
        self.symbolName = symbolName
        self.fetchedAt = fetchedAt
        self.isForecastAvailable = isForecastAvailable
        self.horizonNote = horizonNote
    }

    public static let placeholder = DailyWeather(
        locationName: "San Francisco, CA",
        currentTempF: 68,
        morningTempF: 61,
        afternoonTempF: 72,
        eveningTempF: 64,
        condition: "Clear Sky",
        symbolName: "sun.max.fill",
        fetchedAt: .distantPast,
        isForecastAvailable: true,
        horizonNote: "Live 7-day forecast"
    )

    public static func beyondHorizon(
        for date: Date,
        referenceToday: Date = Date(),
        locationName: String
    ) -> DailyWeather {
        let cal = Calendar.current
        let startToday = cal.startOfDay(for: referenceToday)
        let startTarget = cal.startOfDay(for: date)
        let daysAhead = cal.dateComponents([.day], from: startToday, to: startTarget).day ?? 0
        let note: String
        let cond: String
        if daysAhead >= 7 {
            let unlocksIn = max(1, daysAhead - 6)
            cond = "Forecast available within 7 days"
            note = "Updates automatically in \(unlocksIn)d when within the 7-day forecast window."
        } else {
            cond = "Past date (7-day forecast only)"
            note = "Live weather predictions cover today through the next 6 days."
        }
        return DailyWeather(
            locationName: locationName,
            currentTempF: 0,
            morningTempF: 0,
            afternoonTempF: 0,
            eveningTempF: 0,
            condition: cond,
            symbolName: "calendar.badge.clock",
            fetchedAt: Date(),
            isForecastAvailable: false,
            horizonNote: note
        )
    }

    public func formattedTemp(_ tempF: Int, useCelsius: Bool) -> String {
        if useCelsius {
            let c = Int(round(Double(tempF - 32) * 5.0 / 9.0))
            return "\(c)°C"
        }
        return "\(tempF)°F"
    }

    public static func formatDisplayTime(_ date: Date, use24Hour: Bool) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = use24Hour ? "HH:mm" : "h:mm a"
        return formatter.string(from: date)
    }
}

public struct PrimaryAccountDisplay: Equatable, Sendable {
    public let email: String
    public let providerBadge: String
    public let isGoogleGmail: Bool
    public let hasAccount: Bool

    public static func resolve(
        googleEmail: String,
        microsoftEmail: String,
        appleEmail: String
    ) -> PrimaryAccountDisplay {
        func clean(_ value: String) -> String {
            let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.contains("@") && !trimmed.hasPrefix("@") ? trimmed : ""
        }
        let g = clean(googleEmail)
        if !g.isEmpty {
            let isGmail = g.lowercased().hasSuffix("@gmail.com") || g.lowercased().hasSuffix("@googlemail.com")
            return PrimaryAccountDisplay(
                email: g,
                providerBadge: isGmail ? "Google · Gmail" : "Google Account",
                isGoogleGmail: true,
                hasAccount: true
            )
        }
        let m = clean(microsoftEmail)
        if !m.isEmpty {
            return PrimaryAccountDisplay(
                email: m,
                providerBadge: "Microsoft 365",
                isGoogleGmail: false,
                hasAccount: true
            )
        }
        let a = clean(appleEmail)
        if !a.isEmpty {
            return PrimaryAccountDisplay(
                email: a,
                providerBadge: "Apple iCloud",
                isGoogleGmail: false,
                hasAccount: true
            )
        }
        return PrimaryAccountDisplay(
            email: "",
            providerBadge: "Sign in (Google / Passkey)",
            isGoogleGmail: false,
            hasAccount: false
        )
    }
}

public enum PasskeyProviderSystem: String, CaseIterable, Codable, Identifiable, Sendable {
    case appleICloud = "APPLE_ICLOUD_PASSKEY"
    case googlePasskey = "GOOGLE_PASSKEY"
    case onePassword = "ONE_PASSWORD"

    public var id: String { rawValue }

    public var displayName: String {
        switch self {
        case .appleICloud: return "Apple Passkeys"
        case .googlePasskey: return "Google Passkeys"
        case .onePassword: return "1Password Passkeys"
        }
    }

    public var shortBadge: String {
        switch self {
        case .appleICloud: return "Apple"
        case .googlePasskey: return "Google"
        case .onePassword: return "1Password"
        }
    }

    public var tagline: String {
        switch self {
        case .appleICloud: return "Apple iCloud Keychain · Face ID & Touch ID synced across iPhone, iPad & Mac"
        case .googlePasskey: return "Google Password Manager · via iOS AutoFill Passwords & Passkeys or Cross-Device QR"
        case .onePassword: return "1Password for iOS · native iOS AutoFill Passkey Provider across all vaults"
        }
    }

    public var firstTimeSteps: [String] {
        switch self {
        case .appleICloud:
            return [
                "Open iOS Settings → Apple Account → iCloud → Passwords and turn on Sync this iPhone.",
                "Ensure Face ID, Touch ID, or a device passcode is enabled on this iPhone or iPad.",
                "Tap 'Create Apple Passkey' below — iOS displays the native Face ID / Touch ID sheet for aeonzerox.github.io.",
                "Confirm with Face ID or Touch ID to sync your Golden Calendar passkey across all your Apple devices."
            ]
        case .googlePasskey:
            return [
                "Install Google Chrome on your iPhone or iPad and sign in with your Google / Gmail account.",
                "Open iOS Settings → General → AutoFill & Passwords and toggle ON Chrome under AutoFill From.",
                "Return to Golden Calendar, tap 'Create Google Passkey', and pick Chrome / Google Password Manager in the system prompt.",
                "Or choose 'Other Sign-In Options' to pair via FIDO2 Hybrid QR with your Android Pixel or Googlebook."
            ]
        case .onePassword:
            return [
                "Install and unlock 1Password for iOS on your iPhone or iPad.",
                "Open iOS Settings → General → AutoFill & Passwords and enable 1Password as a Passkey & Password provider.",
                "Return to Golden Calendar, tap 'Create 1Password Passkey', and choose your 1Password vault in the iOS sheet.",
                "Sign in anytime with 1-tap Face ID / Touch ID synced across iOS, Android, macOS, and Windows."
            ]
        }
    }
}

public struct CustomCalendarInfo: Identifiable, Codable, Equatable, Sendable {
    public var id: String
    public var name: String
    public var colorHex: String
    public var isEnabled: Bool = true
}

public struct ExchangeAccountConfig: Codable, Equatable, Sendable {
    public var isConnected: Bool = false
    public var email: String = ""
    public var domain: String = ""
    public var serverUrl: String = ""
    public var protocolName: String = "ActiveSync"
    public var useWorkProfile: Bool = false
    public var lastSyncedTimestamp: String = "Not connected"
}

public struct StoredPasskey: Identifiable, Codable, Equatable, Sendable {
    public var id: String
    public var provider: PasskeyProviderSystem
    public var accountLabel: String
    public var rpId: String
    public var createdAt: Date
}

public enum GoldenWidgetViewMode: String, Codable, CaseIterable, Sendable {
    case agenda = "AGENDA"
    case day = "DAY"
    case week = "WEEK"
    case month = "MONTH"
    case calendar = "CALENDAR"
}

public struct WidgetSnapshotPayload: Codable, Sendable {
    public var generatedAt: Date
    public var weather: DailyWeather
    public var events: [GoldenEvent]
    public var viewMode: GoldenWidgetViewMode?
    public var disabledPlatformIds: [String]?

    public static let appGroupId = "group.com.droid.sunrisecalendar.shared"
    public static let storageKey = "golden_calendar_widget_snapshot_v1"
}
