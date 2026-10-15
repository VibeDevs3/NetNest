package com.vibedevs3.netnest.domain.auth.exception

import com.vibedevs3.netnest.domain.auth.model.CloudUser

/**
 * Domain exception thrown when a user's account has been successfully created in the identity provider,
 * but dispatching the initial email verification link failed.
 *
 * This allows the presentation layer to keep the user in a recoverable verification-pending state
 * without abandoning the newly created account.
 */
class EmailVerificationDispatchException(
    val user: CloudUser,
    cause: Throwable
) : Exception("User account was created, but dispatching verification email failed.", cause)
