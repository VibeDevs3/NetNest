package com.vibedevs3.netnest.core.common.network

import java.io.IOException

/** The box answered. A dead session is not the same as being off the home network. */
fun Throwable?.meansBoxOffline(): Boolean {
    if (this == null) return false
    var current: Throwable? = this
    while (current != null) {
        val name = current.javaClass.name
        if (name.contains("HttpException") || name.endsWith("UnauthorizedException")) return false
        if (current is IOException) return true
        current = current.cause
    }
    return false
}
