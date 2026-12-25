package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.DreamCityLogoBadge
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val AUTH_LOG_TAG = "DreamCityAuth"

data class AuthErrorInfo(
    val userMessage: String,
    val diagnosticText: String? = null
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun getAppSigningSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sig = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners?.firstOrNull()
            } else {
                signingInfo?.signingCertificateHistory?.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) {
            "غير متوفر"
        } else {
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }
    } catch (e: Exception) {
        Log.w(AUTH_LOG_TAG, "Unable to read signing SHA-1: ${e.message}")
        "غير متوفر"
    }
}

private fun buildAuthDiagnostic(context: Context, detail: String): String {
    val sha1 = getAppSigningSha1(context)
    val shortDetail = detail.trim().take(180).ifBlank { "بدون تفاصيل إضافية" }
    return "الحزمة: ${context.packageName}\nSHA-1: $sha1\nالتفاصيل: $shortDetail"
}

private fun isLikelyConfigError(detail: String): Boolean {
    val keywords = listOf(
        "28444", "12500", "12501", "Developer console", "developer error", "reauth",
        "[10]", "[16]", "SHA", "not allowed", "unregistered", "configured",
        "caller", "mismatch", "failed", "error", "network", "api exception"
    )
    return keywords.any { detail.contains(it, ignoreCase = true) }
}

private fun getGoogleAppIdSafe(context: Context): String {
    return try {
        val id = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        if (id != 0) context.getString(id) else ""
    } catch (_: Exception) {
        ""
    }
}

fun attemptSilentGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private suspend fun requestGoogleCredentialWithFallback(
    activity: Activity,
    credentialManager: CredentialManager,
    clientId: String
): CustomCredential? {
    val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(primaryOption)
        .build()
    val credential = try {
        credentialManager.getCredential(activity, primaryRequest).credential
    } catch (e: NoCredentialException) {
        Log.w(AUTH_LOG_TAG, "NoCredentialException with GetSignInWithGoogleOption, falling back to GetGoogleIdOption: ${e.message}")
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        credentialManager.getCredential(activity, fallbackRequest).credential
    }
    return if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        credential
    } else {
        null
    }
}

fun launchInteractiveGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorInfo) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            AuthErrorInfo(
                userMessage = "تعذر فتح نافذة تسجيل الدخول بـ Google على هذا الجهاز.",
                diagnosticText = buildAuthDiagnostic(context, "Activity context not found")
            )
        )
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        ""
    }
    val sha1 = getAppSigningSha1(context)
    val googleAppId = getGoogleAppIdSafe(context)
    Log.i(
        AUTH_LOG_TAG,
        "Starting Google Sign-In pkg=${context.packageName} sha1=$sha1 googleAppIdSuffix=${googleAppId.takeLast(8)} clientIdSuffix=${clientId.takeLast(12)}"
    )

    if (clientId.isBlank()) {
        onAuthError(
            AuthErrorInfo(
                userMessage = "ملف إعدادات Firebase غير مكتمل في نسخة البناء هذه.",
                diagnosticText = buildAuthDiagnostic(context, "default_web_client_id is empty")
            )
        )
        return
    }

    scope.launch {
        try {
            val cred = requestGoogleCredentialWithFallback(
                activity = activity,
                credentialManager = credentialManager,
                clientId = clientId
            )
            if (cred != null) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                try {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    Log.i(AUTH_LOG_TAG, "Firebase auth succeeded for pkg=${context.packageName}")
                    onAuthSuccess()
                } catch (authEx: CancellationException) {
                    throw authEx
                } catch (authEx: Exception) {
                    Log.e(AUTH_LOG_TAG, "Firebase signInWithCredential failed", authEx)
                    onAuthError(
                        AuthErrorInfo(
                            userMessage = "تعذر ربط حساب Google بـ Firebase. تأكد من الاتصال بالإنترنت وإعدادات Firebase.",
                            diagnosticText = buildAuthDiagnostic(
                                context,
                                "${authEx::class.java.simpleName}: ${authEx.message.orEmpty()}"
                            )
                        )
                    )
                }
            } else {
                onAuthError(
                    AuthErrorInfo(
                        userMessage = "نوع الحساب المختار غير مدعوم.",
                        diagnosticText = buildAuthDiagnostic(context, "Unexpected credential type")
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_LOG_TAG, "Google Sign-In cancelled/dismissed: ${e.message}", e)
            val detail = e.message.orEmpty()
            if (isLikelyConfigError(detail)) {
                onAuthError(
                    AuthErrorInfo(
                        userMessage = "فشل التحقق من إعدادات التطبيق في Firebase. تأكد من تطابق الحزمة وبصمة SHA-1 في نسخة البناء الحالية.",
                        diagnosticText = buildAuthDiagnostic(context, detail)
                    )
                )
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.e(AUTH_LOG_TAG, "No Google credential available on device", e)
            onAuthError(
                AuthErrorInfo(
                    userMessage = "لم يتم العثور على حساب Google متاح في هذا الجهاز. أضف حساب بريد إلكتروني في إعدادات الهاتف ثم حاول مجدداً.",
                    diagnosticText = buildAuthDiagnostic(context, "NoCredentialException: ${e.message.orEmpty()}")
                )
            )
        } catch (e: GetCredentialException) {
            Log.e(AUTH_LOG_TAG, "Credential Manager error: ${e.type} - ${e.message}", e)
            onAuthError(
                AuthErrorInfo(
                    userMessage = "تعذر إتمام تسجيل الدخول بـ Google. تأكد من تحديث خدمات Google Play والاتصال بالإنترنت.",
                    diagnosticText = buildAuthDiagnostic(context, "${e.type}: ${e.message.orEmpty()}")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_LOG_TAG, "Google Sign-In failed", e)
            onAuthError(
                AuthErrorInfo(
                    userMessage = e.localizedMessage ?: "تعذر تسجيل الدخول بـ Google، حاول مرة أخرى.",
                    diagnosticText = buildAuthDiagnostic(
                        context,
                        "${e::class.java.simpleName}: ${e.message.orEmpty()}"
                    )
                )
            )
        }
    }
}

fun signOutGoogleAccount(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_LOG_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

@Composable
fun CloudAuthScreen(
    appTitle: String,
    subtitle: String,
    onAuthSuccess: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    initialNotice: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorInfo by remember { mutableStateOf<AuthErrorInfo?>(null) }

    LaunchedEffect(Unit) {
        attemptSilentGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {}
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DreamCityLogoBadge(size = 94.dp)
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )

                if (initialNotice != null && errorInfo == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = initialNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                errorInfo?.let { info ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = info.userMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!info.diagnosticText.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = info.diagnosticText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorInfo = null
                        launchInteractiveGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { info ->
                                isLoading = false
                                errorInfo = info
                            },
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("المتابعة باستخدام Google", style = MaterialTheme.typography.titleMedium)
                    }
                }

                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("secondary_auth_action_button")
                    ) {
                        Icon(
                            Icons.Rounded.RestaurantMenu,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = secondaryActionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
