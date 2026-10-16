package com.vibedevs3.netnest.domain.auth.exception

class AdminAlreadyExistsException(
    message: String = "Admin account already exists on this NetNest Box."
) : Exception(message)

class InvalidCredentialsException(
    message: String = "Incorrect administrator username or password."
) : Exception(message)

class RateLimitedException(
    message: String = "Too many login attempts. Please try again later."
) : Exception(message)

class UnauthorizedException(
    message: String = "Session expired or unauthorized. Please log in again."
) : Exception(message)

class BoxUnreachableException(
    message: String = "NetNest Box is currently unreachable. Check your LAN connection.",
    cause: Throwable? = null
) : Exception(message, cause)
