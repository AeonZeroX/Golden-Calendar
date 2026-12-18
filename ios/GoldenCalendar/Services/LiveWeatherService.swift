import Foundation

/// Live hourly weather fetcher powered by Open-Meteo (zero API key required).
struct LiveWeatherService {
    static let hourlyRefreshInterval: TimeInterval = 3600

    private struct OpenMeteoResponse: Decodable {
        struct Current: Decodable {
            let temperature_2m: Double?
            let weather_code: Int?
        }
        struct Daily: Decodable {
            let temperature_2m_max: [Double]?
            let temperature_2m_min: [Double]?
            let weather_code: [Int]?
        }
        let current: Current?
        let daily: Daily?
    }

    static func fetchWeather(
        latitude: Double = 37.7749,
        longitude: Double = -122.4194,
        locationName: String = "San Francisco, CA"
    ) async -> DailyWeather {
        let urlString = "https://api.open-meteo.com/v1/forecast?latitude=\(latitude)&longitude=\(longitude)&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&temperature_unit=fahrenheit&timezone=auto&forecast_days=2"
        guard let url = URL(string: urlString) else { return .placeholder }

        do {
            let (data, _) = try await URLSession.shared.data(from: url)
            let decoded = try JSONDecoder().decode(OpenMeteoResponse.self, from: data)
            let currentF = Int(round(decoded.current?.temperature_2m ?? 68))
            let maxF = Int(round(decoded.daily?.temperature_2m_max?.first ?? Double(currentF + 4)))
            let minF = Int(round(decoded.daily?.temperature_2m_min?.first ?? Double(currentF - 7)))
            let code = decoded.current?.weather_code ?? decoded.daily?.weather_code?.first ?? 1
            let mapped = describe(code: code)

            return DailyWeather(
                locationName: locationName,
                currentTempF: currentF,
                morningTempF: minF + 2,
                afternoonTempF: maxF,
                eveningTempF: (minF + currentF) / 2,
                condition: mapped.label,
                symbolName: mapped.symbol,
                fetchedAt: Date()
            )
        } catch {
            var fallback = DailyWeather.placeholder
            fallback.locationName = locationName
            return fallback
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
