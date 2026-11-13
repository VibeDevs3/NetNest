package com.vibedevs3.netnest.data.auth.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.vibedevs3.netnest.domain.auth.exception.EmailVerificationDispatchException
import com.vibedevs3.netnest.domain.auth.exception.UnprovisionedRoleException
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Production implementation of [CloudAuthRepository] backed by Firebase Authentication.
 * Handles session observation, Email/Password auth, Google Sign-In, and Firebase token retrieval with role claim preflight.
 */
@Singleton
class FirebaseAuthRepositoryImpl(
    private val firebaseAuth: FirebaseAuth,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val localAuth: AuthRepository? = null
) : CloudAuthRepository {

    @Inject
    constructor(
        firebaseAuth: FirebaseAuth,
        localAuth: AuthRepository
    ) : this(firebaseAuth, Dispatchers.IO, localAuth)

    private val userRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val currentUser: Flow<CloudUser?> = callbackFlow {
        trySend(firebaseAuth.currentUser?.toDomain())
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toDomain())
        }
        val idTokenListener = FirebaseAuth.IdTokenListener { auth ->
            trySend(auth.currentUser?.toDomain())
        }
        firebaseAuth.addAuthStateListener(authListener)
        firebaseAuth.addIdTokenListener(idTokenListener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(authListener)
            firebaseAuth.removeIdTokenListener(idTokenListener)
        }
    }.let { authFlow ->
        merge(authFlow, userRefreshTrigger.map { firebaseAuth.currentUser?.toDomain() })
    }.distinctUntilChanged().flowOn(ioDispatcher)

    override suspend fun signInWithEmail(email: String, password: String): Result<CloudUser> =
        withContext(ioDispatcher) {
            try {
                val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = authResult.user?.toDomain()
                    ?: throw IllegalStateException("Firebase user was null after successful sign-in.")
                Result.success(user)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String?
    ): Result<CloudUser> =
        withContext(ioDispatcher) {
            try {
                val authResult = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
                val firebaseUser = authResult.user
                    ?: throw IllegalStateException("Firebase user was null after successful account creation.")
                if (!displayName.isNullOrBlank()) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(displayName.trim())
                        .build()
                    firebaseUser.updateProfile(profileUpdates).await()
                }
                val domainUser = firebaseUser.toDomain()
                try {
                    firebaseUser.sendEmailVerification().await()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    return@withContext Result.failure(EmailVerificationDispatchException(domainUser, t))
                }
                Result.success(domainUser)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun signInWithGoogle(idToken: String): Result<CloudUser> =
        withContext(ioDispatcher) {
            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = firebaseAuth.signInWithCredential(credential).await()
                val user = authResult.user?.toDomain()
                    ?: throw IllegalStateException("Firebase user was null after successful Google sign-in.")
                Result.success(user)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun signOut(): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                try {
                    localAuth?.logout()
                } catch (_: Exception) {
                    // Local box cleanup must not keep the parent signed in.
                }
                firebaseAuth.signOut()
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    override suspend fun getAccessToken(forceRefresh: Boolean): Result<String> =
        withContext(ioDispatcher) {
            try {
                val user = firebaseAuth.currentUser
                    ?: return@withContext Result.failure(IllegalStateException("No authenticated cloud user found."))

                var tokenResult = user.getIdToken(forceRefresh).await()
                var roleClaim = tokenResult.claims["role"] as? String

                // If role claim is missing and forceRefresh was not requested, bypass cache with force-refresh
                if (roleClaim != "authenticated" && !forceRefresh) {
                    tokenResult = user.getIdToken(true).await()
                    roleClaim = tokenResult.claims["role"] as? String
                }

                if (roleClaim != "authenticated") {
                    return@withContext Result.failure(
                        UnprovisionedRoleException("Account missing Supabase authenticated claim. Please re-authenticate.")
                    )
                }

                val token = tokenResult.token
                    ?: return@withContext Result.failure(IllegalStateException("Firebase ID token was null."))
                Result.success(token)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                firebaseAuth.sendPasswordResetEmail(email.trim()).await()
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun sendEmailVerification(): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                val user = firebaseAuth.currentUser
                    ?: return@withContext Result.failure(IllegalStateException("No authenticated cloud user found to verify."))
                user.sendEmailVerification().await()
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun reloadUser(): Result<CloudUser> =
        withContext(ioDispatcher) {
            try {
                val user = firebaseAuth.currentUser
                    ?: return@withContext Result.failure(IllegalStateException("No authenticated cloud user found to reload."))
                user.reload().await()
                val refreshedUser = firebaseAuth.currentUser?.toDomain()
                    ?: return@withContext Result.failure(IllegalStateException("Firebase user was null after reload."))
                userRefreshTrigger.tryEmit(Unit)
                Result.success(refreshedUser)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    override suspend fun updateProfile(displayName: String?, photoUrl: String?): Result<CloudUser> =
        withContext(ioDispatcher) {
            try {
                val user = firebaseAuth.currentUser
                    ?: return@withContext Result.failure(IllegalStateException("No authenticated cloud user found to update profile."))
                val builder = UserProfileChangeRequest.Builder()
                if (displayName != null) {
                    builder.setDisplayName(displayName.trim())
                }
                if (photoUrl != null) {
                    builder.setPhotoUri(android.net.Uri.parse(photoUrl))
                }
                user.updateProfile(builder.build()).await()
                userRefreshTrigger.tryEmit(Unit)
                val refreshedUser = firebaseAuth.currentUser?.toDomain() ?: user.toDomain()
                Result.success(refreshedUser)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (t is FirebaseAuthInvalidUserException) {
                    localAuth?.logout()
                }
                Result.failure(mapFirebaseException(t))
            }
        }

    private fun FirebaseUser.toDomain(): CloudUser {
        val isGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        val providerName = if (isGoogle) "google" else "password"
        return CloudUser(
            uid = uid,
            email = email,
            displayName = displayName,
            avatarUrl = photoUrl?.toString(),
            isEmailVerified = isEmailVerified,
            provider = providerName
        )
    }

    private fun mapFirebaseException(t: Throwable): Throwable {
        val userFriendlyMessage = when (t) {
            is FirebaseAuthInvalidUserException -> "No account found for this email address."
            is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password."
            is FirebaseAuthUserCollisionException -> "An account with this email address already exists."
            is FirebaseAuthWeakPasswordException -> t.reason ?: "The chosen password is too weak."
            is FirebaseNetworkException -> "Network error. Please check your internet connection."
            is FirebaseTooManyRequestsException -> "Too many attempts. Please try again later."
            else -> t.localizedMessage ?: "Authentication failed."
        }
        return Exception(userFriendlyMessage, t)
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener(Runnable::run) { task ->
            if (continuation.isActive) {
                if (task.isSuccessful) {
                    continuation.resume(task.result)
                } else {
                    continuation.resumeWithException(
                        task.exception ?: IllegalStateException("Firebase task failed without an exception.")
                    )
                }
            }
        }
    }
}
