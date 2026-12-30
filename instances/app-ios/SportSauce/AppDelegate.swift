import Network
import SportSauceShared
import UIKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    private let network = NWPathMonitor()

    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        SystemActions.removeAbandonedExports(in: FileManager.default.temporaryDirectory)
        network.pathUpdateHandler = { path in
            let transport = path.usesInterfaceType(.wifi) ? "wifi"
                : path.usesInterfaceType(.cellular) ? "cellular"
                : path.usesInterfaceType(.wiredEthernet) ? "ethernet" : "other"
            IosAppKt.networkChanged(online: path.status == .satisfied, transport: transport,
                                    metered: path.isExpensive, constrained: path.isConstrained)
        }
        network.start(queue: .main)
        return true
    }
}
