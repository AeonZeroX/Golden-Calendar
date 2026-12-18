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

    func testAppleDeviceLayoutResolverSupportsPhoneFoldableAndTablet() {
        // iPhone Pro compact
        XCTAssertEqual(
            AppleDeviceLayoutResolver.resolve(width: 402, height: 874, isRegularHorizontal: false),
            .iphoneCompact
        )
        // Apple Foldable unfolded near-square inner display (e.g., 740x820)
        XCTAssertEqual(
            AppleDeviceLayoutResolver.resolve(width: 740, height: 820, isRegularHorizontal: true),
            .appleFoldable
        )
        // iPad Pro / Air wide tablet display
        XCTAssertEqual(
            AppleDeviceLayoutResolver.resolve(width: 1194, height: 834, isRegularHorizontal: true),
            .ipadTablet
        )
        // Explicit override works on any device
        XCTAssertEqual(
            AppleDeviceLayoutResolver.resolve(width: 402, height: 874, isRegularHorizontal: false, overrideMode: .appleFoldable),
            .appleFoldable
        )
    }

    func testSevenDayWeatherWindowAndUserProfileInitials() {
        let cal = Calendar.current
        let today = cal.startOfDay(for: Date())
        let day6 = cal.date(byAdding: .day, value: 6, to: today)!
        let day7 = cal.date(byAdding: .day, value: 7, to: today)!
        let yesterday = cal.date(byAdding: .day, value: -1, to: today)!

        XCTAssertTrue(LiveWeatherService.isWithinSevenDayWindow(today, referenceToday: today))
        XCTAssertTrue(LiveWeatherService.isWithinSevenDayWindow(day6, referenceToday: today))
        XCTAssertFalse(LiveWeatherService.isWithinSevenDayWindow(day7, referenceToday: today))
        XCTAssertFalse(LiveWeatherService.isWithinSevenDayWindow(yesterday, referenceToday: today))

        let beyond = DailyWeather.beyondHorizon(for: day7, referenceToday: today, locationName: "San Francisco, CA")
        XCTAssertFalse(beyond.isForecastAvailable)
        XCTAssertTrue(beyond.condition.contains("7 days"))

        let profile = UserProfileData(displayName: "Aeon Zero", username: "aeonzerox", email: "aeon@gmail.com")
        XCTAssertEqual(profile.initials, "AZ")

        let zipJson = #"{"post code":"78701","places":[{"place name":"Austin","state abbreviation":"TX","latitude":"30.2672","longitude":"-97.7431"}]}"#
        let zipLoc = LiveWeatherService.parseZippopotam(data: Data(zipJson.utf8), zipCode: "78701")
        XCTAssertEqual(zipLoc?.locationName, "Austin, TX (78701)")
        XCTAssertEqual(zipLoc?.zipCode, "78701")
    }

    @MainActor
    func testJumpToTodayAndProfileUpdatePersist() {
        let store = CalendarStore()
        let farFuture = Calendar.current.date(byAdding: .month, value: 3, to: Date())!
        store.selectDate(farFuture)
        XCTAssertFalse(store.selectedDateWeather.isForecastAvailable)

        let nonceBefore = store.dateNavigationNonce
        store.jumpToToday()
        XCTAssertTrue(Calendar.current.isDateInToday(store.selectedDate))
        XCTAssertGreaterThan(store.dateNavigationNonce, nonceBefore)
        XCTAssertTrue(store.selectedDateWeather.isForecastAvailable)

        store.updateUserProfile(
            UserProfileData(
                displayName: "AeonZeroX",
                username: "aeonzerox",
                email: "aeon.profile@gmail.com",
                bio: "Golden Calendar Creator",
                avatarPreset: "INITIALS_BLUE"
            )
        )
        XCTAssertEqual(store.userProfile.displayName, "AeonZeroX")
        XCTAssertEqual(store.userProfile.bio, "Golden Calendar Creator")
        XCTAssertEqual(store.primaryAccountDisplay.email, "aeon.profile@gmail.com")
    }
}
