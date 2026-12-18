import SwiftUI

@main
struct GoldenCalendarApp: App {
    @StateObject private var store = CalendarStore()

    var body: some Scene {
        WindowGroup {
            CalendarMainView()
                .environmentObject(store)
                .preferredColorScheme(store.themeMode.colorScheme)
                .task {
                    await store.refreshLiveWeather(force: false)
                }
        }
    }
}
