import SwiftUI
import UIKit

/// Adaptive root view supporting iPhone Compact (TabView), Apple Foldable UI (hinge-aware dual-pane
/// with dockable 3rd-panel event inspector), and iPad Tablet (full 3-column NavigationSplitView).
struct CalendarMainView: View {
    @EnvironmentObject private var store: CalendarStore
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    @State private var selectedEventId: String?
    @State private var inspectingSheetEvent: GoldenEvent?
    @State private var editingEvent: GoldenEvent?
    @State private var isNewEventPresented = false
    @State private var isSettingsPresented = false
    @State private var isYearPickerPresented = false
    @State private var openSettingsOnProfileTab = false
    @State private var selectedPhoneTab: Int = 0

    private var selectedEvent: GoldenEvent? {
        store.filteredEvents.first { $0.id == selectedEventId } ?? store.filteredEvents.first
    }

    var body: some View {
        GeometryReader { proxy in
            let formFactor = AppleDeviceLayoutResolver.resolve(
                width: proxy.size.width,
                height: proxy.size.height,
                isRegularHorizontal: horizontalSizeClass == .regular,
                overrideMode: store.layoutOverride
            )

            Group {
                switch formFactor {
                case .iphoneCompact:
                    iphoneCompactView
                case .appleFoldable:
                    appleFoldableWorkspace(size: proxy.size)
                case .ipadTablet:
                    ipadThreeColumnWorkspace
                }
            }
        }
        .sheet(isPresented: $isNewEventPresented) {
            EventEditorSheet(existing: nil, defaultDate: store.selectedDate)
                .environmentObject(store)
        }
        .sheet(item: $editingEvent) { evt in
            EventEditorSheet(existing: evt, defaultDate: evt.startDate)
                .environmentObject(store)
        }
        .sheet(item: $inspectingSheetEvent) { evt in
            NavigationStack {
                EventInspectorContent(event: evt) {
                    inspectingSheetEvent = nil
                    editingEvent = evt
                } onDeleted: {
                    inspectingSheetEvent = nil
                }
                .environmentObject(store)
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Done") { inspectingSheetEvent = nil }
                    }
                }
            }
        }
        .sheet(isPresented: $isSettingsPresented) {
            SettingsAndPasskeysView(initialTab: openSettingsOnProfileTab ? .profile : .all)
                .environmentObject(store)
        }
        .sheet(isPresented: $isYearPickerPresented) {
            YearCalendarPickerSheet(initialDate: store.selectedDate) { picked in
                store.selectDate(picked)
            }
        }
    }

    // MARK: - 1. iPhone Compact View (Native iOS TabView)
    private var iphoneCompactView: some View {
        TabView(selection: $selectedPhoneTab) {
            NavigationStack {
                scheduleListPane(openDetailAsSheet: true)
            }
            .tabItem {
                Label("Schedule", systemImage: "calendar.day.timeline.left")
            }
            .tag(0)

            NavigationStack {
                List {
                    Section("Mini Calendar") {
                        Button {
                            isYearPickerPresented = true
                        } label: {
                            HStack {
                                Label("Year Calendar & Mini Picker", systemImage: "calendar")
                                    .font(.subheadline.weight(.bold))
                                    .foregroundStyle(.orange)
                                Spacer()
                                Text(store.selectedDate.formatted(.dateTime.month(.abbreviated).day().year()))
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.secondary)
                            }
                        }
                        DatePicker(
                            "Date",
                            selection: Binding(get: { store.selectedDate }, set: { store.selectDate($0) }),
                            displayedComponents: [.date]
                        )
                        .datePickerStyle(.graphical)
                        .id(store.dateNavigationNonce)
                    }
                    weatherSectionView(for: store.selectedDate)
                    calendarSourcesSection
                }
                .navigationTitle("Calendar")
                .toolbar {
                    ToolbarItem(placement: .navigationBarLeading) {
                        Button("Today") { store.jumpToToday() }.fontWeight(.bold)
                    }
                    ToolbarItem(placement: .navigationBarTrailing) {
                        Button { isNewEventPresented = true } label: { Image(systemName: "plus.circle.fill") }
                    }
                }
            }
            .tabItem {
                Label("Calendar", systemImage: "calendar")
            }
            .tag(1)

            NavigationStack {
                sevenDayWeatherForecastList
                    .navigationTitle("7-Day Weather")
                    .toolbar {
                        ToolbarItem(placement: .navigationBarTrailing) {
                            Button("Refresh") {
                                Task { await store.refreshLiveWeather(force: true) }
                            }
                        }
                    }
            }
            .tabItem {
                Label("Weather", systemImage: "sun.max.fill")
            }
            .tag(2)

            SettingsAndPasskeysView(initialTab: .profile, embeddedInTab: true)
                .environmentObject(store)
                .tabItem {
                    Label("Profile", systemImage: "person.crop.circle.fill")
                }
                .tag(3)
        }
    }

    // MARK: - 2. Apple Foldable UI (Hinge-Aware Dual-Pane + Dockable 3rd-Panel Inspector)
    private func appleFoldableWorkspace(size: CGSize) -> some View {
        NavigationStack {
            VStack(spacing: 0) {
                // Top Posture & Dock Controls Bar for Apple Foldable
                HStack(spacing: 10) {
                    Label("Apple Foldable Mode", systemImage: "rectangle.split.2x1.fill")
                        .font(.caption.weight(.heavy))
                        .foregroundStyle(.orange)
                    Spacer()
                    Picker("3rd Panel", selection: $store.foldableThirdPanelDock) {
                        ForEach(AppleFoldableThirdPanelDock.allCases) { dock in
                            Text(dock.rawValue).tag(dock)
                        }
                    }
                    .pickerStyle(.menu)
                    .font(.caption.weight(.bold))
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 6)
                .background(Color(.secondarySystemBackground))

                HStack(spacing: 0) {
                    // Left Foldable Half: Profile Header + Mini Calendar + Weather (+ optional Under-Calendar 3rd panel)
                    VStack(spacing: 0) {
                        sidebarListContent
                        if store.foldableThirdPanelDock == .underCalendar, let evt = selectedEvent {
                            Divider()
                            EventInspectorContent(event: evt) { editingEvent = evt } onDeleted: { selectedEventId = nil }
                                .frame(height: max(200, size.height * 0.34))
                        }
                    }
                    .frame(width: max(280, (size.width - 16) * 0.45))

                    // Hinge / Fold Crease Safe Gutter (16pt) so no interactive controls cross the fold seam
                    Rectangle()
                        .fill(Color.secondary.opacity(0.14))
                        .frame(width: 16)
                        .overlay {
                            RoundedRectangle(cornerRadius: 2)
                                .fill(Color.secondary.opacity(0.35))
                                .frame(width: 3, height: 42)
                        }

                    // Right Foldable Half: Schedule (+ optional Right Side 3rd panel)
                    HStack(spacing: 0) {
                        scheduleListPane(openDetailAsSheet: store.foldableThirdPanelDock == .hidden)
                        if store.foldableThirdPanelDock == .rightSide, let evt = selectedEvent {
                            Divider()
                            EventInspectorContent(event: evt) { editingEvent = evt } onDeleted: { selectedEventId = nil }
                                .frame(width: 260)
                        }
                    }
                    .frame(maxWidth: .infinity)
                }

                // Optional Bottom Dock 3rd Panel (Ideal for Foldable Tabletop / Near-Square Split)
                if store.foldableThirdPanelDock == .bottomDock, let evt = selectedEvent {
                    Divider()
                    EventInspectorContent(event: evt) { editingEvent = evt } onDeleted: { selectedEventId = nil }
                        .frame(height: max(190, size.height * 0.28))
                        .background(Color(.systemGroupedBackground))
                }
            }
            .navigationTitle("Golden Calendar")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItemGroup(placement: .navigationBarLeading) {
                    Button("Today") { store.jumpToToday() }.fontWeight(.bold)
                }
                ToolbarItemGroup(placement: .navigationBarTrailing) {
                    Button { isNewEventPresented = true } label: { Image(systemName: "plus.circle.fill") }
                    Button {
                        openSettingsOnProfileTab = false
                        isSettingsPresented = true
                    } label: { Image(systemName: "gearshape.fill") }
                }
            }
        }
    }

    // MARK: - 3. iPad Tablet Full 3-Column Workspace (Sidebar · Schedule · Inline Event Inspector)
    private var ipadThreeColumnWorkspace: some View {
        NavigationSplitView {
            sidebarListContent
                .navigationTitle("Golden Calendar")
        } content: {
            scheduleListPane(openDetailAsSheet: false)
        } detail: {
            if let evt = selectedEvent {
                EventInspectorContent(event: evt) {
                    editingEvent = evt
                } onDeleted: {
                    selectedEventId = nil
                }
            } else {
                ContentUnavailableView(
                    "Select an Event",
                    systemImage: "sun.max.fill",
                    description: Text("Choose any event from your schedule to inspect details, RSVP, open links, or launch Apple Maps.")
                )
            }
        }
        .navigationSplitViewStyle(.balanced)
    }

    // MARK: - Shared Panes
    private var sidebarListContent: some View {
        List {
            // User Profile & Primary Google/Gmail Email right under Golden Calendar
            Section {
                Button {
                    openSettingsOnProfileTab = true
                    isSettingsPresented = true
                } label: {
                    HStack(spacing: 12) {
                        UserAvatarBadgeView(profile: store.userProfile, size: 42)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(store.userProfile.displayName.isEmpty ? "Golden Calendar" : store.userProfile.displayName)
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

            Section("Mini Calendar") {
                Button {
                    isYearPickerPresented = true
                } label: {
                    HStack {
                        Label("Year Calendar & Mini Picker", systemImage: "calendar")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(.orange)
                        Spacer()
                        Text(store.selectedDate.formatted(.dateTime.month(.abbreviated).day().year()))
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.secondary)
                    }
                }
                DatePicker(
                    "Selected Date",
                    selection: Binding(get: { store.selectedDate }, set: { store.selectDate($0) }),
                    displayedComponents: [.date]
                )
                .datePickerStyle(.graphical)
                .id(store.dateNavigationNonce)
            }

            weatherSectionView(for: store.selectedDate)
            calendarSourcesSection
        }
    }

    private func weatherSectionView(for date: Date) -> some View {
        let dayW = store.weather(for: date)
        return Section("Weather · \(date.formatted(.dateTime.weekday(.abbreviated).month(.abbreviated).day()))") {
            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    Image(systemName: dayW.symbolName)
                        .foregroundStyle(dayW.isForecastAvailable ? .orange : .secondary)
                    Text(dayW.locationName)
                        .font(.subheadline.weight(.bold))
                    Spacer()
                    if dayW.isForecastAvailable {
                        Text(dayW.formattedTemp(dayW.currentTempF, useCelsius: store.useCelsius))
                            .font(.headline.weight(.heavy))
                    }
                }
                if dayW.isForecastAvailable {
                    Text("\(dayW.condition) · Low \(dayW.formattedTemp(dayW.morningTempF, useCelsius: store.useCelsius)) · High \(dayW.formattedTemp(dayW.afternoonTempF, useCelsius: store.useCelsius))")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                } else {
                    Text(dayW.condition)
                        .font(.caption.weight(.bold))
                        .foregroundStyle(.orange)
                    Text(dayW.horizonNote)
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                Button("Refresh 7-Day Forecast") {
                    Task { await store.refreshLiveWeather(force: true) }
                }
                .font(.caption.weight(.bold))
            }
        }
    }

    private var sevenDayWeatherForecastList: some View {
        let cal = Calendar.current
        let today = cal.startOfDay(for: Date())
        let days = (0..<7).compactMap { cal.date(byAdding: .day, value: $0, to: today) }
        return List {
            Section("Accurate 7-Day Forecast (\(store.weather.locationName))") {
                ForEach(days, id: \.self) { day in
                    let w = store.weather(for: day)
                    HStack {
                        Image(systemName: w.symbolName).foregroundStyle(.orange)
                        VStack(alignment: .leading) {
                            Text(cal.isDateInToday(day) ? "Today" : day.formatted(.dateTime.weekday(.wide).month(.abbreviated).day()))
                                .font(.subheadline.weight(.bold))
                            Text(w.condition).font(.caption).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text("\(w.formattedTemp(w.morningTempF, useCelsius: store.useCelsius)) / \(w.formattedTemp(w.afternoonTempF, useCelsius: store.useCelsius))")
                            .font(.subheadline.weight(.semibold))
                    }
                }
            }
            Section {
                Text("Future dates beyond 7 days automatically update with live meteorological forecasts once they enter the upcoming 7-day window.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var calendarSourcesSection: some View {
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
                        Circle().fill(platform.tintColor).frame(width: 10, height: 10)
                        Text(platform.displayName).font(.subheadline)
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

    private func scheduleListPane(openDetailAsSheet: Bool) -> some View {
        VStack(spacing: 0) {
            Picker("View Mode", selection: $store.viewMode) {
                ForEach(CalendarViewMode.allCases) { mode in
                    Text(mode.rawValue).tag(mode)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal)
            .padding(.vertical, 8)

            // Selected Date 7-Day Weather Strip
            let selW = store.selectedDateWeather
            HStack(spacing: 8) {
                Image(systemName: selW.symbolName)
                    .foregroundStyle(selW.isForecastAvailable ? .orange : .secondary)
                if selW.isForecastAvailable {
                    Text("\(selW.formattedTemp(selW.currentTempF, useCelsius: store.useCelsius)) · \(selW.condition) · \(selW.locationName)")
                        .font(.caption.weight(.semibold))
                } else {
                    Text(selW.condition)
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(.secondary)
                }
                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 6)

            List {
                if store.filteredEvents.isEmpty {
                    ContentUnavailableView(
                        "No Scheduled Events",
                        systemImage: "calendar.badge.plus",
                        description: Text("Tap + to add an event or sync your iOS Calendars.")
                    )
                } else {
                    ForEach(store.filteredEvents) { evt in
                        EventRowView(
                            event: evt,
                            dayWeather: store.weather(for: evt.startDate),
                            useCelsius: store.useCelsius,
                            isSelected: evt.id == selectedEventId
                        ) {
                            store.toggleTaskCompleted(evt)
                        }
                        .contentShape(Rectangle())
                        .onTapGesture {
                            selectedEventId = evt.id
                            if openDetailAsSheet {
                                inspectingSheetEvent = evt
                            }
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
                Button("Today") { store.jumpToToday() }.fontWeight(.bold)
            }
            ToolbarItemGroup(placement: .navigationBarTrailing) {
                Button { isNewEventPresented = true } label: { Image(systemName: "plus.circle.fill") }
                Button {
                    openSettingsOnProfileTab = false
                    isSettingsPresented = true
                } label: { Image(systemName: "gearshape.fill") }
            }
        }
    }
}

struct UserAvatarBadgeView: View {
    let profile: UserProfileData
    let size: CGFloat

    private var presetGradient: LinearGradient {
        let colors: [Color]
        switch profile.avatarPreset {
        case "INITIALS_BLUE": colors = [.blue, .indigo]
        case "INITIALS_TEAL": colors = [.teal, .mint]
        case "INITIALS_VIOLET": colors = [.purple, .pink]
        case "INITIALS_CORAL": colors = [.red, .orange]
        default: colors = [Color(red: 1.0, green: 0.88, blue: 0.40), .orange, Color(red: 0.90, green: 0.32, blue: 0.0)]
        }
        return LinearGradient(colors: colors, startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    var body: some View {
        Group {
            if let data = profile.avatarImageData, let uiImg = UIImage(data: data) {
                Image(uiImage: uiImg)
                    .resizable()
                    .scaledToFill()
            } else if profile.avatarPreset != "GOLDEN_SUN" {
                ZStack {
                    Circle().fill(presetGradient)
                    Text(profile.initials)
                        .font(.system(size: size * 0.4, weight: .heavy))
                        .foregroundStyle(.white)
                }
            } else {
                ZStack {
                    Circle().fill(presetGradient)
                    Image(systemName: "sun.max.fill")
                        .foregroundStyle(.white)
                        .font(.system(size: size * 0.48, weight: .bold))
                }
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
    }
}

private struct EventRowView: View {
    let event: GoldenEvent
    let dayWeather: DailyWeather
    let useCelsius: Bool
    let isSelected: Bool
    let onToggleTask: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            RoundedRectangle(cornerRadius: 3)
                .fill(event.platform.tintColor)
                .frame(width: 4, height: 50)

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
                HStack(spacing: 8) {
                    Text(event.isAllDay ? "All day" : event.startDate.formatted(date: .abbreviated, time: .shortened))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    if dayWeather.isForecastAvailable {
                        Text("· \(dayWeather.formattedTemp(dayWeather.afternoonTempF, useCelsius: useCelsius))")
                            .font(.caption)
                            .foregroundStyle(.orange)
                    }
                }
                if !event.location.isEmpty {
                    Text("📍 \(event.location)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .padding(.vertical, 4)
    }
}

private struct EventInspectorContent: View {
    @EnvironmentObject private var store: CalendarStore
    let event: GoldenEvent
    let onEdit: () -> Void
    let onDeleted: () -> Void

    var body: some View {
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
                Text(event.title).font(.title3.weight(.heavy))
                Text("\(event.startDate.formatted(date: .complete, time: .shortened)) – \(event.endDate.formatted(date: .omitted, time: .shortened))")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                if !event.notes.isEmpty { Text(event.notes).font(.body) }
            }

            if event.hasMapLocation {
                Section("Location & Mini Map") {
                    EventMiniMapView(event: event)
                        .listRowInsets(EdgeInsets(top: 6, leading: 0, bottom: 6, trailing: 0))
                        .listRowBackground(Color.clear)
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
                if event.hasMapLocation {
                    Button {
                        openInPreferredMapsApp(for: event)
                    } label: {
                        Label("Open in Google Maps / Maps", systemImage: "map.fill")
                    }
                    if let appleURL = event.appleMapsURL {
                        Link(destination: appleURL) {
                            Label("Open in Apple Maps", systemImage: "location.fill")
                        }
                    }
                    if let gmapsWeb = event.googleMapsWebURL {
                        Link(destination: gmapsWeb) {
                            Label("Open in Google Maps (Web)", systemImage: "globe")
                        }
                    }
                }
                Button("Edit Event", action: onEdit)
                Button("Delete Event", role: .destructive) {
                    store.deleteEvent(event)
                    onDeleted()
                }
            }
        }
        .navigationTitle("Event Details")
        .navigationBarTitleDisplayMode(.inline)
    }
}
