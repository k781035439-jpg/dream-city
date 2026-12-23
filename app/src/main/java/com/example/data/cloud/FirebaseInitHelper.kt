package com.example.data.cloud

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

/**
 * Ensures FirebaseApp is safely initialized before accessing Firebase.auth or Firestore,
 * preventing startup crashes if a standalone APK was built without google-services.json.
 */
object FirebaseInitHelper {
    private const val TAG = "FirebaseInitHelper"

    fun ensureReady(context: Context): Boolean {
        return try {
            val appContext = context.applicationContext
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(appContext) != null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization unavailable in this build", e)
            false
        }
    }
}
