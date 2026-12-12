import FirebaseCore
import FirebaseMessaging
import Shared
import SwiftUI
import UserNotifications

@main
struct FundazaApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea(.all)
        }
    }
}

/// The shared Compose UI, which is the whole app.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(identityVerifier: SumsubVerifier())
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

final class AppDelegate: NSObject, UIApplicationDelegate, MessagingDelegate, UNUserNotificationCenterDelegate {

    private let pushTokens = FirebasePushTokens()

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // Push needs the Firebase project's GoogleService-Info.plist. Without it the app
        // still runs; it just never registers a device, and the server emails and texts instead.
        let pushConfigured = Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil
        if pushConfigured {
            FirebaseApp.configure()
            Messaging.messaging().delegate = self
            UNUserNotificationCenter.current().delegate = self
            IosPush.shared.onAuthorized = {
                DispatchQueue.main.async { UIApplication.shared.registerForRemoteNotifications() }
            }
        }

        let info = Bundle.main.infoDictionary ?? [:]
        MainViewControllerKt.startFundazaIos(
            apiBaseUrl: info["FundazaApiBaseUrl"] as? String ?? "https://app.fundaza.africa/",
            versionName: info["CFBundleShortVersionString"] as? String ?? "",
            debug: (info["FundazaDebug"] as? String) == "YES",
            pushTokens: pushConfigured ? pushTokens : nil
        )
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    /// Firebase issued or rotated this install's token.
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let token = fcmToken else { return }
        MainViewControllerKt.onNewPushToken(token: token)
    }

    /// Show transfer updates while the app is open, as they look when it is not.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .list])
    }
}

/// Hands the shared code this install's FCM token.
final class FirebasePushTokens: IosPushTokenProvider {
    func currentToken(completion: @escaping (String?) -> Void) {
        Messaging.messaging().token { token, _ in completion(token) }
    }
}
