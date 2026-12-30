import XCTest
import UIKit

struct Guest {
    let app = XCUIApplication()

    @discardableResult
    func visible(_ element: XCUIElement, timeout: TimeInterval = 12,
                 file: StaticString = #filePath, line: UInt = #line) -> XCUIElement {
        XCTAssertTrue(element.exists || element.waitForExistence(timeout: timeout), element.description, file: file, line: line)
        return element
    }

    func waitUntil(_ description: String, timeout: TimeInterval = 12,
                   file: StaticString = #filePath, line: UInt = #line, _ condition: @escaping () -> Bool) {
        if condition() { return }
        let ready = XCTNSPredicateExpectation(predicate: NSPredicate { _, _ in condition() }, object: app)
        XCTAssertEqual(XCTWaiter.wait(for: [ready], timeout: timeout), .completed, description, file: file, line: line)
    }

    func launch() {
        if XCUIDevice.shared.orientation.isLandscape { XCUIDevice.shared.orientation = .portrait }
        let start = ProcessInfo.processInfo.systemUptime
        app.launch()
        visible(app.buttons["nav_review"], timeout: 45)
        visible(app.buttons["Магазин"])
        print("SportSauce review ready (seconds):", ProcessInfo.processInfo.systemUptime - start)
    }

    func tab(_ identifier: String) {
        let button = visible(app.buttons[identifier])
        button.tap()
        waitUntil("Selected tab \(identifier)") { button.isSelected }
        switch identifier {
        case "nav_slots": visible(app.buttons["Все регистрации"])
        case "nav_starts": visible(app.otherElements["starts_tabs"])
        case "nav_review": visible(app.buttons["Магазин"])
        case "nav_profile":
            visible(app.buttons["Войти"])
            waitUntil("Guest profile content") { !app.buttons["Все регистрации"].exists }
        default: XCTFail("Unknown tab")
        }
    }

    func homeAndReturn() {
        XCUIDevice.shared.press(.home)
        XCTAssertTrue(app.wait(for: .runningBackground, timeout: 5) || app.state == .runningBackgroundSuspended)
        app.activate()
        let profile = visible(app.buttons["nav_profile"])
        let login = visible(app.buttons["Войти"])
        let review = visible(app.buttons["nav_review"])
        var previous = CGRect.null
        // Foreground state is published before the Home zoom animation finishes.
        waitUntil("Profile and bottom bar restored after Home") {
            let frame = review.frame
            defer { previous = frame }
            return app.state == .runningForeground && profile.isSelected && login.exists &&
                review.isHittable && frame == previous && frame.maxY <= app.frame.maxY
        }
    }

    var poster: XCUIElement { app.buttons["Открыть афишу старта"] }
    var photo: XCUIElement { app.buttons["Просмотр фотографии"] }
    var list: XCUIElement { app.otherElements["starts_tabs"] }

    // A cached card can enter the accessibility tree while the tab is still sliding in.
    func waitForTransition(_ element: XCUIElement) {
        var previous = CGRect.null
        waitUntil("Control is stationary and can receive a tap") {
            let frame = element.frame
            defer { previous = frame }
            return frame == previous && !frame.isEmpty && app.frame.contains(
                CGPoint(x: frame.midX, y: frame.midY)
            ) && element.isHittable
        }
    }

    func openStart() {
        tab("nav_starts")
        let card = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'start_card_'")).firstMatch
        visible(card, timeout: 35)
        waitForTransition(card)
        card.tap()
        visible(poster, timeout: 30)
        visible(app.buttons["Поделиться стартом"])
    }

    func swipeBack(cancel: Bool = false) {
        let edge = app.coordinate(withNormalizedOffset: CGVector(dx: 0.003, dy: 0.48))
        let end = app.coordinate(withNormalizedOffset: CGVector(dx: cancel ? 0.17 : 0.85, dy: 0.48))
        edge.press(forDuration: 0.08, thenDragTo: end, withVelocity: cancel ? .slow : .default,
                   thenHoldForDuration: cancel ? 0.25 : 0)
    }

    func shareAndDismiss(expectedHost: String? = nil) {
        let share = app.buttons["Поделиться стартом"]
        waitUntil("Share control is ready") { share.isHittable && share.frame.maxX <= app.frame.maxX }
        share.tap()
        // iOS 15 reports two overlapping dismiss regions extending beyond the screen.
        let regions = app.otherElements.matching(identifier: "PopoverDismissRegion")
        visible(regions.firstMatch, timeout: 30)
        // The dismiss region can appear before the share sheet accepts outside taps.
        let header = visible(app.navigationBars.firstMatch, timeout: 30)
        waitForTransition(header)
        if let expectedHost {
            waitUntil("Correct website", timeout: 30) { app.debugDescription.contains(expectedHost) }
        }
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.1)).tap()
        waitUntil("Share menu closed") {
            !header.exists && !regions.firstMatch.exists && share.exists && share.isHittable
        }
    }

    func checkPhoto(closeWithButton: Bool, background: Bool = false) {
        visible(poster)
        waitForTransition(poster)
        poster.tap()
        visible(photo)
        visible(app.buttons["Закрыть фото"])
        XCTAssertEqual(app.buttons.matching(identifier: "Просмотр фотографии").count, 1)
        if background {
            XCUIDevice.shared.press(.home)
            XCTAssertTrue(app.wait(for: .runningBackground, timeout: 5) || app.state == .runningBackgroundSuspended)
            app.activate()
            visible(photo)
            visible(app.buttons["Закрыть фото"])
        }
        swipeBack(cancel: true)
        visible(app.buttons["Закрыть фото"])
        XCTAssertTrue(photo.exists)
        if closeWithButton {
            app.buttons["Закрыть фото"].tap()
        } else {
            swipeBack()
        }
        waitUntil("Only the photograph closes") {
            !photo.exists && !app.buttons["Закрыть фото"].exists && poster.exists && poster.isHittable
        }
        visible(app.buttons["Поделиться стартом"])
    }

    func returnToList() {
        swipeBack()
        waitUntil("List restored and details dismissed after swipe") {
            list.exists && !poster.exists && app.buttons["nav_starts"].isSelected
        }
    }
}

// This class requires the catalogue. Keep network-dependent tests separate from the quick suite.
final class GuestRouteTests: XCTestCase {
    func testListDetailPhoto() {
        continueAfterFailure = false
        let guest = Guest()
        guest.launch()
        guest.openStart()
        guest.checkPhoto(closeWithButton: false)
        guest.returnToList()
    }
}

final class StabilityTests: XCTestCase {
    func testPhotoAfterCancellingShareAndReturningFromHome() {
        continueAfterFailure = false
        let guest = Guest()
        guest.launch()
        guest.openStart()
        guest.shareAndDismiss()
        guest.checkPhoto(closeWithButton: true, background: true)
        guest.returnToList()
    }

    func testRepeatedProcessAndSceneTransitions() {
        continueAfterFailure = false
        let guest = Guest()
        for index in 1...10 {
            XCTContext.runActivity(named: "Cold start and Home \(index)") { _ in
                guest.app.terminate()
                guest.launch()
                guest.tab("nav_profile")
                guest.homeAndReturn()
                guest.tab("nav_review")
            }
        }
    }

    func testRepeatedPhotoTransitions() {
        continueAfterFailure = false
        let guest = Guest()
        guest.launch()
        guest.openStart()
        #if DEBUG
        let repetitions = 20
        #else
        let repetitions = 5
        #endif
        for index in 1...repetitions {
            XCTContext.runActivity(named: "Photo \(index) of \(repetitions)") { _ in
                guest.checkPhoto(closeWithButton: index.isMultiple(of: 2))
            }
        }
        guest.returnToList()
    }
}

final class LayoutTests: XCTestCase {
    func testSearchWithKeyboardAndRotation() {
        continueAfterFailure = false
        let guest = Guest()
        let app = guest.app
        XCUIDevice.shared.orientation = .portrait
        addTeardownBlock { XCUIDevice.shared.orientation = .portrait }
        guest.launch()
        guest.tab("nav_starts")
        let search = guest.visible(app.buttons["Поиск старта"])
        guest.waitForTransition(search)
        search.tap()
        guest.waitUntil("Search screen opened") { !guest.list.exists }
        let field = guest.visible(app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Поиск старта")).firstMatch)
        guest.waitForTransition(field)
        field.tap()
        let keyboard = guest.visible(app.keyboards.firstMatch)
        app.typeText("42")
        guest.waitUntil("Input is above the keyboard") {
            field.frame.maxY < keyboard.frame.minY && String(describing: field.value).contains("42")
        }
        for orientation in [UIDeviceOrientation.landscapeLeft, .portrait] {
            XCUIDevice.shared.orientation = orientation
            // UIKit reports the new orientation before the text view has a valid activation point.
            var previous = CGRect.null
            guest.waitUntil("Query is visible after rotation to \(orientation)") {
                // On iOS 15 the application frame stays in portrait coordinates when the window rotates.
                let window = app.windows.firstMatch.frame
                guard (window.width > window.height) == orientation.isLandscape, field.exists else { return false }
                let frame = field.frame
                defer { previous = frame }
                guard !frame.isEmpty, frame == previous, window.contains(frame) else { return false }
                if keyboard.exists && frame.maxY >= keyboard.frame.minY { return false }
                return String(describing: field.value).contains("42") && field.isHittable
            }
        }
        guest.swipeBack()
        guest.visible(guest.list)
        guest.waitUntil("Tabs accessible after search") { !keyboard.exists && app.buttons["nav_review"].isHittable }
        guest.tab("nav_review")
    }
}

final class SportSauceTests: XCTestCase {
    func testTabsSurviveBackground() {
        continueAfterFailure = false
        let guest = Guest()
        guest.launch()
        guest.tab("nav_starts")
        guest.tab("nav_slots")
        guest.tab("nav_profile")
        guest.homeAndReturn()
        guest.tab("nav_review")
    }

    func testImageAndPdfSelection() throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("Документ.jpg")
        defer { try? FileManager.default.removeItem(at: url) }
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: 40, height: 24))
        let png = renderer.pngData { context in
            UIColor.blue.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 40, height: 24))
        }
        try png.write(to: url)
        let picture = try SelectedFile.read(url, maxBytes: png.count, pdf: false, avatar: false)
        XCTAssertEqual(picture.mime, "image/png")
        XCTAssertEqual(picture.data, png)
        for limit in [Int.min, -1, 0, Int.max] {
            XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: limit, pdf: false, avatar: false))
        }
        XCTAssertThrowsError(try SelectedFile.read(url.deletingLastPathComponent(), maxBytes: 1024, pdf: false, avatar: false))
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: png.count - 1, pdf: true, avatar: false))
        let avatar = try SelectedFile.read(url, maxBytes: 512 * 1024, pdf: false, avatar: true)
        XCTAssertEqual(avatar.mime, "image/jpeg")
        XCTAssertNotNil(UIImage(data: avatar.data))
        try png.prefix(33).write(to: url)
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: png.count, pdf: false, avatar: false))
        let pdf = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: 30, height: 30))
            .pdfData { $0.beginPage() }
        try pdf.write(to: url)
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: pdf.count, pdf: true, avatar: true))
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: pdf.count, pdf: false, avatar: false))
        XCTAssertEqual(try SelectedFile.read(url, maxBytes: pdf.count, pdf: true, avatar: false).mime, "application/pdf")
        try Data("%PDF-invalid".utf8).write(to: url)
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: 200, pdf: true, avatar: false))
        try Data().write(to: url)
        XCTAssertThrowsError(try SelectedFile.read(url, maxBytes: 200, pdf: true, avatar: false))
    }
}
