import SwiftUI

struct EventEditorSheet: View {
    @EnvironmentObject private var store: CalendarStore
    @Environment(\.dismiss) private var dismiss

    let existing: GoldenEvent?
    let defaultDate: Date

    @State private var title: String = ""
    @State private var platform: GoldenPlatform = .appleICloud
    @State private var isTask: Bool = false
    @State private var isAllDay: Bool = false
    @State private var startDate: Date = Date()
    @State private var endDate: Date = Date().addingTimeInterval(3600)
    @State private var location: String = ""
    @State private var meetingURL: String = ""
    @State private var tagsText: String = ""
    @State private var notes: String = ""
    @State private var alsoSaveToAppleCalendar: Bool = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Event or Task") {
                    TextField("Title", text: $title)
                    Toggle("Checkable Task", isOn: $isTask)
                    Picker("Calendar / Social", selection: $platform) {
                        ForEach(GoldenPlatform.allCases) { p in
                            Text(p.displayName).tag(p)
                        }
                    }
                }

                Section("Schedule") {
                    Toggle("All-day", isOn: $isAllDay)
                    DatePicker("Starts", selection: $startDate, displayedComponents: isAllDay ? [.date] : [.date, .hourAndMinute])
                    if !isAllDay {
                        DatePicker("Ends", selection: $endDate, displayedComponents: [.date, .hourAndMinute])
                    }
                    Toggle("Also save to Apple Calendar (EventKit)", isOn: $alsoSaveToAppleCalendar)
                }

                Section("Details & Links") {
                    TextField("Location (auto-links Apple Maps)", text: $location)
                    TextField("Meeting / Social URL (https://...)", text: $meetingURL)
                        .keyboardType(.URL)
                        .autocorrectionDisabled()
                    TextField("Tags (#work, #launch)", text: $tagsText)
                    TextField("Notes", text: $notes, axis: .vertical)
                        .lineLimit(3...6)
                }
            }
            .navigationTitle(existing == nil ? "New Event" : "Edit Event")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let parsedTags = tagsText
                            .split { $0 == "," || $0 == " " }
                            .map { raw -> String in
                                let s = String(raw).trimmingCharacters(in: .whitespacesAndNewlines).replacingOccurrences(of: "#", with: "")
                                return s.isEmpty ? "" : "#\(s.lowercased())"
                            }
                            .filter { !$0.isEmpty }
                        let record = GoldenEvent(
                            id: existing?.id ?? UUID().uuidString,
                            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
                            startDate: startDate,
                            endDate: max(endDate, startDate.addingTimeInterval(900)),
                            isAllDay: isAllDay,
                            platform: platform,
                            isTask: isTask,
                            isCompleted: existing?.isCompleted ?? false,
                            location: location,
                            notes: notes,
                            meetingURL: meetingURL,
                            rsvpStatus: existing?.rsvpStatus ?? .going,
                            tags: Array(Set(parsedTags))
                        )
                        store.saveEvent(record, alsoSaveToAppleCalendar: alsoSaveToAppleCalendar)
                        dismiss()
                    }
                    .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
            .onAppear {
                if let e = existing {
                    title = e.title
                    platform = e.platform
                    isTask = e.isTask
                    isAllDay = e.isAllDay
                    startDate = e.startDate
                    endDate = e.endDate
                    location = e.location
                    meetingURL = e.meetingURL
                    tagsText = e.tags.joined(separator: ", ")
                    notes = e.notes
                } else {
                    startDate = defaultDate
                    endDate = defaultDate.addingTimeInterval(3600)
                }
            }
        }
    }
}
