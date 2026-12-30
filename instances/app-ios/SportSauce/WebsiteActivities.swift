import Foundation

/// A scene may receive the same activity at connection and again when it becomes active.
final class WebsiteActivities {
    private var last: NSUserActivity?

    func deliver(_ activity: NSUserActivity, open: (String) -> Bool) {
        guard activity !== last, activity.activityType == NSUserActivityTypeBrowsingWeb,
              let url = activity.webpageURL else { return }
        if open(url.absoluteString) { last = activity }
    }

    func reset() { last = nil }
}
