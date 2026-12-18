import SwiftUI

@main
struct GoldenCalendarWatchApp: App {
    @StateObject private var sessionStore = WatchSessionStore()
    @State private var showQuickAdd = false

    var body: some Scene {
        WindowGroup {
            WatchContentView(showQuickAdd: $showQuickAdd)
                .environmentObject(sessionStore)
                .onOpenURL { url in
                    if url.host == "quickadd" {
                        showQuickAdd = true
                    }
                }
        }
    }
}
