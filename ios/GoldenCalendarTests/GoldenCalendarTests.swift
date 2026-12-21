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

    @MainActor
    func testWatchOSCompanionSnapshotComplicationsAndActions() {
        let store = CalendarStore()
        let now = Date()
        let upcomingStart = now.addingTimeInterval(20 * 60)
        let upcomingEnd = upcomingStart.addingTimeInterval(30 * 60)
        let testEvent = GoldenEvent(
            id: "watch-test-ev-1",
            title: "watchOS Design Review",
            startDate: upcomingStart,
            endDate: upcomingEnd,
            platform: .appleICloud,
            location: "Apple Park"
        )
        let testTask = GoldenEvent(
            id: "watch-test-task-1",
            title: "Sync Apple Watch Complication",
            startDate: upcomingStart.addingTimeInterval(3600),
            endDate: upcomingEnd.addingTimeInterval(3600),
            platform: .tasks,
            isTask: true
        )
        store.events = [testEvent, testTask]

        // 1. Serialize & round-trip WatchCalendarSnapshot
        let snapshot = store.buildWatchSnapshot(now: now)
        XCTAssertEqual(snapshot.events.count, 2)
        let encoded = snapshot.toJSONString()
        XCTAssertNotNil(encoded)
        let decoded = WatchCalendarSnapshot.fromJSONString(encoded ?? "")
        XCTAssertEqual(decoded?.events.count, 2)

        // 2. Countdown & all 3 Watch Face Complication styles
        let next = snapshot.nextUpcomingEvent(now: now)
        XCTAssertEqual(next?.id, "watch-test-ev-1")
        XCTAssertEqual(snapshot.formatCountdownLabel(for: next!, now: now), "In 20 min")
        for style in WatchComplicationStyle.allCases {
            var copy = snapshot
            copy.complicationStyle = style
            let (shortText, longText) = copy.buildComplicationText(now: now)
            XCTAssertFalse(shortText.isEmpty)
            XCTAssertFalse(longText.isEmpty)
        }

        // 3. Apply watchOS companion actions (RSVP, Task Toggle, Quick Add, Snooze)
        let rsvpAction = WatchCompanionAction(type: .rsvp, eventId: "watch-test-ev-1", rsvpStatus: "MAYBE")
        let rsvpDict = rsvpAction.toMessageDictionary()
        XCTAssertEqual(WatchCompanionAction.fromMessageDictionary(rsvpDict), rsvpAction)
        let rsvpMsg = store.applyWatchAction(rsvpAction, now: now)
        XCTAssertTrue(rsvpMsg.contains("Maybe"))
        XCTAssertEqual(store.events.first(where: { $0.id == "watch-test-ev-1" })?.rsvpStatus, .maybe)

        let taskMsg = store.applyWatchAction(WatchCompanionAction(type: .toggleTask, eventId: "watch-test-task-1"), now: now)
        XCTAssertTrue(taskMsg.contains("task"))
        XCTAssertTrue(store.events.first(where: { $0.id == "watch-test-task-1" })?.isCompleted == true)
        let progress = store.buildWatchSnapshot(now: now).dailyProgressFraction(now: now)
        XCTAssertEqual(progress.completed, 1)
        XCTAssertEqual(progress.total, 2)

        let quickMsg = store.applyWatchAction(
            WatchCompanionAction(type: .quickEvent, quickTitle: "Walk the dog", durationMinutes: 30),
            now: now
        )
        XCTAssertTrue(quickMsg.contains("Walk the dog"))
        XCTAssertTrue(store.events.contains(where: { $0.title == "Walk the dog" && $0.tags.contains("#watchos") }))

        let snoozeMsg = store.applyWatchAction(
            WatchCompanionAction(type: .snooze, eventId: "watch-test-ev-1", snoozeMinutes: 10),
            now: now
        )
        XCTAssertTrue(snoozeMsg.contains("10 min"))
    }

    func testEventMiniMapAndExternalMapsAppURLs() {
        let now = Date()
        let plainAddress = GoldenEvent(
            title: "Coffee Meetup",
            startDate: now,
            endDate: now.addingTimeInterval(3600),
            location: "Ferry Building, San Francisco, CA"
        )
        XCTAssertTrue(plainAddress.hasMapLocation)
        XCTAssertFalse(plainAddress.isVirtualLocation)
        XCTAssertTrue(plainAddress.googleMapsAppURL?.absoluteString.hasPrefix("comgooglemaps://?q=") == true)
        XCTAssertTrue(plainAddress.wazeAppURL?.absoluteString.hasPrefix("waze://?q=") == true)
        XCTAssertTrue(plainAddress.appleMapsURL?.absoluteString.hasPrefix("https://maps.apple.com/?q=") == true)
        XCTAssertTrue(plainAddress.googleMapsWebURL?.absoluteString.contains("google.com/maps/search") == true)

        let coordsEvent = GoldenEvent(
            title: "Park Picnic",
            startDate: now,
            endDate: now.addingTimeInterval(3600),
            location: "https://www.google.com/maps/place/Golden+Gate+Park/@37.7694,-122.4862,15z"
        )
        XCTAssertTrue(coordsEvent.hasMapLocation)
        XCTAssertEqual(coordsEvent.embeddedMapCoordinates?.latitude ?? 0, 37.7694, accuracy: 0.0001)
        XCTAssertEqual(coordsEvent.embeddedMapCoordinates?.longitude ?? 0, -122.4862, accuracy: 0.0001)
        XCTAssertTrue(coordsEvent.googleMapsAppURL?.absoluteString.contains("37.7694,-122.4862") == true)

        let virtualEvent = GoldenEvent(
            title: "Remote Standup",
            startDate: now,
            endDate: now.addingTimeInterval(1800),
            location: "Microsoft Teams Meeting"
        )
        XCTAssertTrue(virtualEvent.isVirtualLocation)
        XCTAssertFalse(virtualEvent.hasMapLocation)
        XCTAssertNil(virtualEvent.resolvedMapsURL)
    }
}
