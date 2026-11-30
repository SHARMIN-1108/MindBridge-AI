package com.example.mindbridge.service

import android.util.Log
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.NotificationRepository
import com.example.mindbridge.utils.NotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging Service for MindBridge AI.
 * Handles token generation and refresh, and incoming push notifications
 * across foreground, background, and killed application states.
 */
@Suppress("DEPRECATION")
class MindBridgeFirebaseMessagingService : FirebaseMessagingService() {

    @Deprecated("Deprecated in Java")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCMService", "FCM token refreshed: $token")
        MindBridgePrefs.saveFcmToken(token)

        if (MindBridgePrefs.isLoggedIn()) {
            CoroutineScope(Dispatchers.IO).launch {
                NotificationRepository.registerCurrentDeviceToken(applicationContext)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d("FCMService", "Message received from: ${remoteMessage.from}")

        val data = remoteMessage.data
        val title = data["title"]
            ?: remoteMessage.notification?.title
            ?: "MindBridge Notification"

        val message = data["message"]
            ?: data["body"]
            ?: remoteMessage.notification?.body
            ?: "You have a new update."

        val type = data["type"] ?: "SYSTEM"
        val referenceId = data["reference_id"]?.toIntOrNull()
        val referenceType = data["reference_type"]
        val notificationId = data["notification_id"]?.toIntOrNull() ?: (System.currentTimeMillis() % 100000).toInt()

        // Display the notification in the appropriate channel
        NotificationHelper.showNotification(
            context = applicationContext,
            notificationId = notificationId,
            title = title,
            message = message,
            type = type,
            referenceId = referenceId,
            referenceType = referenceType
        )
    }
}
