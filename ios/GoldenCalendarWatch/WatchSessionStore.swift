import Foundation
import SwiftUI
import WatchConnectivity
import WatchKit
import WidgetKit

/// watchOS Companion Store & WatchConnectivity session manager paired with Golden Calendar on iOS.
/// Receives real-time 72-hour agenda, task & ZIP/location weather snapshots from the paired iPhone
/// and sends 1-tap RSVPs, task check-offs, quick-add events/tasks, snoozes, and sync pings back.
@MainActor
final class WatchSessionStore: NSObject, ObservableObject {
    @Published var snapshot: WatchCalendarSnapshot = .placeholder
    @Published var isPhoneReachable: Bool = false
    @Published var statusBanner: String? = nil

    private let defaults = UserDefaults.standard

    override init() {
        super.init()
        loadLocalSnapshot()
        if WCSession.isSupported() {
            let session = WCSession.default
            session.delegate = self
            session.activate()
        }
    }

    func loadLocalSnapshot() {
        if let shared = UserDefaults(suiteName: WatchCalendarSnapshot.appGroupId),
           let raw = shared.string(forKey: WatchCalendarSnapshot.storageKey),
           let decoded = WatchCalendarSnapshot.fromJSONString(raw) {
            snapshot = decoded
            return
        }
        if let raw = defaults.string(forKey: WatchCalendarSnapshot.storageKey),
           let decoded = WatchCalendarSnapshot.fromJSONString(raw) {
            snapshot = decoded
        }
    }

    private func persistSnapshot(_ updated: WatchCalendarSnapshot) {
        snapshot = updated
        if let json = updated.toJSONString() {
            defaults.set(json, forKey: WatchCalendarSnapshot.storageKey)
            if let shared = UserDefaults(suiteName: WatchCalendarSnapshot.appGroupId) {
                shared.set(json, forKey: WatchCalendarSnapshot.storageKey)
            }
        }
        WidgetCenter.shared.reloadAllTimelines()
    }

    func requestSyncFromPhone() {
        WKInterfaceDevice.current().play(.click)
        statusBanner = "Syncing with iPhone…"
        let sent = sendActionToPhone(WatchCompanionAction(type: .requestSync))
        if !sent {
            loadLocalSnapshot()
            statusBanner = "Offline · using watch cache"
        }
    }

    func updateRsvp(eventId: String, newStatus: String) {
        WKInterfaceDevice.current().play(.success)
        var updated = snapshot
        updated.events = updated.events.map { ev in
            guard ev.id == eventId else { return ev }
            var copy = ev
            copy.rsvpStatus = newStatus
            return copy
        }
        persistSnapshot(updated)
        statusBanner = "RSVP: \(newStatus.capitalized)"
        _ = sendActionToPhone(WatchCompanionAction(type: .rsvp, eventId: eventId, rsvpStatus: newStatus))
    }

    func toggleTask(eventId: String) {
        WKInterfaceDevice.current().play(.success)
        var updated = snapshot
        var nowCompleted = false
        updated.events = updated.events.map { ev in
            guard ev.id == eventId else { return ev }
            var copy = ev
            copy.isCompleted.toggle()
            nowCompleted = copy.isCompleted
            return copy
        }
        persistSnapshot(updated)
        statusBanner = nowCompleted ? "Task done ✓" : "Task reopened"
        _ = sendActionToPhone(WatchCompanionAction(type: .toggleTask, eventId: eventId))
    }

    func snoozeReminder(eventId: String, minutes: Int = 10) {
        WKInterfaceDevice.current().play(.notification)
        statusBanner = "Snoozed +\(minutes)m"
        _ = sendActionToPhone(WatchCompanionAction(type: .snooze, eventId: eventId, snoozeMinutes: minutes))
    }

    func addQuickEvent(title: String, durationMinutes: Int = 30) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        WKInterfaceDevice.current().play(.success)

        let isTask = trimmed.lowercased().hasPrefix("task:")
        let cleanTitle = isTask
            ? String(trimmed.dropFirst(5)).trimmingCharacters(in: .whitespacesAndNewlines)
            : trimmed
        let finalTitle = cleanTitle.isEmpty ? trimmed : cleanTitle

        let start = Date().addingTimeInterval(5 * 60)
        let end = start.addingTimeInterval(TimeInterval(durationMinutes * 60))
        let localEvent = WatchCalendarEvent(
            id: "watch-local-\(Int(Date().timeIntervalSince1970))",
            title: finalTitle,
            startDate: start,
            endDate: end,
            isAllDay: false,
            location: "",
            platform: isTask ? "TASKS" : "APPLE_ICAL",
            platformLabel: isTask ? "Task" : "Watch",
            rsvpStatus: "GOING",
            isTask: isTask,
            isCompleted: false
        )

        var updated = snapshot
        updated.events.insert(localEvent, at: 0)
        persistSnapshot(updated)
        statusBanner = "Added \"\(finalTitle)\""
        _ = sendActionToPhone(
            WatchCompanionAction(
                type: .quickEvent,
                quickTitle: trimmed,
                durationMinutes: durationMinutes
            )
        )
    }

    @discardableResult
    private func sendActionToPhone(_ action: WatchCompanionAction) -> Bool {
        guard WCSession.isSupported() else { return false }
        let session = WCSession.default
        guard session.activationState == .activated else { return false }
        let payload = action.toMessageDictionary()
        guard !payload.isEmpty else { return false }

        if session.isReachable {
            session.sendMessage(payload, replyHandler: nil, errorHandler: nil)
            return true
        } else {
            session.transferUserInfo(payload)
            return true
        }
    }

    private func ingestContext(_ context: [String: Any]) {
        if let raw = context[WatchCalendarSnapshot.contextPayloadKey] as? String,
           let decoded = WatchCalendarSnapshot.fromJSONString(raw) {
            persistSnapshot(decoded)
            statusBanner = "Synced with iPhone ✓"
        }
    }
}

extension WatchSessionStore: WCSessionDelegate {
    nonisolated func session(
        _ session: WCSession,
        activationDidCompleteWith activationState: WCSessionActivationState,
        error: Error?
    ) {
        let reachable = session.isReachable
        let existingContext = session.receivedApplicationContext
        Task { @MainActor in
            isPhoneReachable = reachable
            if !existingContext.isEmpty {
                ingestContext(existingContext)
            }
        }
    }

    nonisolated func sessionReachabilityDidChange(_ session: WCSession) {
        let reachable = session.isReachable
        Task { @MainActor in
            isPhoneReachable = reachable
        }
    }

    nonisolated func session(_ session: WCSession, didReceiveApplicationContext applicationContext: [String: Any]) {
        Task { @MainActor in
            ingestContext(applicationContext)
        }
    }

    nonisolated func session(_ session: WCSession, didReceiveMessage message: [String: Any]) {
        Task { @MainActor in
            ingestContext(message)
        }
    }
}
