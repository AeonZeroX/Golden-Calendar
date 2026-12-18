import SwiftUI
import WidgetKit

struct GoldenWatchWidgetEntry: TimelineEntry {
    let date: Date
    let snapshot: WatchCalendarSnapshot
}

struct GoldenWatchWidgetProvider: TimelineProvider {
    func placeholder(in context: Context) -> GoldenWatchWidgetEntry {
        GoldenWatchWidgetEntry(date: Date(), snapshot: .placeholder)
    }

    func getSnapshot(in context: Context, completion: @escaping (GoldenWatchWidgetEntry) -> Void) {
        completion(GoldenWatchWidgetEntry(date: Date(), snapshot: loadSnapshot()))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<GoldenWatchWidgetEntry>) -> Void) {
        let entry = GoldenWatchWidgetEntry(date: Date(), snapshot: loadSnapshot())
        let nextRefresh = Calendar.current.date(byAdding: .minute, value: 15, to: Date()) ?? Date().addingTimeInterval(900)
        completion(Timeline(entries: [entry], policy: .after(nextRefresh)))
    }

    private func loadSnapshot() -> WatchCalendarSnapshot {
        if let shared = UserDefaults(suiteName: WatchCalendarSnapshot.appGroupId),
           let raw = shared.string(forKey: WatchCalendarSnapshot.storageKey),
           let decoded = WatchCalendarSnapshot.fromJSONString(raw) {
            return decoded
        }
        return .placeholder
    }
}

struct GoldenWatchWidgetEntryView: View {
    @Environment(\.widgetFamily) private var family
    let entry: GoldenWatchWidgetEntry

    var body: some View {
        let next = entry.snapshot.nextUpcomingEvent(now: entry.date)
        let (compShort, compLong) = entry.snapshot.buildComplicationText(now: entry.date)
        let progress = entry.snapshot.dailyProgressFraction(now: entry.date)

        Group {
            switch family {
            case .accessoryCircular:
                let total = max(1, progress.total)
                Gauge(value: Double(progress.completed), in: 0...Double(total)) {
                    Image(systemName: "sun.max.fill")
                } currentValueLabel: {
                    Text(progress.total > 0 ? "\(progress.completed)/\(progress.total)" : entry.snapshot.weather.tempDisplay)
                        .font(.caption2.weight(.bold))
                }
                .gaugeStyle(.accessoryCircular)
                .tint(.orange)

            case .accessoryCorner:
                Text(compShort)
                    .font(.caption2.weight(.bold))
                    .foregroundStyle(.orange)
                    .widgetLabel {
                        Text(next?.title ?? "All clear")
                    }

            case .accessoryInline:
                Label(compLong, systemImage: "sun.max.fill")

            default:
                // .accessoryRectangular Smart Stack / Watch Face Complication
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 4) {
                        Image(systemName: entry.snapshot.weather.symbolName)
                            .foregroundStyle(.orange)
                            .font(.caption2)
                        Text(entry.snapshot.showWeatherOnComplication ? "Golden · \(entry.snapshot.weather.tempDisplay)" : "Golden Calendar")
                            .font(.caption2.weight(.heavy))
                            .foregroundStyle(.orange)
                            .lineLimit(1)
                    }
                    if let next {
                        Text(next.title)
                            .font(.caption.weight(.bold))
                            .lineLimit(1)
                        Text("\(entry.snapshot.formatCountdownLabel(for: next, now: entry.date)) · \(next.shortStartLabel)")
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    } else {
                        Text("All clear today")
                            .font(.caption.weight(.semibold))
                        Text(entry.snapshot.weather.summary)
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                }
            }
        }
        .containerBackground(.black, for: .widget)
    }
}

@main
struct GoldenCalendarWatchWidget: Widget {
    let kind: String = "GoldenCalendarWatchWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: GoldenWatchWidgetProvider()) { entry in
            GoldenWatchWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("Golden Calendar & Weather")
        .description("Next event countdown, live weather & daily progress ring on your Apple Watch face.")
        .supportedFamilies([
            .accessoryRectangular,
            .accessoryCircular,
            .accessoryCorner,
            .accessoryInline
        ])
    }
}
