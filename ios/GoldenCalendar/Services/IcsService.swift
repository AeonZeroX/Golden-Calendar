import Foundation

/// RFC 5545 iCalendar (.ics) exporter & importer for Apple Calendar, Google Calendar, and Outlook interoperability.
public enum IcsService {
    private static let dateTimeFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.timeZone = TimeZone(secondsFromGMT: 0)
        df.dateFormat = "yyyyMMdd'T'HHmmss'Z'"
        return df
    }()

    public static func exportICS(events: [GoldenEvent]) -> String {
        var lines = [
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Golden Calendar//iOS v2.16.0//EN",
            "CALSCALE:GREGORIAN",
            "X-WR-CALNAME:Golden Calendar"
        ]
        let stamp = dateTimeFormatter.string(from: Date())
        for evt in events {
            lines.append("BEGIN:VEVENT")
            lines.append("UID:\(evt.id)@goldencalendar.app")
            lines.append("DTSTAMP:\(stamp)")
            lines.append("DTSTART:\(dateTimeFormatter.string(from: evt.startDate))")
            lines.append("DTEND:\(dateTimeFormatter.string(from: evt.endDate))")
            lines.append("SUMMARY:\(escape(evt.title))")
            if !evt.notes.isEmpty { lines.append("DESCRIPTION:\(escape(evt.notes))") }
            if !evt.location.isEmpty { lines.append("LOCATION:\(escape(evt.location))") }
            if !evt.meetingURL.isEmpty { lines.append("URL:\(evt.meetingURL)") }
            lines.append("END:VEVENT")
        }
        lines.append("END:VCALENDAR")
        return lines.joined(separator: "\r\n")
    }

    public static func importICS(_ content: String) -> [GoldenEvent] {
        let unfolded = content.replacingOccurrences(of: "\r\n ", with: "").replacingOccurrences(of: "\n ", with: "")
        let rawLines = unfolded.components(separatedBy: .newlines)
        var results: [GoldenEvent] = []
        var bucket: [String: String]?

        for line in rawLines {
            if line == "BEGIN:VEVENT" {
                bucket = [:]
            } else if line == "END:VEVENT", let data = bucket {
                let start = dateTimeFormatter.date(from: data["DTSTART"] ?? "") ?? Date()
                let end = dateTimeFormatter.date(from: data["DTEND"] ?? "") ?? start.addingTimeInterval(3600)
                results.append(
                    GoldenEvent(
                        id: data["UID"] ?? UUID().uuidString,
                        title: unescape(data["SUMMARY"] ?? "Imported Event"),
                        startDate: start,
                        endDate: end,
                        platform: .appleICloud,
                        location: unescape(data["LOCATION"] ?? ""),
                        notes: unescape(data["DESCRIPTION"] ?? ""),
                        meetingURL: data["URL"] ?? "",
                        tags: ["#ical"]
                    )
                )
                bucket = nil
            } else if bucket != nil, let colon = line.firstIndex(of: ":") {
                let rawKey = String(line[..<colon]).components(separatedBy: ";").first?.uppercased() ?? ""
                let value = String(line[line.index(after: colon)...])
                bucket?[rawKey] = value
            }
        }
        return results
    }

    private static func escape(_ s: String) -> String {
        s.replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: "\n", with: "\\n")
            .replacingOccurrences(of: ",", with: "\\,")
            .replacingOccurrences(of: ";", with: "\\;")
    }

    private static func unescape(_ s: String) -> String {
        s.replacingOccurrences(of: "\\n", with: "\n")
            .replacingOccurrences(of: "\\,", with: ",")
            .replacingOccurrences(of: "\\;", with: ";")
            .replacingOccurrences(of: "\\\\", with: "\\")
    }
}
