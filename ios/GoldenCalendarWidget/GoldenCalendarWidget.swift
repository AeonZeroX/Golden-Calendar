import SwiftUI
import WidgetKit

struct GoldenCalendarTimelineEntry: TimelineEntry {
    let date: Date
    let weather: DailyWeather
    let events: [GoldenEvent]
    let viewMode: GoldenWidgetViewMode
}

struct GoldenCalendarTimelineProvider: TimelineProvider {
    private func defaultEntry() -> GoldenCalendarTimelineEntry {
        GoldenCalendarTimelineEntry(
            date: Date(),
            weather: .placeholder,
            events: [
                GoldenEvent(
                    title: "Morning Kickoff",
                    startDate: Date(),
                    endDate: Date().addingTimeInterval(3600),
                    platform: .googleCalendar
                )
            ],
            viewMode: .agenda
        )
    }

    func placeholder(in context: Context) -> GoldenCalendarTimelineEntry {
        defaultEntry()
    }

    func getSnapshot(in context: Context, completion: @escaping (GoldenCalendarTimelineEntry) -> Void) {
        completion(loadEntry())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<GoldenCalendarTimelineEntry>) -> Void) {
        let entry = loadEntry()
        let nextRefresh = Calendar.current.date(byAdding: .hour, value: 1, to: Date()) ?? Date().addingTimeInterval(3600)
        completion(Timeline(entries: [entry], policy: .after(nextRefresh)))
    }

    private func loadEntry() -> GoldenCalendarTimelineEntry {
        if let shared = UserDefaults(suiteName: WidgetSnapshotPayload.appGroupId),
           let data = shared.data(forKey: WidgetSnapshotPayload.storageKey),
           let payload = try? JSONDecoder().decode(WidgetSnapshotPayload.self, from: data) {
            let disabled = Set(payload.disabledPlatformIds ?? [])
            let filteredEvents = payload.events.filter { !disabled.contains($0.platform.rawValue) }
            return GoldenCalendarTimelineEntry(
                date: Date(),
                weather: payload.weather,
                events: filteredEvents,
                viewMode: payload.viewMode ?? .agenda
            )
        }
        return defaultEntry()
    }
}

struct GoldenCalendarWidgetEntryView: View {
    var entry: GoldenCalendarTimelineEntry
    @Environment(\.widgetFamily) private var family

    private var sundayFirstWeekDates: [Date] {
        var cal = Calendar(identifier: .gregorian)
        cal.firstWeekday = 1
        let start = cal.dateInterval(of: .weekOfYear, for: entry.date)?.start ?? entry.date
        return (0..<7).compactMap { cal.date(byAdding: .day, value: $0, to: start) }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Label("Golden Calendar · \(entry.viewMode.rawValue)", systemImage: "sun.max.fill")
                    .font(.caption2.weight(.heavy))
                    .foregroundStyle(.orange)
                Spacer()
                Text("\(entry.weather.currentTempF)°F")
                    .font(.caption2.weight(.bold))
                    .foregroundStyle(.secondary)
            }

            Text(entry.date.formatted(.dateTime.weekday(.abbreviated).month(.abbreviated).day()))
                .font(.headline.weight(.heavy))

            if entry.viewMode == .calendar || entry.viewMode == .week || entry.viewMode == .month {
                HStack(spacing: 4) {
                    let cal = Calendar.current
                    ForEach(sundayFirstWeekDates, id: \.self) { d in
                        let isToday = cal.isDate(d, inSameDayAs: entry.date)
                        VStack(spacing: 1) {
                            Text(d.formatted(.dateTime.weekday(.narrow)))
                                .font(.system(size: 8, weight: .bold))
                                .foregroundStyle(isToday ? .orange : .secondary)
                            Text("\(cal.component(.day, from: d))")
                                .font(.system(size: 10, weight: isToday ? .heavy : .semibold))
                                .foregroundStyle(isToday ? .white : .primary)
                                .frame(width: 18, height: 18)
                                .background(isToday ? Color.orange : Color.clear, in: Circle())
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
            }

            if entry.events.isEmpty {
                Text("Clear schedule ahead ☀️")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            } else {
                let limit = family == .systemSmall ? 2 : (family == .systemMedium ? 4 : 8)
                ForEach(entry.events.prefix(limit)) { evt in
                    HStack(spacing: 6) {
                        Circle()
                            .fill(evt.platform.tintColor)
                            .frame(width: 6, height: 6)
                        Text(evt.title)
                            .font(.caption.weight(.semibold))
                            .lineLimit(1)
                        Spacer()
                        Text(evt.startDate.formatted(date: .omitted, time: .shortened))
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            Spacer(minLength: 0)
        }
        .containerBackground(for: .widget) {
            Color(.systemBackground)
        }
    }
}

@main
struct GoldenCalendarWidget: Widget {
    let kind: String = "GoldenCalendarWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: GoldenCalendarTimelineProvider()) { entry in
            GoldenCalendarWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Golden Calendar")
        .description("Glanceable daily agenda, social events & live hourly weather.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge, .accessoryRectangular])
    }
}
