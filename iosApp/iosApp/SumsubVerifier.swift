import IdensicMobileSDK
import Shared

/// Sumsub's own capture screens (document photo and selfie), as on Android.
/// The provider decides the documents; the server still decides the screening.
final class SumsubVerifier: IdentityVerifier {

    func launch(
        token: String,
        freshToken: @escaping () -> String?,
        onSubmitted: @escaping () -> Void,
        onClosed: @escaping () -> Void,
        onFailed: @escaping (String) -> Void
    ) {
        let sdk = SNSMobileSDK(accessToken: token)
        guard sdk.isReady else {
            onFailed("Something interrupted the verification. Try again to pick up where you left off.")
            return
        }
        sdk.locale = Locale.current.identifier
        #if DEBUG
        sdk.isDebug = true
        #endif

        // Asks the server for a new token off the main thread; the token is only held in memory.
        sdk.setTokenExpirationHandler { onComplete in
            DispatchQueue.global(qos: .userInitiated).async { onComplete(freshToken()) }
        }

        var submitted = false
        sdk.onStatusDidChange { sdk, _ in
            switch sdk.status {
            case .pending:
                // Everything has been sent and the provider is reviewing it.
                if !submitted {
                    submitted = true
                    onSubmitted()
                }
            case .failed:
                onFailed("Something interrupted the verification. Try again to pick up where you left off.")
            default:
                break
            }
        }
        sdk.onDidDismiss { _ in onClosed() }

        sdk.present()
    }
}
