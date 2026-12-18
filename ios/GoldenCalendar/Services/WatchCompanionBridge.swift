import Foundation
import SwiftUI
#if canImport(WatchConnectivity)
import WatchConnectivity
#endif

/// WatchConnectivity companion bridge between Golden Calendar on iOS and the watchOS Companion App.
/// - iOS -> Apple Watch: pushes upcoming 72-hour events, tasks, ZIP/location-linked weather, and watchOS settings
///   via `WCSession.updateApplicationContext` plus shared App Group storage.
/// - Apple Watch -> iOS: receives 1-tap wrist RSVPs, task check-offs, quick-add events/tasks, +10m snoozes,
///   and manual sync pings via `WCSessionDelegate`.
@MainActor
final class WatchCompanionBridge: NSObject, ObservableObject {
    @Published var isSupported: Bool = false
    @Published var isPaired: Bool = false
    @Published var isWatchAppInstalled: Bool = false
    @Published var isReachable: Bool = false
    @Published var syncedEventsCount: Int = 0
    @Published var lastSyncedLabel: String = "Ready to pair with watchOS Companion App"

    var onReceiveAction: ((WatchCompanionAction) -> Void)?

    override init() {
        super.init()
        #if canImport(WatchConnectivity)
        isSupported = WCSession.isSupported()
        if isSupported {
            let session = WCSession.default
            session.delegate = self
            session.activate()
        }
        #endif
    }

    func pushSnapshot(_ snapshot: WatchCalendarSnapshot) {
        syncedEventsCount = snapshot.events.count
        guard let json = snapshot.toJSONString() else { return }

        if let shared = UserDefaults(suiteName: WatchCalendarSnapshot.appGroupId) {
            shared.set(json, forKey: WatchCalendarSnapshot.storageKey)
        }

        let timeLabel = Date().formatted(date: .omitted, time: .shortened)
        #if canImport(WatchConnectivity)
        if WCSession.isSupported() {
            let session = WCSession.default
            refreshSessionFlags(session)
            if session.activationState == .activated {
                do {
                    try session.updateApplicationContext([WatchCalendarSnapshot.contextPayloadKey: json])
                    if session.isPaired && session.isWatchAppInstalled {
                        lastSyncedLabel = "Synced \(snapshot.events.count) items to Apple Watch · \(timeLabel)"
                    } else if session.isPaired {
                        lastSyncedLabel = "Queued (\(snapshot.events.count) items) · install Golden Calendar on Apple Watch"
                    } else {
                        lastSyncedLabel = "watchOS companion bridge ready (\(snapshot.events.count) items staged)"
                    }
                    return
                } catch {
                    lastSyncedLabel = "Queued (\(snapshot.events.count) items) · will sync when Apple Watch connects"
                    return
                }
            }
        }
        #endif
        lastSyncedLabel = "watchOS companion bridge ready (\(snapshot.events.count) items staged)"
    }

    #if canImport(WatchConnectivity)
    private func refreshSessionFlags(_ session: WCSession) {
        isPaired = session.isPaired
        isWatchAppInstalled = session.isWatchAppInstalled
        isReachable = session.isReachable
    }
    #endif
}

#if canImport(WatchConnectivity)
extension WatchCompanionBridge: WCSessionDelegate {
    nonisolated func session(
        _ session: WCSession,
        activationDidCompleteWith activationState: WCSessionActivationState,
        error: Error?
    ) {
        Task { @MainActor in
            refreshSessionFlags(session)
        }
    }

    nonisolated func sessionDidBecomeInactive(_ session: WCSession) {}

    nonisolated func sessionDidDeactivate(_ session: WCSession) {
        session.activate()
    }

    nonisolated func sessionWatchStateDidChange(_ session: WCSession) {
        Task { @MainActor in
            refreshSessionFlags(session)
        }
    }

    nonisolated func sessionReachabilityDidChange(_ session: WCSession) {
        Task { @MainActor in
            refreshSessionFlags(session)
        }
    }

    nonisolated func session(_ session: WCSession, didReceiveMessage message: [String: Any]) {
        guard let action = WatchCompanionAction.fromMessageDictionary(message) else { return }
        Task { @MainActor in
            onReceiveAction?(action)
        }
    }

    nonisolated func session(_ session: WCSession, didReceiveUserInfo userInfo: [String: Any] = [:]) {
        guard let action = WatchCompanionAction.fromMessageDictionary(userInfo) else { return }
        Task { @MainActor in
            onReceiveAction?(action)
        }
    }
}
#endif
