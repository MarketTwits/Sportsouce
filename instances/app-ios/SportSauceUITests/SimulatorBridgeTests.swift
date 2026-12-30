import XCTest
import UIKit
import WebKit
import UniformTypeIdentifiers
import ImageIO

final class SimulatorBridgeTests: XCTestCase {
    func testCleanupRemovesOnlyAbandonedExportDirectories() throws {
        let manager = FileManager.default
        let root = manager.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try manager.createDirectory(at: root, withIntermediateDirectories: false)
        defer { try? manager.removeItem(at: root) }
        let owned = ["sportsauce-originals-", "sportsauce-export-"].map {
            root.appendingPathComponent($0 + UUID().uuidString)
        }
        let other = root.appendingPathComponent("sportsauce-export-other")
        for directory in owned + [other] {
            try manager.createDirectory(at: directory, withIntermediateDirectories: false)
            try Data([1]).write(to: directory.appendingPathComponent("photo.jpg"))
        }
        let file = root.appendingPathComponent("sportsauce-originals-" + UUID().uuidString)
        try Data([2]).write(to: file)
        let link = root.appendingPathComponent("sportsauce-export-" + UUID().uuidString)
        try manager.createSymbolicLink(at: link, withDestinationURL: other)
        SystemActions.removeAbandonedExports(in: root)
        SystemActions.removeAbandonedExports(in: root)
        for directory in owned { XCTAssertFalse(manager.fileExists(atPath: directory.path)) }
        for entry in [file, link, other.appendingPathComponent("photo.jpg")] {
            XCTAssertTrue(manager.fileExists(atPath: entry.path))
        }
    }

    func testStartupRejectsInvalidConfigurationBeforeSceneCreation() {
        var directories = 0
        var scenes = 0
        func start(_ environment: String?, storage: Bool = true, scene: Bool = true) -> Result<Int, StartupFailure> {
            StartupFailure.start(environment: environment, compiledEnvironment: "dev", directory: { kind in
                directories += 1
                guard storage else { throw CocoaError(.fileWriteNoPermission) }
                return kind == .applicationSupportDirectory ? "files" : "cache"
            }) { _, _, _ in
                scenes += 1
                guard scene else { throw CocoaError(.coderInvalidValue) }
                return 42
            }
        }
        XCTAssertEqual(start(nil), .failure(.missingEnvironment))
        XCTAssertEqual(start(""), .failure(.missingEnvironment))
        XCTAssertEqual(start("prod"), .failure(.environmentMismatch))
        XCTAssertEqual(start("unknown"), .failure(.environmentMismatch))
        XCTAssertEqual(directories, 0)
        XCTAssertEqual(start("dev", storage: false), .failure(.storageUnavailable))
        XCTAssertEqual(scenes, 0)
        XCTAssertEqual(start("dev", scene: false), .failure(.sceneCreation))
        XCTAssertEqual(start("dev"), .success(42))
        XCTAssertEqual(scenes, 2)
    }

    private func image(_ type: UTType, orientation: Int = 1) throws -> Data {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        let image = UIGraphicsImageRenderer(size: CGSize(width: 80, height: 48), format: format).image {
            UIColor.blue.setFill()
            $0.fill(CGRect(x: 0, y: 0, width: 80, height: 48))
        }
        let bytes = NSMutableData()
        let writer = try XCTUnwrap(CGImageDestinationCreateWithData(bytes, type.identifier as CFString, 1, nil))
        CGImageDestinationAddImage(writer, try XCTUnwrap(image.cgImage),
                                   [kCGImagePropertyOrientation: orientation] as CFDictionary)
        XCTAssertTrue(CGImageDestinationFinalize(writer))
        return bytes as Data
    }

    func testRotatedJPEGAndHEICBecomeUprightJPEG() throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: url) }
        for type in [UTType.jpeg, .heic] {
            try image(type, orientation: 6).write(to: url)
            let file = try SelectedFile.read(url, maxBytes: 512 * 1024, pdf: false, avatar: type == .jpeg)
            XCTAssertEqual(file.mime, "image/jpeg")
            let upright = try XCTUnwrap(UIImage(data: file.data))
            XCTAssertEqual(upright.imageOrientation, .up)
            XCTAssertEqual(upright.size, CGSize(width: 48, height: 80))
        }
    }

    func testPosterAndProofSizeBoundaries() throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: url) }
        let png = try image(.png)
        for limit in [5, 10].map({ $0 * 1024 * 1024 }) {
            for length in (limit - 1)...(limit + 1) {
                try (png + Data(count: length - png.count)).write(to: url)
                let read = { try SelectedFile.read(url, maxBytes: limit, pdf: true, avatar: false) }
                if length <= limit {
                    XCTAssertEqual(try read().data.count, length)
                } else {
                    XCTAssertThrowsError(try read()) { error in
                        guard case SelectedFile.Failure.size(limit) = error else {
                            return XCTFail("Unexpected file error")
                        }
                    }
                }
            }
        }
    }

    func testCoordinatedDocumentReadChecksContentAndReleasesFile() throws {
        let manager = FileManager.default
        let root = manager.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try manager.createDirectory(at: root, withIntermediateDirectories: false)
        defer { try? manager.removeItem(at: root) }
        let url = root.appendingPathComponent("Вложение.pdf")
        let png = try image(.png)
        try png.write(to: url)
        let read = { try SelectedFile.readDocument(url, maxBytes: png.count, pdf: true, avatar: false) }
        let selected = try read()
        XCTAssertEqual(selected.name, "Вложение.png")
        XCTAssertEqual(selected.mime, "image/png")
        XCTAssertEqual(selected.data, png)
        try (png + Data([1])).write(to: url, options: .atomic)
        XCTAssertThrowsError(try read()) { error in
            guard case SelectedFile.Failure.size = error else { return XCTFail("Expected size limit") }
        }
        try Data().write(to: url)
        XCTAssertThrowsError(try read())
        try manager.removeItem(at: url)
        XCTAssertThrowsError(try read())
        XCTAssertThrowsError(try SelectedFile.readDocument(root, maxBytes: 512, pdf: true, avatar: false))
    }

    func testWebsiteActivitiesAreDeliveredOncePerScene() {
        let scene = WebsiteActivities()
        let activity = NSUserActivity(activityType: NSUserActivityTypeBrowsingWeb)
        activity.webpageURL = URL(string: "https://example.invalid/starts/42")
        var accepted = [String]()
        let open: (String) -> Bool = { accepted.append($0); return true }
        scene.deliver(activity, open: open)
        scene.deliver(activity, open: open)
        scene.deliver(NSUserActivity(activityType: "test"), open: open)
        XCTAssertEqual(accepted, ["https://example.invalid/starts/42"])
        let next = NSUserActivity(activityType: NSUserActivityTypeBrowsingWeb)
        next.webpageURL = URL(string: "https://example.invalid/starts/43")
        scene.deliver(next) { _ in false }
        scene.deliver(next, open: open)
        scene.reset()
        scene.deliver(activity, open: open)
        XCTAssertEqual(accepted.count, 3)
    }

    @MainActor
    func testReceiptIsLocalAndNonPersistent() throws {
        let host = UIViewController()
        host.view.frame = CGRect(x: 0, y: 0, width: 390, height: 844)
        let actions = SystemActions(host: host)
        let web = try XCTUnwrap(actions.receipt(html: "<html><title>Чек</title><p>42</p></html>") as? WKWebView)
        XCTAssertEqual(web.frame, host.view.bounds)
        let loaded = XCTNSPredicateExpectation(
            predicate: NSPredicate { _, _ in web.title == "Чек" && !web.isLoading }, object: web
        )
        XCTAssertEqual(XCTWaiter.wait(for: [loaded], timeout: 20), .completed)
        XCTAssertTrue(web.navigationDelegate === actions)
        XCTAssertFalse(web.configuration.websiteDataStore.isPersistent)
        XCTAssertFalse(web.configuration.defaultWebpagePreferences.allowsContentJavaScript)
        let blank = URL(string: "about:blank")
        XCTAssertEqual(SystemActions.receiptPolicy(blank, mainFrame: true), .allow)
        XCTAssertEqual(SystemActions.receiptPolicy(blank, mainFrame: false), .cancel)
        XCTAssertEqual(SystemActions.receiptPolicy(nil, mainFrame: true), .cancel)
        for target in ["https://example.invalid/", "file:///test.html", "tel:123", "data:text/html,test"] {
            XCTAssertEqual(SystemActions.receiptPolicy(URL(string: target), mainFrame: true), .cancel)
        }
    }

    @MainActor
    func testPickerAndExportCancellationFinishOnceAndCanBeRepeated() throws {
        let host = CapturePresenter()
        let window = UIWindow()
        window.addSubview(host.view)
        let actions = SystemActions(host: host)
        var cancelled = 0
        for index in 1...2 {
            actions.pick(allowPdf: true, maxBytes: 1024, avatar: false) { data, _, _, error in
                XCTAssertNil(data)
                XCTAssertNil(error)
                cancelled += 1
            }
            let choices = try XCTUnwrap(host.captured as? UIAlertController)
            XCTAssertEqual(choices.preferredStyle, .actionSheet)
            XCTAssertEqual(choices.actions.filter { $0.style == .cancel }.count, 1)
            XCTAssertFalse(choices.presentationController?.delegate === actions)
            let presentation = UIPresentationController(presentedViewController: choices, presenting: host)
            actions.presentationControllerDidDismiss(presentation)
            actions.presentationControllerDidDismiss(presentation)
            XCTAssertEqual(cancelled, index)
        }
        let manager = FileManager.default
        let file = manager.temporaryDirectory.appendingPathComponent(UUID().uuidString + ".txt")
        try Data("fixture".utf8).write(to: file)
        defer { try? manager.removeItem(at: file) }
        var results = [Bool]()
        for index in 1...2 {
            actions.publishFiles([file.path], save: true) { results.append($0) }
            let export = try XCTUnwrap(host.captured as? UIDocumentPickerViewController)
            actions.documentPickerWasCancelled(export)
            actions.documentPickerWasCancelled(export)
            XCTAssertEqual(results, Array(repeating: false, count: index))
        }
        func exports() throws -> Set<String> {
            Set(try manager.contentsOfDirectory(atPath: manager.temporaryDirectory.path)
                .filter { $0.hasPrefix("sportsauce-export-") })
        }
        let existing = try exports()
        actions.calendar(name: "event.ics", contents: "test") { XCTFail("Could not write calendar") }
        XCTAssertEqual(try exports().subtracting(existing).count, 1)
        let share = try XCTUnwrap(host.captured as? UIActivityViewController)
        XCTAssertFalse(host.view.isUserInteractionEnabled)
        share.completionWithItemsHandler?(nil, false, nil, nil)
        XCTAssertTrue(host.view.isUserInteractionEnabled)
        XCTAssertEqual(try exports(), existing)
        actions.calendar(name: "event.ics", contents: "test") { XCTFail("Could not write calendar") }
        let interrupted = try XCTUnwrap(host.captured as? UIActivityViewController)
        XCTAssertFalse(host.view.isUserInteractionEnabled)
        share.completionWithItemsHandler?(nil, false, nil, nil)
        XCTAssertFalse(host.view.isUserInteractionEnabled)
        actions.disconnect()
        interrupted.completionWithItemsHandler?(nil, false, nil, nil)
        XCTAssertTrue(host.view.isUserInteractionEnabled)
        XCTAssertEqual(try exports(), existing)
    }
}

// Capture UIKit controllers without selecting a provider or sending data.
private final class CapturePresenter: UIViewController {
    var captured: UIViewController?
    override func present(_ controller: UIViewController, animated: Bool, completion: (() -> Void)? = nil) {
        captured = controller
        completion?()
    }
}
