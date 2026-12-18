import Foundation

public enum WatchComplicationStyle: String, CaseIterable, Codable, Identifiable, Sendable {
    case weatherAndNext = "WEATHER_AND_NEXT"
    case nextEvent = "NEXT_EVENT"
    case countdownRing = "COUNTDOWN_RING"

    public var id: String { rawValue }

    public var label: String {
        switch self {
        case .weatherAndNext: return "Weather + Next"
        case .nextEvent: return "Next Event Only"
        case .countdownRing: return "Countdown Ring"
        }
    }

    public var subtitle: String {
        switch self {
        case .weatherAndNext: return "Shows next event time alongside live weather on your Apple Watch face"
        case .nextEvent: return "Shows next event time and title on your Apple Watch face"
        case .countdownRing: return "Shows live countdown and daily schedule completion ring"
        }
    }
}

public struct WatchCalendarEvent: Identifiable, Codable, Equatable, Sendable {
    public var id: String
    public var title: String
    public var startDate: Date
    public var endDate: Date
    public var isAllDay: Bool
    public var location: String
    public var platform: String
    public var platformLabel: String
    public var rsvpStatus: String
    public var isTask: Bool
    public var isCompleted: Bool
    public var meetingURL: String

    public init(
        id: String,
        title: String,
        startDate: Date,
        endDate: Date,
        isAllDay: Bool = false,
        location: String = "",
        platform: String = "APPLE_ICAL",
        platformLabel: String = "iCloud",
        rsvpStatus: String = "GOING",
        isTask: Bool = false,
        isCompleted: Bool = false,
        meetingURL: String = ""
    ) {
        self.id = id
        self.title = title
        self.startDate = startDate
        self.endDate = endDate
        self.isAllDay = isAllDay
        self.location = location
        self.platform = platform
        self.platformLabel = platformLabel
        self.rsvpStatus = rsvpStatus
        self.isTask = isTask
        self.isCompleted = isCompleted
        self.meetingURL = meetingURL
    }

    public var timeRangeLabel: String {
        if isAllDay { return "All day" }
        let start = startDate.formatted(date: .omitted, time: .shortened)
        let end = endDate.formatted(date: .omitted, time: .shortened)
        return "\(start) – \(end)"
    }

    public var shortStartLabel: String {
        if isAllDay { return "All day" }
        return startDate.formatted(date: .omitted, time: .shortened)
    }

    public var mapsURL: URL? {
        let loc = location.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !loc.isEmpty else { return nil }
        let lower = loc.lowercased()
        if lower.contains("zoom") || lower.contains("teams") || lower.contains("online") {
            return nil
        }
        let encoded = loc.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? loc
        return URL(string: "https://maps.apple.com/?q=\(encoded)")
    }
}

public struct WatchWeatherSnapshot: Codable, Equatable, Sendable {
    public var location: String
    public var tempDisplay: String
    public var symbolName: String
    public var condition: String
    public var summary: String

    public init(
        location: String = "Open iPhone to Sync",
        tempDisplay: String = "70°F",
        symbolName: String = "sun.max.fill",
        condition: String = "Clear",
        summary: String = "70°F · Clear"
    ) {
        self.location = location
        self.tempDisplay = tempDisplay
        self.symbolName = symbolName
        self.condition = condition
        self.summary = summary
    }
}

public struct WatchCalendarSnapshot: Codable, Equatable, Sendable {
    public var version: Int
    public var updatedAt: Date
    public var useCelsius: Bool
    public var showWeatherOnComplication: Bool
    public var hapticReminders: Bool
    public var quickActionsEnabled: Bool
    public var complicationStyle: WatchComplicationStyle
    public var weather: WatchWeatherSnapshot
    public var events: [WatchCalendarEvent]

    public static let appGroupId = "group.com.droid.sunrisecalendar.shared"
    public static let storageKey = "golden_calendar_watch_snapshot_v1"
    public static let contextPayloadKey = "golden_calendar_watch_snapshot_json"

    public init(
        version: Int = 1,
        updatedAt: Date = Date(),
        useCelsius: Bool = false,
        showWeatherOnComplication: Bool = true,
        hapticReminders: Bool = true,
        quickActionsEnabled: Bool = true,
        complicationStyle: WatchComplicationStyle = .weatherAndNext,
        weather: WatchWeatherSnapshot = WatchWeatherSnapshot(),
        events: [WatchCalendarEvent] = []
    ) {
        self.version = version
        self.updatedAt = updatedAt
        self.useCelsius = useCelsius
        self.showWeatherOnComplication = showWeatherOnComplication
        self.hapticReminders = hapticReminders
        self.quickActionsEnabled = quickActionsEnabled
        self.complicationStyle = complicationStyle
        self.weather = weather
        self.events = events
    }

    public static let placeholder = WatchCalendarSnapshot(
        updatedAt: .distantPast,
        weather: WatchWeatherSnapshot(
            location: "Open iPhone to Sync",
            tempDisplay: "--°",
            symbolName: "sun.max.fill",
            condition: "Ready",
            summary: "Sync with Golden Calendar on iPhone"
        ),
        events: []
    )

    public func nextUpcomingEvent(now: Date = Date()) -> WatchCalendarEvent? {
        let cal = Calendar.current
        let todayCandidates = events.filter { ev in
            cal.isDate(ev.startDate, inSameDayAs: now)
                && !ev.isCompleted
                && ev.rsvpStatus != "DECLINED"
                && (ev.isAllDay || ev.endDate >= now)
        }.sorted { $0.startDate < $1.startDate }

        if let firstToday = todayCandidates.first {
            return firstToday
        }
        return events
            .filter { !$0.isCompleted && $0.rsvpStatus != "DECLINED" && $0.endDate >= now }
            .sorted { $0.startDate < $1.startDate }
            .first
    }

    public func formatCountdownLabel(for event: WatchCalendarEvent, now: Date = Date()) -> String {
        if event.isAllDay { return "All day" }
        let cal = Calendar.current
        if !cal.isDate(event.startDate, inSameDayAs: now) {
            return event.startDate.formatted(.dateTime.month(.abbreviated).day())
        }
        let mins = Int(event.startDate.timeIntervalSince(now) / 60.0)
        if mins >= -45 && mins <= 0 {
            return "Happening now"
        } else if mins >= 1 && mins <= 59 {
            return "In \(mins) min"
        } else if mins >= 60 && mins <= 240 {
            return "In \(mins / 60)h \(mins % 60)m"
        } else {
            return event.shortStartLabel
        }
    }

    public func dailyProgressFraction(now: Date = Date()) -> (completed: Int, total: Int) {
        let cal = Calendar.current
        let todayItems = events.filter { cal.isDate($0.startDate, inSameDayAs: now) }
        guard !todayItems.isEmpty else { return (0, 0) }
        let done = todayItems.filter { $0.isCompleted }.count
        return (done, todayItems.count)
    }

    public func buildComplicationText(now: Date = Date()) -> (shortText: String, longText: String) {
        guard let next = nextUpcomingEvent(now: now) else {
            if showWeatherOnComplication {
                return (weather.tempDisplay, "All clear · \(weather.location) \(weather.tempDisplay)")
            }
            return ("Clear", "All clear today")
        }

        let countdown = formatCountdownLabel(for: next, now: now)
        switch complicationStyle {
        case .nextEvent:
            return ("\(next.shortStartLabel) \(String(next.title.prefix(10)))", "\(next.shortStartLabel) · \(next.title)")
        case .countdownRing:
            return (countdown, "\(countdown) · \(next.title)")
        case .weatherAndNext:
            return ("\(next.shortStartLabel) \(weather.tempDisplay)", "\(next.shortStartLabel) \(next.title) · \(weather.tempDisplay)")
        }
    }

    public func toJSONString() -> String? {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        guard let data = try? encoder.encode(self) else { return nil }
        return String(data: data, encoding: .utf8)
    }

    public static func fromJSONString(_ raw: String) -> WatchCalendarSnapshot? {
        guard let data = raw.data(using: .utf8) else { return nil }
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return try? decoder.decode(WatchCalendarSnapshot.self, from: data)
    }
}

public enum WatchCompanionActionType: String, Codable, Sendable {
    case rsvp = "RSVP"
    case toggleTask = "TOGGLE_TASK"
    case quickEvent = "QUICK_EVENT"
    case snooze = "SNOOZE"
    case requestSync = "REQUEST_SYNC"
}

public struct WatchCompanionAction: Codable, Equatable, Sendable {
    public var type: WatchCompanionActionType
    public var eventId: String
    public var rsvpStatus: String
    public var quickTitle: String
    public var durationMinutes: Int
    public var snoozeMinutes: Int

    public static let messagePayloadKey = "golden_calendar_watch_action_json"

    public init(
        type: WatchCompanionActionType,
        eventId: String = "",
        rsvpStatus: String = "",
        quickTitle: String = "",
        durationMinutes: Int = 30,
        snoozeMinutes: Int = 10
    ) {
        self.type = type
        self.eventId = eventId
        self.rsvpStatus = rsvpStatus
        self.quickTitle = quickTitle
        self.durationMinutes = durationMinutes
        self.snoozeMinutes = snoozeMinutes
    }

    public func toMessageDictionary() -> [String: Any] {
        guard let data = try? JSONEncoder().encode(self),
              let json = String(data: data, encoding: .utf8) else {
            return [:]
        }
        return [Self.messagePayloadKey: json]
    }

    public static func fromMessageDictionary(_ dict: [String: Any]) -> WatchCompanionAction? {
        guard let json = dict[messagePayloadKey] as? String,
              let data = json.data(using: .utf8) else {
            return nil
        }
        return try? JSONDecoder().decode(WatchCompanionAction.self, from: data)
    }
}
