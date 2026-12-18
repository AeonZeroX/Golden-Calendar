import SwiftUI

struct WatchContentView: View {
    @EnvironmentObject private var sessionStore: WatchSessionStore
    @Binding var showQuickAdd: Bool

    private let accent = Color(red: 1.0, green: 0.45, blue: 0.16)

    var body: some View {
        let snapshot = sessionStore.snapshot
        let nextUp = snapshot.nextUpcomingEvent()
        let remaining = snapshot.events.filter { $0.id != nextUp?.id }.prefix(12)

        NavigationStack {
            List {
                // Header: Golden Calendar + Companion Status + Live Weather
                Section {
                    VStack(alignment: .leading, spacing: 4) {
                        HStack(spacing: 5) {
                            Image(systemName: "sun.max.fill")
                                .foregroundStyle(.orange)
                                .font(.caption.bold())
                            Text("GOLDEN CALENDAR")
                                .font(.caption2.weight(.heavy))
                                .foregroundStyle(accent)
                        }
                        Text(sessionStore.isPhoneReachable ? "watchOS · Paired with iPhone" : "watchOS Companion")
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundStyle(.secondary)

                        if snapshot.showWeatherOnComplication {
                            HStack(spacing: 4) {
                                Image(systemName: snapshot.weather.symbolName)
                                    .foregroundStyle(.yellow)
                                    .font(.caption2)
                                Text("\(snapshot.weather.tempDisplay) · \(snapshot.weather.location.split(separator: ",").first.map(String.init) ?? snapshot.weather.location)")
                                    .font(.caption2.weight(.semibold))
                                    .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.25))
                                    .lineLimit(1)
                            }
                        }

                        if let banner = sessionStore.statusBanner, !banner.isEmpty {
                            Text(banner)
                                .font(.system(size: 10, weight: .semibold))
                                .foregroundStyle(.teal)
                                .lineLimit(2)
                        }
                    }
                    .listRowBackground(Color.clear)
                }

                // Glanceable UP NEXT Countdown Card
                if let next = nextUp {
                    Section {
                        NavigationLink {
                            WatchEventDetailView(event: next)
                        } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                HStack {
                                    Text("UP NEXT · \(snapshot.formatCountdownLabel(for: next))")
                                        .font(.system(size: 10, weight: .heavy))
                                        .foregroundStyle(accent)
                                    Spacer()
                                    Text(next.platformLabel)
                                        .font(.system(size: 9, weight: .bold))
                                        .foregroundStyle(.secondary)
                                }
                                Text(next.title)
                                    .font(.footnote.weight(.bold))
                                    .foregroundStyle(.white)
                                    .lineLimit(2)
                                Text(next.location.isEmpty ? next.timeRangeLabel : "\(next.timeRangeLabel) · \(next.location)")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                            .padding(.vertical, 4)
                        }
                    }
                } else {
                    Section {
                        VStack(spacing: 6) {
                            Image(systemName: "sun.max.fill")
                                .foregroundStyle(.orange)
                            Text("All clear today")
                                .font(.footnote.weight(.bold))
                            Text("Open Golden Calendar on iPhone or tap + Quick Add.")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                                .multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 6)
                    }
                }

                // Upcoming Events & 1-Tap Task Check-Off
                if !remaining.isEmpty {
                    Section("Today & Upcoming") {
                        ForEach(Array(remaining)) { ev in
                            if ev.isTask {
                                Toggle(isOn: Binding(
                                    get: { ev.isCompleted },
                                    set: { _ in sessionStore.toggleTask(eventId: ev.id) }
                                )) {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(ev.title)
                                            .font(.caption.weight(.semibold))
                                            .strikethrough(ev.isCompleted)
                                            .lineLimit(1)
                                        Text(ev.isCompleted ? "Completed ✓" : "Task · \(ev.timeRangeLabel)")
                                            .font(.system(size: 10))
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                .tint(.teal)
                            } else {
                                NavigationLink {
                                    WatchEventDetailView(event: ev)
                                } label: {
                                    VStack(alignment: .leading, spacing: 3) {
                                        HStack {
                                            Circle()
                                                .fill(platformColor(ev.platform))
                                                .frame(width: 6, height: 6)
                                            Text(ev.platformLabel)
                                                .font(.system(size: 9, weight: .bold))
                                                .foregroundStyle(.secondary)
                                            Spacer()
                                            Text(ev.rsvpStatus)
                                                .font(.system(size: 9, weight: .bold))
                                                .foregroundStyle(accent)
                                        }
                                        Text(ev.title)
                                            .font(.caption.weight(.semibold))
                                            .lineLimit(2)
                                        Text(ev.timeRangeLabel)
                                            .font(.system(size: 10))
                                            .foregroundStyle(.secondary)
                                    }
                                    .padding(.vertical, 2)
                                }
                            }
                        }
                    }
                }

                // Quick Add & Sync Controls
                Section {
                    Button {
                        showQuickAdd = true
                    } label: {
                        Label("Quick Add", systemImage: "plus.circle.fill")
                            .font(.footnote.weight(.bold))
                    }
                    .tint(accent)

                    Button {
                        sessionStore.requestSyncFromPhone()
                    } label: {
                        Label("Sync with iPhone", systemImage: "arrow.triangle.2.circlepath")
                            .font(.footnote.weight(.semibold))
                    }
                }
            }
            .navigationTitle("Golden")
            .sheet(isPresented: $showQuickAdd) {
                WatchQuickAddView(isPresented: $showQuickAdd)
            }
        }
    }

    private func platformColor(_ platform: String) -> Color {
        switch platform {
        case "GOOGLE_CALENDAR": return .blue
        case "MICROSOFT": return .cyan
        case "FACEBOOK": return .indigo
        case "INSTAGRAM": return .pink
        case "THREADS": return .purple
        case "TASKS": return .teal
        default: return .orange
        }
    }
}

struct WatchEventDetailView: View {
    @EnvironmentObject private var sessionStore: WatchSessionStore
    @Environment(\.dismiss) private var dismiss

    let event: WatchCalendarEvent

    var body: some View {
        let currentEvent = sessionStore.snapshot.events.first(where: { $0.id == event.id }) ?? event

        List {
            Section {
                VStack(alignment: .leading, spacing: 4) {
                    Text(currentEvent.platformLabel.uppercased())
                        .font(.system(size: 10, weight: .heavy))
                        .foregroundStyle(.orange)
                    Text(currentEvent.title)
                        .font(.headline)
                    Text(currentEvent.timeRangeLabel)
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                    if !currentEvent.location.isEmpty {
                        Label(currentEvent.location, systemImage: "mappin.and.ellipse")
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                }
            }

            Section("Wrist RSVP") {
                Button {
                    sessionStore.updateRsvp(eventId: currentEvent.id, newStatus: "GOING")
                } label: {
                    Label(
                        currentEvent.rsvpStatus == "GOING" ? "Going ✓" : "RSVP: Going",
                        systemImage: "checkmark.circle.fill"
                    )
                }
                .tint(currentEvent.rsvpStatus == "GOING" ? .teal : .secondary)

                HStack(spacing: 6) {
                    Button("Maybe") {
                        sessionStore.updateRsvp(eventId: currentEvent.id, newStatus: "MAYBE")
                    }
                    .buttonStyle(.bordered)
                    .tint(currentEvent.rsvpStatus == "MAYBE" ? .orange : .gray)

                    Button("Decline") {
                        sessionStore.updateRsvp(eventId: currentEvent.id, newStatus: "DECLINED")
                    }
                    .buttonStyle(.bordered)
                    .tint(currentEvent.rsvpStatus == "DECLINED" ? .red : .gray)
                }
            }

            Section("Actions") {
                Button {
                    sessionStore.snoozeReminder(eventId: currentEvent.id, minutes: 10)
                    dismiss()
                } label: {
                    Label("Snooze +10 min", systemImage: "zzz")
                }

                if let mapsURL = currentEvent.mapsURL {
                    Link(destination: mapsURL) {
                        Label("Navigate in Maps", systemImage: "map.fill")
                    }
                }
            }
        }
        .navigationTitle("Event")
    }
}

struct WatchQuickAddView: View {
    @EnvironmentObject private var sessionStore: WatchSessionStore
    @Binding var isPresented: Bool
    @State private var customTitle: String = ""

    var body: some View {
        NavigationStack {
            List {
                Section("Dictate or Type") {
                    TextField("Speak event or Task: …", text: $customTitle)
                    if !customTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        Button {
                            sessionStore.addQuickEvent(title: customTitle, durationMinutes: 30)
                            customTitle = ""
                            isPresented = false
                        } label: {
                            Label("Add Event", systemImage: "checkmark.circle.fill")
                        }
                        .tint(.orange)
                    }
                }

                Section("1-Tap Presets") {
                    Button("+15m Focus Block") {
                        sessionStore.addQuickEvent(title: "Focus Block", durationMinutes: 15)
                        isPresented = false
                    }
                    Button("+30m Quick Meeting") {
                        sessionStore.addQuickEvent(title: "Quick Sync", durationMinutes: 30)
                        isPresented = false
                    }
                    Button("+ Quick Wrist Task") {
                        sessionStore.addQuickEvent(title: "Task: Follow up from Watch", durationMinutes: 15)
                        isPresented = false
                    }
                }
            }
            .navigationTitle("Quick Add")
        }
    }
}
