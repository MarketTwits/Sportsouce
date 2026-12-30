#if SPORTSAUCE_FIXTURES
import Foundation
import XCTest

// Built only in the temporary project. These variables belong to XCTest, not the application.
final class FixtureTests: XCTestCase {
    private let guest = Guest()
    private var app: XCUIApplication { guest.app }
    private var inputs: [String: String] { ProcessInfo.processInfo.environment }
    private var env: String { inputs["FIXTURE_ENV"] ?? "" }

    override func setUpWithError() throws {
        continueAfterFailure = false
        XCTAssertTrue(["dev", "prod"].contains(env))
    }

    private func settings() {
        // Both tab headers can coexist until Compose finishes the slide animation.
        let buttons = app.buttons.matching(identifier: "Настройки")
        guest.waitUntil("Review is the only visible tab with a settings button") {
            self.app.buttons["nav_review"].isSelected && !self.guest.list.exists && buttons.count == 1
        }
        let control = buttons.firstMatch
        guest.waitForTransition(control)
        control.tap()
    }

    private func theme(_ expected: String, change: Bool) {
        let control = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Тема оформления'")).firstMatch
        guest.visible(control)
        guest.waitForTransition(control)
        control.tap()
        let choice = guest.visible(app.buttons[expected])
        guest.waitForTransition(choice)
        if change && !choice.isSelected { choice.tap() }
        guest.waitUntil("Expected theme selected") { choice.isSelected }
        guest.visible(app.buttons["Назад"]).tap()
    }

    private func checkVersion() throws {
        let number = try XCTUnwrap(inputs["FIXTURE_BUILD"])
        let version = try XCTUnwrap(inputs["FIXTURE_VERSION"]) + (env == "dev" ? "-dev" : "")
        guest.waitUntil("Environment, version and build number in settings") {
            self.app.debugDescription.contains("Версия " + version + " Сборка " + number)
        }
        XCTAssertFalse(app.debugDescription.contains("Установить обновление"))
    }

    func testInstalledVersion() throws {
        guest.launch()
        settings()
        theme("Тёмная", change: inputs["FIXTURE_INSTALL"] == "baseline")
        try checkVersion()
    }

    func testEnvironment() throws {
        guest.launch()
        guest.tab("nav_profile")
        guest.openStart()
        guest.waitUntil("Correct detail") { self.app.debugDescription.contains("Тестовый старт " + self.env) }
        guest.shareAndDismiss(expectedHost: env + ".example.invalid")
        guest.checkPhoto(closeWithButton: true)
        guest.returnToList()
        guest.tab("nav_review")
        settings()
        theme(env == "dev" ? "Тёмная" : "Светлая", change: inputs["FIXTURE_INSTALL"] == "first")
        try checkVersion()
    }

    private func signInAndRestart(loginName: String, expectedName: String) -> XCUIElement {
        XCTAssertEqual(env, "dev")
        guest.launch()
        guest.tab("nav_profile")
        let login = app.buttons["Войти"]
        guest.waitForTransition(login)
        login.tap()
        func field(_ label: String) -> XCUIElement {
            let query = app.descendants(matching: .any).matching(
                NSPredicate(format: "label BEGINSWITH %@ AND elementType != %d", label,
                            XCUIElement.ElementType.button.rawValue)
            )
            let control = guest.visible(query.firstMatch)
            guest.waitForTransition(control)
            return control
        }
        field("Телефон или почта").tap()
        guest.visible(app.keyboards.firstMatch)
        app.typeText(loginName)
        field("Пароль").tap()
        app.typeText("TestOnly73\n")
        let edit = app.descendants(matching: .any).matching(
            NSPredicate(format: "label CONTAINS %@", expectedName)
        ).firstMatch
        guest.visible(edit, timeout: 25)
        app.terminate()
        guest.launch()
        app.buttons["nav_profile"].tap()
        guest.visible(edit, timeout: 25)
        guest.waitForTransition(edit)
        return edit
    }

    func testSessionAfterRestartAndLogout() {
        let edit = signInAndRestart(loginName: "ios@example.invalid", expectedName: "Симулятор")
        edit.tap()
        let logout = app.descendants(matching: .any).matching(
            NSPredicate(format: "label CONTAINS %@", "Выйти из аккаунта")
        ).firstMatch
        guest.visible(app.buttons["Назад"].firstMatch)
        for _ in 0..<4 where !logout.exists || !logout.isHittable { app.swipeUp() }
        guest.visible(logout).tap()
        guest.visible(app.buttons["Выйти"].firstMatch).tap()
        guest.visible(app.buttons["Войти"], timeout: 20)
        app.terminate()
        guest.launch()
        guest.tab("nav_profile")
        XCTAssertFalse(edit.exists)
    }

    func testPhoneSessionBeforeReinstall() {
        _ = signInAndRestart(loginName: "+70000000074", expectedName: "Макет")
        XCTAssertFalse(app.debugDescription.contains("Симулятор"))
    }

    func testGuestAfterReinstall() {
        guest.launch()
        guest.tab("nav_profile")
        XCTAssertFalse(app.debugDescription.contains("Макет"))
    }

    func testOfflineAndRetry() throws {
        app.launch()
        let retry = guest.visible(app.buttons["Повторить"].firstMatch, timeout: 45)
        let port = try XCTUnwrap(inputs["FIXTURE_PORT"].flatMap(Int.init))
        let key = try XCTUnwrap(inputs["FIXTURE_KEY"])
        var request = URLRequest(url: try XCTUnwrap(URL(string: "https://127.0.0.1:\(port)/_resume/\(key)")))
        request.httpMethod = "POST"
        let online = expectation(description: "Local catalogue is available")
        URLSession.shared.dataTask(with: request) { _, response, _ in
            if (response as? HTTPURLResponse)?.statusCode == 204 { online.fulfill() }
        }.resume()
        wait(for: [online], timeout: 15)
        retry.tap()
        guest.waitUntil("Retry restored content", timeout: 35) {
            self.app.debugDescription.contains("Тестовый старт dev")
        }
    }

    func testCachedFeed() {
        guest.launch()
        guest.waitUntil("Cached card survives failure") {
            self.app.debugDescription.contains("Тестовый старт dev")
        }
    }
}
#endif
