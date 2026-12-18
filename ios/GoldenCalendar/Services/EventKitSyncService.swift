import EventKit
import Foundation

/// Native Apple EventKit bridge for reading and writing iCloud, Google, and Outlook calendars configured on iOS.
final class EventKitSyncService {
    private let store = EKEventStore()

    func requestAccessAndLoadUpcomingEvents(daysAhead: Int = 30) async -> (granted: Bool, events: [GoldenEvent]) {
        do {
            let granted = try await store.requestFullAccessToEvents()
            guard granted else { return (false, []) }

            let start = Calendar.current.date(byAdding: .day, value: -7, to: Date()) ?? Date()
            let end = Calendar.current.date(byAdding: .day, value: daysAhead, to: Date()) ?? Date()
            let predicate = store.predicateForEvents(withStart: start, end: end, calendars: nil)
            let ekEvents = store.events(matching: predicate)

            let mapped = ekEvents.map { ek -> GoldenEvent in
                let sourceTitle = ek.calendar.source?.title.lowercased() ?? ""
                let platform: GoldenPlatform = {
                    if sourceTitle.contains("gmail") || sourceTitle.contains("google") { return .googleCalendar }
                    if sourceTitle.contains("exchange") || sourceTitle.contains("outlook") || sourceTitle.contains("microsoft") { return .microsoft }
                    return .appleICloud
                }()
                return GoldenEvent(
                    id: "ek-\(ek.eventIdentifier ?? UUID().uuidString)",
                    title: ek.title ?? "Untitled Event",
                    startDate: ek.startDate,
                    endDate: ek.endDate,
                    isAllDay: ek.isAllDay,
                    platform: platform,
                    isTask: false,
                    isCompleted: false,
                    location: ek.location ?? "",
                    notes: ek.notes ?? "",
                    meetingURL: ek.url?.absoluteString ?? "",
                    rsvpStatus: .going,
                    tags: ["#ios-calendar"]
                )
            }
            return (true, mapped)
        } catch {
            return (false, [])
        }
    }

    func saveEventToAppleCalendar(_ event: GoldenEvent) async -> Bool {
        do {
            let granted = try await store.requestFullAccessToEvents()
            guard granted, let defaultCal = store.defaultCalendarForNewEvents else { return false }
            let ekEvent = EKEvent(eventStore: store)
            ekEvent.calendar = defaultCal
            ekEvent.title = event.title
            ekEvent.startDate = event.startDate
            ekEvent.endDate = event.endDate
            ekEvent.isAllDay = event.isAllDay
            ekEvent.location = event.location.isEmpty ? nil : event.location
            ekEvent.notes = event.notes.isEmpty ? nil : event.notes
            if let url = URL(string: event.meetingURL), event.meetingURL.hasPrefix("http") {
                ekEvent.url = url
            }
            try store.save(ekEvent, span: .thisEvent)
            return true
        } catch {
            return false
        }
    }
}
