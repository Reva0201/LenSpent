package org.umn.lensspent.data.sync

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

internal data class CloudUser(val id: String, val email: String?, val anonymous: Boolean)

data class CloudAccount(
    val email: String? = null,
    val guest: Boolean = false,
    val emailToVerify: String? = null,
    val needsPassword: Boolean = false
)

internal fun newPkceVerifier(): String {
    val random = ByteArray(32).also(SecureRandom()::nextBytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(random)
}

internal fun pkceChallenge(verifier: String): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(
        MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
    )

internal fun ownerMatches(boundOwner: String?, incoming: String): Boolean =
    boundOwner == null || boundOwner == incoming
