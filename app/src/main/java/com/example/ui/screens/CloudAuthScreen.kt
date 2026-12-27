package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.DreamCityLogoBadge
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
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
    val shortDetail = detail.trim().take(200).ifBlank { "بدون تفاصيل إضافية" }
    return "الحزمة: ${context.packageName}\nSHA-1: $sha1\nالتفاصيل: $shortDetail"
}

private fun isLikelyConfigError(detail: String): Boolean {
    val keywords = listOf(
        "28444", "12500", "12501", "Developer console", "developer error", "reauth",
        "[10]", "[16]", "SHA", "not allowed", "unregistered", "configured",
        "caller", "mismatch", "failed", "error", "network", "api exception",
        "no credentials", "credential provider"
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

/**
 * Ensures the signed-in FirebaseUser has freshly reloaded profile claims (`email`, `email_verified`)
 * before Firestore security rules evaluate admin/staff/customer listeners.
 */
suspend fun refreshFirebaseUserToken() {
    val user = Firebase.auth.currentUser ?: return
    try {
        user.reload().await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_LOG_TAG, "user.reload() skipped: ${e.message}")
    }
    try {
        user.getIdToken(true).await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_LOG_TAG, "user.getIdToken(true) skipped: ${e.message}")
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
        scope.launch {
            refreshFirebaseUserToken()
            onAuthSuccess()
        }
        return
    }
    // Complete any pending browser OAuth redirect result from Firebase Auth
    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
        pending.addOnSuccessListener { result ->
            if (result.user != null) {
                scope.launch {
                    refreshFirebaseUserToken()
                    onAuthSuccess()
                }
            } else {
                onUnauthenticated()
            }
        }.addOnFailureListener {
            onUnauthenticated()
        }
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
                refreshFirebaseUserToken()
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
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialCancellationException) {
        if (isLikelyConfigError(e.message.orEmpty())) {
            Log.w(AUTH_LOG_TAG, "Config cancellation in GetSignInWithGoogleOption, trying GetGoogleIdOption: ${e.message}")
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()
            credentialManager.getCredential(activity, fallbackRequest).credential
        } else {
            throw e
        }
    } catch (e: GetCredentialException) {
        Log.w(AUTH_LOG_TAG, "GetCredentialException (${e.type}) with GetSignInWithGoogleOption, trying GetGoogleIdOption: ${e.message}")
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

private fun startFreshBrowserOAuth(
    activity: Activity,
    context: Context,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorInfo) -> Unit
) {
    val provider = OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .addCustomParameter("prompt", "select_account")
        .build()

    Firebase.auth.startActivityForSignInWithProvider(activity, provider)
        .addOnSuccessListener { result ->
            if (result.user != null) {
                Log.i(AUTH_LOG_TAG, "Browser Google Sign-In succeeded for ${result.user?.email}")
                scope.launch {
                    refreshFirebaseUserToken()
                    onAuthSuccess()
                }
            } else {
                onAuthError(
                    AuthErrorInfo(
                        userMessage = "لم يتم إرجاع بيانات الحساب من Google.",
                        diagnosticText = buildAuthDiagnostic(context, "OAuthProvider result.user is null")
                    )
                )
            }
        }
        .addOnFailureListener { e ->
            Log.e(AUTH_LOG_TAG, "Browser Google Sign-In failed", e)
            onAuthError(
                AuthErrorInfo(
                    userMessage = "تعذر تسجيل الدخول عبر المتصفح. تأكد من اتصال الإنترنت وحاول مجدداً.",
                    diagnosticText = buildAuthDiagnostic(context, "${e::class.java.simpleName}: ${e.message.orEmpty()}")
                )
            )
        }
}

/**
 * Fallback real Google Sign-In via Firebase Auth's web OAuth handler.
 * Produces a genuine verified Google FirebaseUser (`email_verified == true`)
 * even on devices where Play Services Credential Manager fails (e.g. 28444 / 12500 / SHA-1 mismatch).
 */
fun launchBrowserGoogleSignIn(
    context: Context,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorInfo) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            AuthErrorInfo(
                userMessage = "تعذر فتح متصفح تسجيل الدخول على هذا الجهاز.",
                diagnosticText = buildAuthDiagnostic(context, "Activity context not found")
            )
        )
        return
    }
    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
        pending.addOnSuccessListener { result ->
            if (result.user != null) {
                Log.i(AUTH_LOG_TAG, "Completed pending browser Google Sign-In")
                scope.launch {
                    refreshFirebaseUserToken()
                    onAuthSuccess()
                }
            } else {
                startFreshBrowserOAuth(activity, context, scope, onAuthSuccess, onAuthError)
            }
        }.addOnFailureListener { e ->
            Log.w(AUTH_LOG_TAG, "Stale pending browser Google Sign-In failed, launching fresh OAuth: ${e.message}")
            startFreshBrowserOAuth(activity, context, scope, onAuthSuccess, onAuthError)
        }
        return
    }

    startFreshBrowserOAuth(activity, context, scope, onAuthSuccess, onAuthError)
}

fun launchInteractiveGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    allowAutoBrowserFallback: Boolean,
    onAutoFallbackToBrowser: () -> Unit,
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

    fun handleFallbackOrError(errorInfo: AuthErrorInfo) {
        if (allowAutoBrowserFallback) {
            onAutoFallbackToBrowser()
        } else {
            onAuthError(errorInfo)
        }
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
                    refreshFirebaseUserToken()
                    Log.i(AUTH_LOG_TAG, "Firebase auth succeeded for pkg=${context.packageName}")
                    onAuthSuccess()
                } catch (authEx: CancellationException) {
                    throw authEx
                } catch (authEx: Exception) {
                    Log.e(AUTH_LOG_TAG, "Firebase signInWithCredential failed", authEx)
                    handleFallbackOrError(
                        AuthErrorInfo(
                            userMessage = "تعذر ربط حساب Google بالخادم. اضغط على «الدخول بحساب Google عبر المتصفح» بالأسفل.",
                            diagnosticText = buildAuthDiagnostic(
                                context,
                                "${authEx::class.java.simpleName}: ${authEx.message.orEmpty()}"
                            )
                        )
                    )
                }
            } else {
                handleFallbackOrError(
                    AuthErrorInfo(
                        userMessage = "نوع الحساب المختار غير مدعوم. جرّب زر «الدخول عبر المتصفح» بالأسفل.",
                        diagnosticText = buildAuthDiagnostic(context, "Unexpected credential type")
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_LOG_TAG, "Google Sign-In cancelled/dismissed: ${e.message}", e)
            val detail = e.message.orEmpty()
            if (isLikelyConfigError(detail)) {
                handleFallbackOrError(
                    AuthErrorInfo(
                        userMessage = "فشلت الطريقة السريعة على هذا الجهاز. اضغط على «الدخول عبر المتصفح» بالأسفل للدخول مباشرة بحسابك.",
                        diagnosticText = buildAuthDiagnostic(context, detail)
                    )
                )
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.e(AUTH_LOG_TAG, "No Google credential available on device", e)
            handleFallbackOrError(
                AuthErrorInfo(
                    userMessage = "لم يُعثر على حساب Google جاهز في خدمات الهاتف. اضغط على «الدخول عبر المتصفح» بالأسفل.",
                    diagnosticText = buildAuthDiagnostic(context, "NoCredentialException: ${e.message.orEmpty()}")
                )
            )
        } catch (e: GetCredentialException) {
            Log.e(AUTH_LOG_TAG, "Credential Manager error: ${e.type} - ${e.message}", e)
            handleFallbackOrError(
                AuthErrorInfo(
                    userMessage = "حدث خطأ في خدمات Google بالهاتف. اضغط على «الدخول عبر المتصفح» بالأسفل للدخول مباشرة بحسابك.",
                    diagnosticText = buildAuthDiagnostic(context, "${e.type}: ${e.message.orEmpty()}")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_LOG_TAG, "Google Sign-In failed", e)
            handleFallbackOrError(
                AuthErrorInfo(
                    userMessage = e.localizedMessage ?: "تعذر تسجيل الدخول السريع. جرّب «الدخول عبر المتصفح» بالأسفل.",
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var isBrowserLoading by remember { mutableStateOf(false) }
    var autoBrowserFallbackAttempted by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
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

    // Check pending browser OAuth redirect whenever returning to this app from Chrome/CustomTab
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Firebase.auth.currentUser != null) {
                    scope.launch {
                        refreshFirebaseUserToken()
                        onAuthSuccess()
                    }
                } else {
                    val pending = Firebase.auth.pendingAuthResult
                    if (pending != null) {
                        isBrowserLoading = true
                        pending.addOnSuccessListener { result ->
                            if (result.user != null) {
                                scope.launch {
                                    refreshFirebaseUserToken()
                                    isBrowserLoading = false
                                    onAuthSuccess()
                                }
                            } else {
                                isBrowserLoading = false
                            }
                        }.addOnFailureListener {
                            isBrowserLoading = false
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DreamCityLogoBadge(size = 86.dp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                val noticeText = statusNotice ?: initialNotice
                if (noticeText != null && errorInfo == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = noticeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                errorInfo?.let { info ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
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
                                    color = MaterialTheme.colorScheme.surfaceVariant,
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cb?.setPrimaryClip(ClipData.newPlainText("DreamCityAuthError", info.diagnosticText))
                                            Toast.makeText(context, "تم نسخ تفاصيل الخطأ", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "نسخ التفاصيل",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("نسخ التفاصيل", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Primary: Native Jetpack Credential Manager Google Sign-In (with auto fallback to browser OAuth)
                Button(
                    onClick = {
                        isLoading = true
                        errorInfo = null
                        statusNotice = null
                        launchInteractiveGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            allowAutoBrowserFallback = !autoBrowserFallbackAttempted,
                            onAutoFallbackToBrowser = {
                                autoBrowserFallbackAttempted = true
                                isLoading = false
                                isBrowserLoading = true
                                statusNotice = "جارٍ التحويل تلقائياً لتسجيل الدخول بحساب Google / البريد عبر المتصفح…"
                                launchBrowserGoogleSignIn(
                                    context = context,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isBrowserLoading = false
                                        statusNotice = null
                                        onAuthSuccess()
                                    },
                                    onAuthError = { info ->
                                        isBrowserLoading = false
                                        statusNotice = null
                                        errorInfo = info
                                    }
                                )
                            },
                            onAuthSuccess = {
                                isLoading = false
                                statusNotice = null
                                onAuthSuccess()
                            },
                            onAuthError = { info ->
                                isLoading = false
                                statusNotice = null
                                errorInfo = info
                            },
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isBrowserLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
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
                        Text(
                            text = "المتابعة بحساب Google / البريد",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Secondary: Real Firebase Browser OAuth Fallback (works on all devices even when Credential Manager fails)
                OutlinedButton(
                    onClick = {
                        isBrowserLoading = true
                        errorInfo = null
                        statusNotice = null
                        launchBrowserGoogleSignIn(
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isBrowserLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { info ->
                                isBrowserLoading = false
                                errorInfo = info
                            }
                        )
                    },
                    enabled = !isLoading && !isBrowserLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (errorInfo != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    colors = if (errorInfo != null) {
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("google_browser_sign_in_button")
                ) {
                    if (isBrowserLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "الدخول بحساب Google عبر المتصفح",
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "إذا كان لديك أكثر من تطبيق دريم سيتي على نفس الجوال وظهرت قائمة اختيار عند العودة من المتصفح، اختر «$appTitle».",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }

                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    TextButton(
                        onClick = onSecondaryAction,
                        enabled = !isLoading && !isBrowserLoading,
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
