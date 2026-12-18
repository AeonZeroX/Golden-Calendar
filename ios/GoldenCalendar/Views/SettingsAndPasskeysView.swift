import SwiftUI

struct SettingsAndPasskeysView: View {
    @EnvironmentObject private var store: CalendarStore
    @Environment(\.dismiss) private var dismiss

    @State private var selectedPasskeyProvider: PasskeyProviderSystem = .appleICloud
    @State private var purgeVerifyInput: String = ""

    var body: some View {
        NavigationStack {
            Form {
                // Section 1: Theme & Display Scale
                Section("1 · Appearance & Display Scale") {
                    Picker("Theme Mode", selection: $store.themeMode) {
                        ForEach(AppThemeMode.allCases) { mode in
                            Text(mode.rawValue).tag(mode)
                        }
                    }
                    .pickerStyle(.segmented)
                    .onChange(of: store.themeMode) { _, _ in store.persist() }

                    VStack(alignment: .leading) {
                        Text("Display Scale: \(Int(store.uiScaleFactor * 100))%")
                            .font(.subheadline.weight(.semibold))
                        Slider(value: $store.uiScaleFactor, in: 0.85...1.30, step: 0.05) { _ in
                            store.persist()
                        }
                    }

                    Toggle("Celsius (°C) Weather", isOn: $store.useCelsius)
                        .onChange(of: store.useCelsius) { _, _ in store.persist() }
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

                // Section 4: Feedback & GitHub Issues
                Section("4 · Feedback & GitHub Issue Tracker") {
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

                // Section 5: Verified Account Purge
                Section("5 · Verified Account Purge") {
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
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}
