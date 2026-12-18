import PhotosUI
import SwiftUI

enum SettingsActiveTab: String, CaseIterable, Identifiable {
    case all = "All Settings"
    case profile = "Profile"

    var id: String { rawValue }
}

struct SettingsAndPasskeysView: View {
    @EnvironmentObject private var store: CalendarStore
    @Environment(\.dismiss) private var dismiss

    var initialTab: SettingsActiveTab = .all
    var embeddedInTab: Bool = false

    @State private var activeTab: SettingsActiveTab = .all
    @State private var selectedPasskeyProvider: PasskeyProviderSystem = .appleICloud
    @State private var purgeVerifyInput: String = ""
    @State private var weatherLocationInput: String = ""
    @State private var selectedPhotoItem: PhotosPickerItem?

    @State private var draftDisplayName: String = ""
    @State private var draftUsername: String = ""
    @State private var draftEmail: String = ""
    @State private var draftBio: String = ""
    @State private var draftPhone: String = ""
    @State private var draftLocation: String = ""
    @State private var draftAvatarPreset: String = "GOLDEN_SUN"
    @State private var draftAvatarData: Data? = nil

    private let avatarPresets: [(key: String, label: String)] = [
        ("GOLDEN_SUN", "Golden Sun"),
        ("INITIALS_GOLD", "Gold Initials"),
        ("INITIALS_BLUE", "Ocean Blue"),
        ("INITIALS_TEAL", "Emerald Teal"),
        ("INITIALS_VIOLET", "Royal Violet"),
        ("INITIALS_CORAL", "Sunrise Coral")
    ]

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("Section", selection: $activeTab) {
                    ForEach(SettingsActiveTab.allCases) { tab in
                        Text(tab.rawValue).tag(tab)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal)
                .padding(.vertical, 8)

                if activeTab == .profile {
                    profileTabForm
                } else {
                    allSettingsForm
                }
            }
            .navigationTitle(activeTab == .profile ? "Your Profile" : "Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if !embeddedInTab {
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Done") { dismiss() }
                    }
                }
            }
            .onAppear {
                activeTab = initialTab
                syncDraftFromStore()
            }
            .onChange(of: selectedPhotoItem) { _, newItem in
                guard let newItem else { return }
                Task {
                    if let data = try? await newItem.loadTransferable(type: Data.self) {
                        draftAvatarData = data
                    }
                }
            }
        }
    }

    private func syncDraftFromStore() {
        draftDisplayName = store.userProfile.displayName
        draftUsername = store.userProfile.username
        draftEmail = store.userProfile.email.isEmpty ? store.googleEmail : store.userProfile.email
        draftBio = store.userProfile.bio
        draftPhone = store.userProfile.phoneNumber
        draftLocation = store.userProfile.location
        draftAvatarPreset = store.userProfile.avatarPreset
        draftAvatarData = store.userProfile.avatarImageData
        weatherLocationInput = store.weatherZipCode.isEmpty ? store.weatherLocationName : store.weatherZipCode
    }

    private var profileTabForm: some View {
        let previewProfile = UserProfileData(
            displayName: draftDisplayName,
            username: draftUsername,
            email: draftEmail,
            bio: draftBio,
            phoneNumber: draftPhone,
            location: draftLocation,
            avatarPreset: draftAvatarPreset,
            avatarImageData: draftAvatarData
        )
        return Form {
            Section("Profile Picture") {
                HStack(spacing: 16) {
                    UserAvatarBadgeView(profile: previewProfile, size: 72)
                    VStack(alignment: .leading, spacing: 6) {
                        Text(draftDisplayName.isEmpty ? "Golden Calendar User" : draftDisplayName)
                            .font(.headline.weight(.bold))
                        Text(draftEmail.isEmpty ? "Add your email below" : draftEmail)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        HStack(spacing: 10) {
                            PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                                Label("Choose Photo", systemImage: "photo.on.rectangle.angled")
                                    .font(.caption.weight(.bold))
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(.orange)

                            if draftAvatarData != nil {
                                Button("Clear", role: .destructive) {
                                    draftAvatarData = nil
                                }
                                .font(.caption)
                            }
                        }
                    }
                }
                .padding(.vertical, 4)

                Picker("Avatar Style Preset", selection: $draftAvatarPreset) {
                    ForEach(avatarPresets, id: \.key) { preset in
                        Text(preset.label).tag(preset.key)
                    }
                }
                .onChange(of: draftAvatarPreset) { _, _ in
                    draftAvatarData = nil
                }
            }

            Section("Account Details") {
                TextField("Display Name", text: $draftDisplayName)
                TextField("Username / Handle", text: $draftUsername)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                TextField("Primary Email (shown in sidebar)", text: $draftEmail)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                TextField("Bio / Role / Title", text: $draftBio, axis: .vertical)
                    .lineLimit(2...4)
                TextField("Phone Number", text: $draftPhone)
                    .keyboardType(.phonePad)
                TextField("Home City / Location", text: $draftLocation)
            }

            Section {
                Button {
                    store.updateUserProfile(previewProfile)
                } label: {
                    Label("Save Profile Changes", systemImage: "checkmark.circle.fill")
                        .frame(maxWidth: .infinity)
                        .fontWeight(.bold)
                }
                .buttonStyle(.borderedProminent)
                .tint(.orange)
            }
        }
    }

    private var allSettingsForm: some View {
        Form {
            // Section 1: Theme, Scale & Apple Device Layout (iPhone / Foldable / iPad)
            Section("1 · Appearance & Apple Device Views") {
                Picker("Theme Mode", selection: $store.themeMode) {
                    ForEach(AppThemeMode.allCases) { mode in
                        Text(mode.rawValue).tag(mode)
                    }
                }
                .pickerStyle(.segmented)
                .onChange(of: store.themeMode) { _, _ in store.persist() }

                Picker("Device Layout", selection: $store.layoutOverride) {
                    ForEach(AppleLayoutOverride.allCases) { ov in
                        Text(ov.rawValue).tag(ov)
                    }
                }
                .onChange(of: store.layoutOverride) { _, _ in store.persist() }

                Picker("Foldable 3rd-Panel Dock", selection: $store.foldableThirdPanelDock) {
                    ForEach(AppleFoldableThirdPanelDock.allCases) { dock in
                        Text(dock.rawValue).tag(dock)
                    }
                }
                .onChange(of: store.foldableThirdPanelDock) { _, _ in store.persist() }

                VStack(alignment: .leading) {
                    Text("Display Scale: \(Int(store.uiScaleFactor * 100))%")
                        .font(.subheadline.weight(.semibold))
                    Slider(value: $store.uiScaleFactor, in: 0.85...1.30, step: 0.05) { _ in
                        store.persist()
                    }
                }

                Toggle("Celsius (°C) Weather", isOn: $store.useCelsius)
                    .onChange(of: store.useCelsius) { _, _ in store.persist() }

                Toggle("Sync Calendar Day-to-Day Weather (7-Day Window)", isOn: $store.syncDayToDayCalendarWeather)
                    .onChange(of: store.syncDayToDayCalendarWeather) { _, _ in store.persist() }

                HStack {
                    TextField("ZIP Code or City (e.g. 94107, Austin TX)", text: $weatherLocationInput)
                        .autocorrectionDisabled()
                    Button("Update") {
                        Task { await store.updateWeatherLocation(query: weatherLocationInput) }
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(.orange)
                }
                Text("Linked Location: \(store.weatherLocationName)")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }

            // Section 2: Primary Account (Google / Gmail) & Social Accounts
            Section("2 · Primary Account (Google / Gmail) & Socials") {
                TextField("Google / Gmail Email (shown in sidebar)", text: $store.googleEmail)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                TextField("Microsoft 365 / Outlook Email", text: $store.microsoftEmail)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                TextField("Apple iCloud Email", text: $store.appleEmail)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                TextField("Facebook Handle", text: $store.facebookHandle)
                    .textInputAutocapitalization(.never)
                TextField("Instagram Handle", text: $store.instagramHandle)
                    .textInputAutocapitalization(.never)
                TextField("Threads Handle", text: $store.threadsHandle)
                    .textInputAutocapitalization(.never)

                Button("Save Accounts & Refresh Sidebar") {
                    store.persist()
                    store.statusBanner = "Saved primary account settings ✓"
                }
                .fontWeight(.bold)
            }

            // Section 3: Native Passkeys (Apple · Google · 1Password) + First-Time Guide
            Section("3 · Passkeys (Apple · Google · 1Password)") {
                Picker("Passkey Provider", selection: $selectedPasskeyProvider) {
                    ForEach(PasskeyProviderSystem.allCases) { system in
                        Text(system.shortBadge).tag(system)
                    }
                }
                .pickerStyle(.segmented)

                VStack(alignment: .leading, spacing: 4) {
                    Text(selectedPasskeyProvider.displayName)
                        .font(.headline)
                    Text(selectedPasskeyProvider.tagline)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    Text("Relying Party: \(ApplePasskeyService.relyingPartyId)")
                        .font(.caption2.monospaced())
                        .foregroundStyle(.teal)
                }

                HStack {
                    Button {
                        Task { await store.createSystemPasskey(provider: selectedPasskeyProvider) }
                    } label: {
                        Label("Create \(selectedPasskeyProvider.shortBadge) Passkey", systemImage: "person.badge.key.fill")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(.teal)

                    Button {
                        Task { await store.signInSystemPasskey(provider: selectedPasskeyProvider) }
                    } label: {
                        Text("Sign In")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                }

                DisclosureGroup("First-Time Setup Steps (\(selectedPasskeyProvider.displayName))") {
                    VStack(alignment: .leading, spacing: 8) {
                        ForEach(Array(selectedPasskeyProvider.firstTimeSteps.enumerated()), id: \.offset) { idx, step in
                            HStack(alignment: .top, spacing: 8) {
                                Text("\(idx + 1).")
                                    .font(.caption.weight(.heavy))
                                    .foregroundStyle(.orange)
                                Text(step)
                                    .font(.caption)
                                    .foregroundStyle(.primary)
                            }
                        }
                    }
                    .padding(.vertical, 4)
                }

                if !store.passkeys.isEmpty {
                    ForEach(store.passkeys) { pk in
                        VStack(alignment: .leading, spacing: 2) {
                            Text("\(pk.provider.displayName) (\(pk.accountLabel))")
                                .font(.caption.weight(.bold))
                            Text("RP: \(pk.rpId) · Saved \(pk.createdAt.formatted(date: .abbreviated, time: .shortened))")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }

            // Section 4: watchOS Companion App (Apple Watch)
            Section("4 · watchOS Companion App (Apple Watch)") {
                VStack(alignment: .leading, spacing: 4) {
                    Label(
                        store.watchBridge.isPaired ? "Apple Watch Paired" : "watchOS Companion Bridge Ready",
                        systemImage: store.watchBridge.isPaired ? "applewatch.radiowaves.left.and.right" : "applewatch"
                    )
                    .font(.subheadline.weight(.bold))
                    Text(store.watchBridge.lastSyncedLabel)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }

                Button {
                    store.syncToAppleWatchNow()
                } label: {
                    Label("Sync Schedule & Weather to Apple Watch", systemImage: "arrow.triangle.2.circlepath")
                        .frame(maxWidth: .infinity)
                        .fontWeight(.bold)
                }
                .buttonStyle(.borderedProminent)
                .tint(.orange)

                Picker("Watch Face Complication", selection: $store.watchComplicationStyle) {
                    ForEach(WatchComplicationStyle.allCases) { style in
                        Text(style.label).tag(style)
                    }
                }
                .onChange(of: store.watchComplicationStyle) { _, _ in
                    store.persist()
                    store.syncToAppleWatchNow()
                }

                Toggle("Auto-Sync to Apple Watch", isOn: $store.watchSyncEnabled)
                    .onChange(of: store.watchSyncEnabled) { _, _ in
                        store.persist()
                        store.syncToAppleWatchNow()
                    }
                Toggle("Live Weather on Watch Complication", isOn: $store.watchShowWeatherOnComplication)
                    .onChange(of: store.watchShowWeatherOnComplication) { _, _ in
                        store.persist()
                        store.syncToAppleWatchNow()
                    }
                Toggle("Wrist Haptic Reminders & +10m Snooze", isOn: $store.watchHapticReminders)
                    .onChange(of: store.watchHapticReminders) { _, _ in
                        store.persist()
                        store.syncToAppleWatchNow()
                    }
                Toggle("Quick Wrist RSVP, Tasks & Dictation Add", isOn: $store.watchQuickActionsEnabled)
                    .onChange(of: store.watchQuickActionsEnabled) { _, _ in
                        store.persist()
                        store.syncToAppleWatchNow()
                    }
            }

            // Section 5: Feedback & GitHub Issues
            Section("5 · Feedback & GitHub Issue Tracker") {
                Link(destination: URL(string: "https://github.com/AeonZeroX/Golden-Calendar/issues/new?labels=bug&title=%5BBug%5D%20%5BiOS%5D%20")!) {
                    Label("Report a Bug on GitHub", systemImage: "ladybug.fill")
                }
                Link(destination: URL(string: "https://github.com/AeonZeroX/Golden-Calendar/issues/new?labels=enhancement&title=%5BFeature%5D%20%5BiOS%5D%20")!) {
                    Label("Request a Feature on GitHub", systemImage: "lightbulb.fill")
                }
                Link(destination: URL(string: "https://aeonzerox.github.io/Golden-Calendar/app/")!) {
                    Label("Open Golden Calendar Web App (PWA)", systemImage: "globe")
                }
            }

            // Section 6: Verified Account Purge
            Section("6 · Verified Account Purge") {
                Text("Type PURGE below to disconnect all saved emails, social handles, and passkeys.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                TextField("Type PURGE to confirm", text: $purgeVerifyInput)
                    .textInputAutocapitalization(.characters)
                Button("Purge All Connected Accounts", role: .destructive) {
                    store.purgeAllConnectedAccounts()
                    purgeVerifyInput = ""
                }
                .disabled(purgeVerifyInput.trimmingCharacters(in: .whitespacesAndNewlines).uppercased() != "PURGE")
            }

            Section {
                Text(store.statusBanner)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }
}
