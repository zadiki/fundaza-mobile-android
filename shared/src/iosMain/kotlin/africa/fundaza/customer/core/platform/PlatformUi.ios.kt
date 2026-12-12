package africa.fundaza.customer.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ClipEntry
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.localizedStringForCountryCode
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.NSObject
import platform.darwin.dispatch_get_main_queue

/** Network.framework's path monitor: "satisfied" means a usable route to the internet. */
@Composable
actual fun rememberIsOnline(): Boolean {
    var online by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            online = nw_path_get_status(path) == nw_path_status_satisfied
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
        onDispose { nw_path_monitor_cancel(monitor) }
    }
    return online
}

/**
 * The Files picker. The picked file is copied into the app's sandbox
 * (asCopy), so it can be read later without security-scoped access.
 */
@Composable
actual fun rememberDocumentPicker(onPicked: (uri: String, name: String?) -> Unit): (mimeTypes: List<String>) -> Unit {
    val callback by rememberUpdatedState(onPicked)
    val delegate = remember {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
                val path = url.absoluteString ?: return
                callback(path, url.lastPathComponent)
            }
        }
    }
    return { mimeTypes ->
        val types = mimeTypes.mapNotNull { mime ->
            when {
                mime == "application/pdf" -> UTTypePDF
                mime.startsWith("image/") -> UTTypeImage
                else -> UTType.typeWithMIMEType(mime)
            }
        }
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
        picker.delegate = delegate
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }
}

private fun topViewController() =
    UIApplication.sharedApplication.keyWindow?.rootViewController?.let { root ->
        var top = root
        while (top.presentedViewController != null) top = top.presentedViewController!!
        top
    }

@Composable
actual fun AskForNotifications() {
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (asked) return@LaunchedEffect
        asked = true
        // iOS shows its prompt only the first time; later calls just report the answer.
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
        ) { granted, _ ->
            if (granted) IosPush.onAuthorized?.invoke()
        }
    }
}

/**
 * iOS tells the sending country from the phone's region setting, which needs
 * no permission, so there is nothing to ask.
 */
@Composable
actual fun AskForLocationOnce(onGranted: () -> Unit) = Unit

actual fun countryDisplayName(iso2: String): String? =
    NSLocale(localeIdentifier = "en").localizedStringForCountryCode(iso2)

actual fun plainTextClipEntry(label: String, text: String): ClipEntry = ClipEntry.withPlainText(text)

/** Lets the Swift side register for remote notifications once the customer allows them. */
object IosPush {
    var onAuthorized: (() -> Unit)? = null
}
