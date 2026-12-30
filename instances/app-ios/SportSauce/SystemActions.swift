import PhotosUI
import UniformTypeIdentifiers
import WebKit

/// The app has one scene. Keep modal delegates alive until dismissal, without retaining its controller.
final class SystemActions: NSObject, PHPickerViewControllerDelegate,
                           UIDocumentPickerDelegate, UIAdaptivePresentationControllerDelegate, WKNavigationDelegate {
    private weak var host: UIViewController?
    private weak var modal: UIViewController?
    private weak var blockedSurface: UIView?
    private var publication: ((Bool) -> Void)?
    private var selection: ((Data?, String, String, String?) -> Void)?
    private var operation = UUID()
    private var photoTransfer: Progress?
    private var limit = 0
    private var pdf = false
    private var avatar = false

    init(host: UIViewController) {
        self.host = host
        super.init()
    }

    private var presenter: UIViewController? {
        guard let host, host.viewIfLoaded?.window != nil else { return nil }
        var top = host
        while let next = top.presentedViewController {
            guard !next.isBeingDismissed, !(next is UIAlertController) else { return nil }
            top = next
        }
        return top
    }

    private var available: Bool { publication == nil && selection == nil && presenter != nil }

    func disconnect() {
        host = nil
        modal?.dismiss(animated: false)
        finish(false)
        finishPick(nil)
    }

    func showError(message: String) {
        let alert = UIAlertController(title: nil, message: message, preferredStyle: .alert)
        alert.addAction(UIAlertAction(title: "Закрыть", style: .default))
        presenter?.present(alert, animated: true)
    }

    func shareText(text: String) {
        presentItems([text], save: false) { _ in }
    }

    func shareImage(bytes: Data, name: String, save: Bool) {
        let ext = bytes.starts(with: [0x89, 0x50, 0x4e, 0x47]) ? "png" : "jpg"
        let base = URL(fileURLWithPath: name).deletingPathExtension().lastPathComponent
        temporaryFile(bytes, name: base + "." + ext, save: save) { [weak self] in
            self?.showError(message: "Не удалось подготовить изображение")
        }
    }

    func calendar(name: String, contents: String, failed: @escaping () -> Void) {
        temporaryFile(Data(contents.utf8), name: name, save: false, failed: failed)
    }

    // Called once at process startup, before any new share can own a temporary file.
    static func removeAbandonedExports(in root: URL) {
        let manager = FileManager.default
        let keys: Set<URLResourceKey> = [.isDirectoryKey, .isSymbolicLinkKey]
        guard let entries = try? manager.contentsOfDirectory(at: root, includingPropertiesForKeys: Array(keys))
        else { return }
        for entry in entries {
            let name = entry.lastPathComponent
            guard let prefix = ["sportsauce-export-", "sportsauce-originals-"].first(where: { name.hasPrefix($0) }),
                  UUID(uuidString: String(name.dropFirst(prefix.count))) != nil,
                  let values = try? entry.resourceValues(forKeys: keys),
                  values.isDirectory == true, values.isSymbolicLink == false else { continue }
            try? manager.removeItem(at: entry)
        }
    }

    private func temporaryFile(_ data: Data, name: String, save: Bool, failed: @escaping () -> Void) {
        let manager = FileManager.default
        let folder = manager.temporaryDirectory.appendingPathComponent("sportsauce-export-" + UUID().uuidString)
        let leaf = (name as NSString).lastPathComponent
        guard !data.isEmpty, !["", "/", ".", ".."].contains(leaf),
              leaf.rangeOfCharacter(from: .controlCharacters) == nil else { failed(); return }
        let file = folder.appendingPathComponent(leaf)
        do {
            try manager.createDirectory(at: folder, withIntermediateDirectories: false)
            try data.write(to: file, options: [.atomic, .completeFileProtection])
            presentItems([file], save: save) { _ in try? manager.removeItem(at: folder) }
        } catch {
            try? manager.removeItem(at: folder)
            failed()
        }
    }

    func publishFiles(_ files: [String], save: Bool, done: @escaping (Bool) -> Void) {
        presentItems(files.map { URL(fileURLWithPath: $0) }, save: save, done: done)
    }

    private func presentItems(_ items: [Any], save: Bool, done: @escaping (Bool) -> Void) {
        guard available, let parent = presenter, !items.isEmpty else { done(false); return }
        operation = UUID()
        let id = operation
        publication = done
        let controller: UIViewController
        if save, let urls = items as? [URL] {
            let picker = UIDocumentPickerViewController(forExporting: urls, asCopy: true)
            picker.delegate = self
            controller = picker
        } else {
            let sheet = UIActivityViewController(activityItems: items, applicationActivities: nil)
            sheet.completionWithItemsHandler = { [weak self] _, completed, _, error in
                guard let self, self.operation == id else { return }
                self.finish(completed && error == nil)
                if error != nil { self.showError(message: "Не удалось отправить файл") }
            }
            // The outside tap dismissing a share popover also reaches the Compose
            // surface on iPhone. Block that surface only for the lifetime of this sheet.
            if parent.view.isUserInteractionEnabled {
                blockedSurface = parent.view
                parent.view.isUserInteractionEnabled = false
            }
            controller = sheet
        }
        show(controller, on: parent)
    }

    private func show(_ controller: UIViewController, on parent: UIViewController) {
        modal = controller
        if let popover = controller.popoverPresentationController {
            // The whole Compose surface must not become a touch-through anchor on iPhone.
            if parent.traitCollection.userInterfaceIdiom == .pad {
                popover.sourceView = parent.view
                popover.sourceRect = CGRect(x: parent.view.bounds.midX, y: parent.view.bounds.midY, width: 1, height: 1)
            }
            popover.passthroughViews = []
        }
        parent.present(controller, animated: true)
        // UIKit owns the alert's presentation delegate. Replacing it raises an
        // exception on iOS 18. The action sheet has its own cancel handler.
        if !(controller is UIAlertController) {
            controller.presentationController?.delegate = self
        }
    }

    private func finish(_ completed: Bool) {
        operation = UUID()
        blockedSurface?.isUserInteractionEnabled = true
        blockedSurface = nil
        let done = publication
        publication = nil
        modal = nil
        done?(completed)
    }

    func pick(allowPdf: Bool, maxBytes: Int32, avatar: Bool,
              complete: @escaping (Data?, String, String, String?) -> Void) {
        guard available, let parent = presenter, maxBytes > 0 else { complete(nil, "", "", nil); return }
        operation = UUID()
        let id = operation
        limit = Int(maxBytes)
        pdf = allowPdf
        self.avatar = avatar
        selection = complete
        let choices = UIAlertController(title: "Выберите файл", message: nil, preferredStyle: .actionSheet)
        choices.addAction(UIAlertAction(title: "Фото", style: .default) { [weak self] _ in
            var config = PHPickerConfiguration()
            config.filter = .images
            config.selectionLimit = 1
            let picker = PHPickerViewController(configuration: config)
            picker.delegate = self
            self?.choose(picker, id: id)
        })
        choices.addAction(UIAlertAction(title: "Файлы", style: .default) { [weak self] _ in
            let picker = UIDocumentPickerViewController(forOpeningContentTypes: allowPdf ? [.image, .pdf] : [.image])
            picker.delegate = self
            self?.choose(picker, id: id)
        })
        choices.addAction(UIAlertAction(title: "Отмена", style: .cancel) { [weak self] _ in
            if self?.operation == id { self?.finishPick(nil) }
        })
        show(choices, on: parent)
    }

    private func choose(_ picker: UIViewController, id: UUID) {
        let open = { [weak self] in
            guard let self, self.operation == id, self.selection != nil else { return }
            guard let parent = self.presenter else { self.finishPick(nil); return }
            self.show(picker, on: parent)
        }
        if let transition = modal?.transitionCoordinator,
           transition.animate(alongsideTransition: nil, completion: { _ in open() }) { return }
        DispatchQueue.main.async(execute: open)
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        guard modal === picker else { return }
        picker.dismiss(animated: true)
        modal = nil
        guard let item = results.first?.itemProvider else { finishPick(nil); return }
        let read = reader(document: false)
        photoTransfer = item.loadFileRepresentation(forTypeIdentifier: UTType.image.identifier) { url, _ in read(url) }
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        guard modal === controller else { return }
        if publication != nil { finish(!urls.isEmpty); return }
        modal = nil
        let read = reader(document: true)
        DispatchQueue.global(qos: .userInitiated).async { read(urls.first) }
    }

    private func reader(document: Bool) -> (URL?) -> Void {
        let (id, max, allowPdf, crop) = (operation, limit, pdf, avatar)
        return { [weak self] url in
            let result = Result { () -> SelectedFile in
                guard let url else { throw SelectedFile.Failure.read }
                if document {
                    return try SelectedFile.readDocument(url, maxBytes: max, pdf: allowPdf, avatar: crop)
                }
                return try SelectedFile.read(url, maxBytes: max, pdf: allowPdf, avatar: crop)
            }
            DispatchQueue.main.async {
                guard let self, self.operation == id else { return }
                self.finishPick(result)
            }
        }
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        if modal === controller { cancel() }
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) {
        if modal === presentationController.presentedViewController { cancel() }
    }

    private func cancel() {
        if publication != nil { finish(false) } else { finishPick(nil) }
    }

    private func finishPick(_ result: Result<SelectedFile, Error>?) {
        operation = UUID()
        if result == nil { photoTransfer?.cancel() }
        photoTransfer = nil
        modal = nil
        let complete = selection
        selection = nil
        switch result {
        case .success(let file): complete?(file.data, file.name, file.mime, nil)
        case .failure(let error):
            let message = (error as? SelectedFile.Failure)?.errorDescription ?? "Не удалось прочитать файл"
            complete?(nil, "", "", message)
        case nil: complete?(nil, "", "", nil)
        }
    }

    func receipt(html: String) -> UIView {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .nonPersistent()
        config.defaultWebpagePreferences.allowsContentJavaScript = false
        // Give WebKit a viewport while Compose prepares the first layout.
        let web = WKWebView(frame: host?.viewIfLoaded?.bounds ?? .zero, configuration: config)
        web.navigationDelegate = self
        web.isOpaque = false
        web.backgroundColor = .clear
        web.loadHTMLString(html, baseURL: nil)
        return web
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                 decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        decisionHandler(Self.receiptPolicy(action.request.url, mainFrame: action.targetFrame?.isMainFrame == true))
    }

    static func receiptPolicy(_ url: URL?, mainFrame: Bool) -> WKNavigationActionPolicy {
        mainFrame && url?.absoluteString == "about:blank" ? .allow : .cancel
    }
}
