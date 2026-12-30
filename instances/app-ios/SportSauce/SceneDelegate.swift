import UIKit
import SportSauceShared

final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?
    private var owner: IosScene?
    private var actions: SystemActions?
    private let activities = WebsiteActivities()

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession,
               options connectionOptions: UIScene.ConnectionOptions) {
        guard let scene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: scene)
        let host = HostController()
        let actions = SystemActions(host: host)
        let result = StartupFailure.start(
            environment: Bundle.main.object(forInfoDictionaryKey: "SportSauceEnvironment") as? String,
            compiledEnvironment: IosAppKt.compiledEnvironment,
            directory: directory
        ) { environment, files, cache in
            try IosAppKt.createScene(environment: environment, files: files, cache: cache, actions: actions) {
                [weak host] light, hidden in
                host?.updateStatus(light: light.boolValue, hidden: hidden.boolValue)
            }
        }
        switch result {
        case .success(let owner):
            self.actions = actions
            self.owner = owner
            host.attach(owner, in: window)
            window.rootViewController = host
        case .failure(let failure):
            actions.disconnect()
            NSLog("SportSauce startup: %@", failure.rawValue)
            window.rootViewController = startupError(failure)
        }
        self.window = window
        window.makeKeyAndVisible()
        if let activity = connectionOptions.userActivities.first(where: { $0.activityType == NSUserActivityTypeBrowsingWeb }) {
            deliver(activity)
        }
    }

    func scene(_ scene: UIScene, continue userActivity: NSUserActivity) {
        deliver(userActivity)
    }

    private func deliver(_ activity: NSUserActivity) {
        activities.deliver(activity) { owner?.openWebsite(url: $0) == true }
    }

    func sceneWillEnterForeground(_ scene: UIScene) { owner?.start() }
    func sceneDidBecomeActive(_ scene: UIScene) { owner?.resume() }
    func sceneWillResignActive(_ scene: UIScene) { owner?.pause() }
    func sceneDidEnterBackground(_ scene: UIScene) { owner?.stop() }
    func sceneDidDisconnect(_ scene: UIScene) {
        actions?.disconnect()
        actions = nil
        activities.reset()
        owner?.destroy()
        window?.rootViewController = nil
        window = nil
        owner = nil
    }

    private func directory(_ kind: FileManager.SearchPathDirectory) throws -> String {
        let manager = FileManager.default
        let base = try manager.url(for: kind, in: .userDomainMask, appropriateFor: nil, create: true)
        let url = base.appendingPathComponent("SportSauce", isDirectory: true)
        try manager.createDirectory(at: url, withIntermediateDirectories: true)
        return url.path
    }

    private func startupError(_ failure: StartupFailure) -> UIViewController {
        let controller = UIViewController()
        let label = UILabel()
        label.text = failure.message
        label.numberOfLines = 0
        label.font = .preferredFont(forTextStyle: .body)
        label.adjustsFontForContentSizeCategory = true
        label.accessibilityIdentifier = "startup_error"
        label.textAlignment = .center
        controller.view.backgroundColor = .systemBackground
        label.translatesAutoresizingMaskIntoConstraints = false
        controller.view.addSubview(label)
        let margins = controller.view.layoutMarginsGuide
        NSLayoutConstraint.activate([
            label.leadingAnchor.constraint(equalTo: margins.leadingAnchor),
            label.trailingAnchor.constraint(equalTo: margins.trailingAnchor),
            label.centerYAnchor.constraint(equalTo: margins.centerYAnchor)
        ])
        return controller
    }
}

private final class HostController: UIViewController, UIGestureRecognizerDelegate {
    private weak var owner: IosScene?
    private var style = UIStatusBarStyle.default
    private var hidden = false
    override var preferredStatusBarStyle: UIStatusBarStyle { style }
    override var prefersStatusBarHidden: Bool { hidden }

    func updateStatus(light: Bool, hidden: Bool) {
        let style: UIStatusBarStyle = light ? .lightContent : .darkContent
        guard self.style != style || self.hidden != hidden else { return }
        self.style = style
        self.hidden = hidden
        setNeedsStatusBarAppearanceUpdate()
    }

    func attach(_ owner: IosScene, in window: UIWindow) {
        self.owner = owner
        let child = owner.controller
        addChild(child)
        child.view.frame = view.bounds
        child.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(child.view)
        child.didMove(toParent: self)
        let edge = UIScreenEdgePanGestureRecognizer(target: self, action: #selector(back(_:)))
        edge.edges = .left
        edge.delegate = self
        // Compose popups are attached above the host view in the scene's window.
        window.addGestureRecognizer(edge)
    }

    func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        presentedViewController == nil && owner?.canGoBack == true
    }

    // Compose installs its own recognizer for focused popups. Let the same dispatcher
    // decide between dismissing an overlay and popping the screen below it.
    func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer,
                           shouldBeRequiredToFailBy otherGestureRecognizer: UIGestureRecognizer) -> Bool {
        otherGestureRecognizer is UIScreenEdgePanGestureRecognizer &&
            presentedViewController == nil && owner?.canGoBack == true
    }

    @objc private func back(_ gesture: UIScreenEdgePanGestureRecognizer) {
        let scale = view.contentScaleFactor
        let point = gesture.location(in: view)
        let x = Float(point.x * scale)
        let y = Float(point.y * scale)
        let progress = min(1, max(0, gesture.translation(in: view).x / max(1, view.bounds.width)))
        switch gesture.state {
        case .began: owner?.beginBack(x: x, y: y)
        case .changed: owner?.moveBack(progress: Float(progress), x: x, y: y)
        case .ended:
            let velocity = gesture.velocity(in: view).x
            owner?.endBack(commit: velocity > 700 || (velocity >= 0 && progress > 0.35))
        case .cancelled, .failed: owner?.endBack(commit: false)
        default: break
        }
    }
}

extension SystemActions: IosActions {
    func publish(files: [String], save: Bool, done: @escaping (KotlinBoolean) -> Void) {
        publishFiles(files, save: save) { done(KotlinBoolean(bool: $0)) }
    }
}
