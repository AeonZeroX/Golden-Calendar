import SwiftUI

struct CalendarMainView: View {
    @EnvironmentObject private var store: CalendarStore
    @State private var inspectingEvent: GoldenEvent?
    @State private var editingEvent: GoldenEvent?
    @State private var isNewEventPresented = false
    @State private var isSettingsPresented = false

    private let goldenGradient = LinearGradient(
        colors: [Color(red: 1.0, green: 0.88, blue: 0.40), Color(red: 1.0, green: 0.63, blue: 0.0), Color(red: 0.90, green: 0.32, blue: 0.0)],
        startPoint: .topLeading,
        endPoint: .bottomTrailing
    )

    var body: some View {
        NavigationSplitView {
            sidebarContent
        } detail: {
            scheduleContent
        }
        .sheet(isPresented: $isNewEventPresented) {
            EventEditorSheet(existing: nil, defaultDate: store.selectedDate)
                .environmentObject(store)
        }
        .sheet(item: $editingEvent) { evt in
            EventEditorSheet(existing: evt, defaultDate: evt.startDate)
                .environmentObject(store)
        }
        .sheet(item: $inspectingEvent) { evt in
            EventDetailSheet(event: evt) {
                inspectingEvent = nil
                editingEvent = evt
            }
            .environmentObject(store)
        }
        .sheet(isPresented: $isSettingsPresented) {
            SettingsAndPasskeysView()
                .environmentObject(store)
        }
    }

    private var sidebarContent: some View {
        List {
            // Primary Account / Google Gmail Header right beneath Golden Calendar
            Section {
                Button {
                    isSettingsPresented = true
                } label: {
                    HStack(spacing: 12) {
                        ZStack {
                            Circle()
                                .fill(goldenGradient)
                                .frame(width: 40, height: 40)
                            Image(systemName: "sun.max.fill")
                                .foregroundStyle(.white)
                                .font(.system(size: 19, weight: .bold))
                        }
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Golden Calendar")
                                .font(.headline.weight(.heavy))
                                .foregroundStyle(.primary)
                            let primary = store.primaryAccountDisplay
                            Text(primary.hasAccount ? primary.email : primary.providerBadge)
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(primary.isGoogleGmail ? Color.blue : Color.secondary)
                                .lineLimit(1)
                            if primary.hasAccount {
                                Text("\(primary.providerBadge) · Primary")
                                    .font(.caption2.weight(.bold))
                                    .padding(.horizontal, 7)
                                    .padding(.vertical, 2)
                                    .background(primary.isGoogleGmail ? Color.blue.opacity(0.14) : Color.orange.opacity(0.16))
                                    .foregroundStyle(primary.isGoogleGmail ? Color.blue : Color.orange)
                                    .clipShape(Capsule())
                            }
                        }
                    }
                    .padding(.vertical, 4)
                }
            }

            // Interactive Mini Calendar synced with Today button
            Section("Calendar") {
                DatePicker(
                    "Selected Date",
                    selection: Binding(
                        get: { store.selectedDate },
                        set: { store.selectDate($0) }
                    ),
                    displayedComponents: [.date]
                )
                .datePickerStyle(.graphical)
                .id(store.dateNavigationNonce)
            }

            // Live Hourly Weather Card
            Section("Live Weather") {
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        Image(systemName: store.weather.symbolName)
                            .foregroundStyle(.orange)
                        Text(store.weather.locationName)
                            .font(.subheadline.weight(.bold))
                        Spacer()
                        Text(store.weather.formattedTemp(store.weather.currentTempF, useCelsius: store.useCelsius))
                            .font(.headline.weight(.heavy))
                    }
                    Text("\(store.weather.condition) · Morn \(store.weather.formattedTemp(store.weather.morningTempF, useCelsius: store.useCelsius)) · High \(store.weather.formattedTemp(store.weather.afternoonTempF, useCelsius: store.useCelsius))")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    Button("Refresh Live Weather") {
                        Task { await store.refreshLiveWeather(force: true) }
                    }
                    .font(.caption.weight(.bold))
                }
            }

            // Calendar & Social Filters
            Section("Calendars & Socials") {
                ForEach(GoldenPlatform.allCases) { platform in
                    Toggle(isOn: Binding(
                        get: { store.enabledPlatforms.contains(platform) },
                        set: { enabled in
                            if enabled { store.enabledPlatforms.insert(platform) }
                            else { store.enabledPlatforms.remove(platform) }
                        }
                    )) {
                        HStack(spacing: 8) {
                            Circle()
                                .fill(platform.tintColor)
                                .frame(width: 10, height: 10)
                            Text(platform.displayName)
                                .font(.subheadline)
                        }
                    }
                }
                Button {
                    Task { await store.syncAppleEventKitCalendars() }
                } label: {
                    Label("Sync iOS / iCloud Calendars", systemImage: "arrow.triangle.2.circlepath")
                        .font(.subheadline.weight(.semibold))
                }
            }
        }
        .navigationTitle("Golden Calendar")
    }

    private var scheduleContent: some View {
        VStack(spacing: 0) {
            Picker("View Mode", selection: $store.viewMode) {
                ForEach(CalendarViewMode.allCases) { mode in
                    Text(mode.rawValue).tag(mode)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal)
            .padding(.vertical, 8)

            List {
                if store.filteredEvents.isEmpty {
                    ContentUnavailableView(
                        "No Scheduled Events",
                        systemImage: "calendar.badge.plus",
                        description: Text("Tap + to add an event or sync your iOS Calendars.")
                    )
                } else {
                    ForEach(store.filteredEvents) { evt in
                        EventRowView(event: evt) {
                            store.toggleTaskCompleted(evt)
                        }
                        .contentShape(Rectangle())
                        .onTapGesture {
                            inspectingEvent = evt
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
            .searchable(text: $store.searchQuery, prompt: "Search events, #tags, locations")
        }
        .navigationTitle(store.selectedDate.formatted(.dateTime.month(.abbreviated).day().year()))
        .toolbar {
            ToolbarItemGroup(placement: .navigationBarLeading) {
                Button("Today") {
                    store.jumpToToday()
                }
                .fontWeight(.bold)
            }
            ToolbarItemGroup(placement: .navigationBarTrailing) {
                Button {
                    isNewEventPresented = true
                } label: {
                    Image(systemName: "plus.circle.fill")
                }
                Button {
                    isSettingsPresented = true
                } label: {
                    Image(systemName: "gearshape.fill")
                }
            }
        }
    }
}

private struct EventRowView: View {
    let event: GoldenEvent
    let onToggleTask: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            RoundedRectangle(cornerRadius: 3)
                .fill(event.platform.tintColor)
                .frame(width: 4, height: 48)

            if event.isTask {
                Button(action: onToggleTask) {
                    Image(systemName: event.isCompleted ? "checkmark.circle.fill" : "circle")
                        .foregroundStyle(event.isCompleted ? .teal : .secondary)
                        .font(.title3)
                }
                .buttonStyle(.plain)
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(event.title)
                        .font(.subheadline.weight(.bold))
                        .strikethrough(event.isCompleted)
                    Spacer()
                    Text(event.platform.shortLabel)
                        .font(.caption2.weight(.heavy))
                        .padding(.horizontal, 7)
                        .padding(.vertical, 2)
                        .background(event.platform.tintColor.opacity(0.18))
                        .foregroundStyle(event.platform.tintColor)
                        .clipShape(Capsule())
                }
                Text(event.isAllDay ? "All day" : "\(event.startDate.formatted(date: .abbreviated, time: .shortened))")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                if !event.location.isEmpty {
                    Text("📍 \(event.location)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if !event.tags.isEmpty {
                    Text(event.tags.joined(separator: " "))
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.orange)
                }
            }
        }
        .padding(.vertical, 4)
    }
}

private struct EventDetailSheet: View {
    @EnvironmentObject private var store: CalendarStore
    @Environment(\.dismiss) private var dismiss
    let event: GoldenEvent
    let onEdit: () -> Void

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    HStack {
                        Text(event.platform.displayName)
                            .font(.caption.weight(.bold))
                            .padding(.horizontal, 10)
                            .padding(.vertical, 4)
                            .background(event.platform.tintColor.opacity(0.18))
                            .foregroundStyle(event.platform.tintColor)
                            .clipShape(Capsule())
                        Spacer()
                        Text(event.rsvpStatus.label)
                            .font(.caption.weight(.bold))
                            .foregroundStyle(.secondary)
                    }
                    Text(event.title)
                        .font(.title3.weight(.heavy))
                    Text("\(event.startDate.formatted(date: .complete, time: .shortened)) – \(event.endDate.formatted(date: .omitted, time: .shortened))")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    if !event.notes.isEmpty {
                        Text(event.notes)
                            .font(.body)
                    }
                }

                Section("RSVP") {
                    Picker("RSVP", selection: Binding(
                        get: { event.rsvpStatus },
                        set: { store.updateRsvp(event, status: $0) }
                    )) {
                        ForEach(RsvpStatus.allCases, id: \.self) { status in
                            Text(status.label).tag(status)
                        }
                    }
                    .pickerStyle(.segmented)
                }

                Section("Actions & Links") {
                    Link(destination: event.resolvedExternalURL) {
                        Label("Open in \(event.platform.shortLabel)", systemImage: "arrow.up.right.square")
                    }
                    if let mapsUrl = event.resolvedMapsURL {
                        Link(destination: mapsUrl) {
                            Label("Directions in Apple Maps (\(event.location))", systemImage: "map.fill")
                        }
                    }
                    Button("Edit Event", action: onEdit)
                    Button("Delete Event", role: .destructive) {
                        store.deleteEvent(event)
                        dismiss()
                    }
                }
            }
            .navigationTitle("Event Details")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}
