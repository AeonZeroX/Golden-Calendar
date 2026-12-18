import XCTest
@testable import GoldenCalendar

final class GoldenCalendarTests: XCTestCase {
    func testPrimaryAccountDisplayPrioritizesGoogleGmail() {
        let empty = PrimaryAccountDisplay.resolve(googleEmail: "", microsoftEmail: "", appleEmail: "")
        XCTAssertFalse(empty.hasAccount)

        let msOnly = PrimaryAccountDisplay.resolve(googleEmail: "", microsoftEmail: "work@outlook.com", appleEmail: "")
        XCTAssertEqual(msOnly.email, "work@outlook.com")
        XCTAssertEqual(msOnly.providerBadge, "Microsoft 365")
        XCTAssertFalse(msOnly.isGoogleGmail)

        let googlePriority = PrimaryAccountDisplay.resolve(
            googleEmail: "aeon@gmail.com",
            microsoftEmail: "work@outlook.com",
            appleEmail: "aeon@icloud.com"
        )
        XCTAssertEqual(googlePriority.email, "aeon@gmail.com")
        XCTAssertEqual(googlePriority.providerBadge, "Google · Gmail")
        XCTAssertTrue(googlePriority.isGoogleGmail)
    }

    func testPasskeyEcosystemsProvideFourFirstTimeStepsAndRelyingParty() {
        XCTAssertEqual(ApplePasskeyService.relyingPartyId, "aeonzerox.github.io")
        for provider in PasskeyProviderSystem.allCases {
            XCTAssertEqual(provider.firstTimeSteps.count, 4, "\(provider.displayName) should include 4 first-time steps")
            XCTAssertFalse(provider.tagline.isEmpty)
        }
    }

    func testIcsExportAndImportRoundTrip() {
        let now = Date(timeIntervalSince1970: 1_797_600_000)
        let original = GoldenEvent(
            id: "ios-ics-1",
            title: "Golden Calendar iOS Sync",
            startDate: now,
            endDate: now.addingTimeInterval(3600),
            platform: .appleICloud,
            location: "Cupertino, CA",
            notes: "Verify iCal round-trip"
        )
        let ics = IcsService.exportICS(events: [original])
        XCTAssertTrue(ics.contains("BEGIN:VCALENDAR"))
        XCTAssertTrue(ics.contains("PRODID:-//Golden Calendar//iOS v2.16.0//EN"))

        let parsed = IcsService.importICS(ics)
        XCTAssertEqual(parsed.count, 1)
        XCTAssertEqual(parsed.first?.title, "Golden Calendar iOS Sync")
        XCTAssertEqual(parsed.first?.location, "Cupertino, CA")
    }

    @MainActor
    func testJumpToTodayUpdatesSelectedDateAndIncrementsNonce() {
        let store = CalendarStore()
        let farFuture = Calendar.current.date(byAdding: .month, value: 3, to: Date())!
        store.selectDate(farFuture)
        let nonceBefore = store.dateNavigationNonce

        store.jumpToToday()

        XCTAssertTrue(Calendar.current.isDateInToday(store.selectedDate))
        XCTAssertGreaterThan(store.dateNavigationNonce, nonceBefore)
    }
}
