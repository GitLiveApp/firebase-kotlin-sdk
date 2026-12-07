// Android-only: setDeliveryMetricsExportToBigQuery exists in the Android SDK alone, so it is the Android actual of the expect.
package dev.gitlive.notes.shared

import com.google.firebase.messaging.FirebaseMessaging

actual fun configureMessagingExports(messaging: FirebaseMessaging) {
    messaging.setDeliveryMetricsExportToBigQuery(true)
}
