import SwiftUI
import WidgetKit

struct GoldenCalendarTimelineEntry: TimelineEntry {
    let date: Date
    let weather: DailyWeather
    let events: [GoldenEvent]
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
            ]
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
            return GoldenCalendarTimelineEntry(date: Date(), weather: payload.weather, events: payload.events)
        }
        return defaultEntry()
    }
}

struct GoldenCalendarWidgetEntryView: View {
    var entry: GoldenCalendarTimelineEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Label("Golden Calendar", systemImage: "sun.max.fill")
                    .font(.caption2.weight(.heavy))
                    .foregroundStyle(.orange)
                Spacer()
                Text("\(entry.weather.currentTempF)°F")
                    .font(.caption2.weight(.bold))
                    .foregroundStyle(.secondary)
            }

            Text(entry.date.formatted(.dateTime.weekday(.abbreviated).month(.abbreviated).day()))
                .font(.headline.weight(.heavy))

            if entry.events.isEmpty {
                Text("Clear schedule ahead ☀️")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            } else {
                let limit = family == .systemSmall ? 2 : (family == .systemMedium ? 3 : 5)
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
