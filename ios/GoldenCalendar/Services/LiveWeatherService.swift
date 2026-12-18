import Foundation

/// Live hourly 7-day weather fetcher powered by Open-Meteo (zero API key required).
/// Provides accurate day-by-day predictions strictly up to 7 days in advance (today .. today+6).
struct LiveWeatherService {
    static let hourlyRefreshInterval: TimeInterval = 3600
    static let maxForecastDays: Int = 7

    private static let isoDayFormatter: DateFormatter = {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.timeZone = TimeZone.current
        df.dateFormat = "yyyy-MM-dd"
        return df
    }()

    static func isoDayKey(for date: Date) -> String {
        isoDayFormatter.string(from: date)
    }

    static func isWithinSevenDayWindow(_ date: Date, referenceToday: Date = Date()) -> Bool {
        let cal = Calendar.current
        let startToday = cal.startOfDay(for: referenceToday)
        let startTarget = cal.startOfDay(for: date)
        guard let diff = cal.dateComponents([.day], from: startToday, to: startTarget).day else {
            return false
        }
        return diff >= 0 && diff < maxForecastDays
    }

    private struct OpenMeteoResponse: Decodable {
        struct Current: Decodable {
            let temperature_2m: Double?
            let weather_code: Int?
        }
        struct Daily: Decodable {
            let time: [String]?
            let temperature_2m_max: [Double]?
            let temperature_2m_min: [Double]?
            let weather_code: [Int]?
        }
        let current: Current?
        let daily: Daily?
    }

    static func parseSevenDayForecast(
        data: Data,
        locationName: String,
        referenceToday: Date = Date()
    ) -> [String: DailyWeather] {
        guard let decoded = try? JSONDecoder().decode(OpenMeteoResponse.self, from: data),
              let times = decoded.daily?.time else {
            return [:]
        }
        let highs = decoded.daily?.temperature_2m_max ?? []
        let lows = decoded.daily?.temperature_2m_min ?? []
        let codes = decoded.daily?.weather_code ?? []
        let todayKey = isoDayKey(for: referenceToday)
        let currentF = decoded.current?.temperature_2m.map { Int(round($0)) }
        let currentCode = decoded.current?.weather_code

        var map: [String: DailyWeather] = [:]
        for idx in 0..<min(times.count, maxForecastDays) {
            let key = times[idx]
            let isToday = key == todayKey
            let maxF = idx < highs.count ? Int(round(highs[idx])) : (currentF ?? 70)
            let minF = idx < lows.count ? Int(round(lows[idx])) : (maxF - 10)
            let tempF = (isToday ? currentF : nil) ?? maxF
            let code = (isToday ? currentCode : nil) ?? (idx < codes.count ? codes[idx] : 1)
            let mapped = describe(code: code)
            map[key] = DailyWeather(
                locationName: locationName,
                currentTempF: tempF,
                morningTempF: minF,
                afternoonTempF: maxF,
                eveningTempF: (minF + maxF) / 2,
                condition: mapped.label,
                symbolName: mapped.symbol,
                fetchedAt: Date(),
                isForecastAvailable: true,
                horizonNote: isToday ? "Live today" : "7-day forecast"
            )
        }
        return map
    }

    static func fetchSevenDayForecast(
        latitude: Double = 37.7749,
        longitude: Double = -122.4194,
        locationName: String = "San Francisco, CA",
        referenceToday: Date = Date()
    ) async -> [String: DailyWeather] {
        let urlString = "https://api.open-meteo.com/v1/forecast?latitude=\(latitude)&longitude=\(longitude)&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&temperature_unit=fahrenheit&timezone=auto&forecast_days=\(maxForecastDays)"
        guard let url = URL(string: urlString) else { return [:] }

        do {
            let (data, _) = try await URLSession.shared.data(from: url)
            return parseSevenDayForecast(data: data, locationName: locationName, referenceToday: referenceToday)
        } catch {
            return [:]
        }
    }

    static func describe(code: Int) -> (label: String, symbol: String) {
        switch code {
        case 0: return ("Clear Sky", "sun.max.fill")
        case 1, 2: return ("Partly Cloudy", "cloud.sun.fill")
        case 3: return ("Overcast", "cloud.fill")
        case 45, 48: return ("Foggy", "cloud.fog.fill")
        case 51...67, 80...82: return ("Rain", "cloud.rain.fill")
        case 71...77: return ("Snow", "snow")
        case 95...99: return ("Storm", "cloud.bolt.rain.fill")
        default: return ("Bright & Mild", "sun.max.fill")
        }
    }
}
