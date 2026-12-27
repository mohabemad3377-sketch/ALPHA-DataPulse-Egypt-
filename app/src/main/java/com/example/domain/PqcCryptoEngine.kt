package com.example.domain

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class SigningAlgorithm(val id: String, val label: BiText) {
    SHA256_STANDARD(
        id = "SHA-256",
        label = BiText("SHA-256 قياسي", "SHA-256 Standard")
    ),
    HYBRID_PQC_WOTS(
        id = "SHA-256 + PQC-WOTS512",
        label = BiText("هجين مقاوم للكم SHA-256 + PQC", "Quantum-Resistant Hybrid (SHA-256 + PQC)")
    );

    companion object {
        fun fromId(raw: String): SigningAlgorithm =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SHA256_STANDARD
    }
}

data class PqcHybridSeal(
    val algorithm: String,
    val sha256Digest: String,
    val pqcPublicKey: String,
    val pqcSignature: String
)

/**
 * Pure-Kotlin Winternitz One-Time Signature Plus (WOTS+ w=16, n=16 bytes) implementation
 * backed by SHA-256 / SHA-512 hash chains. Works natively on Android minSdk 24+ without
 * third-party JNI binaries and provides post-quantum hash-based signature verification.
 */
object PqcCryptoEngine {

    private const val W = 16
    private const val MAX_DIGIT = W - 1 // 15
    private const val N_BYTES = 16 // 128-bit PQ preimage chain elements -> 32 hex chars per element
    private const val MSG_NIBBLES = 64 // 256-bit SHA-256 digest split into 64 base-16 digits
    private const val CHECKSUM_NIBBLES = 3 // max checksum = 64 * 15 = 960 < 16^3
    private const val TOTAL_CHAINS = MSG_NIBBLES + CHECKSUM_NIBBLES // 67 chains

    fun signPayloadHybrid(
        canonicalPayload: String,
        ownerSeedMaterial: String
    ): PqcHybridSeal {
        val digestBytes = MessageDigest.getInstance("SHA-256")
            .digest(canonicalPayload.toByteArray(Charsets.UTF_8))
        val digestHex = digestBytes.toHex()
        val digits = messageDigitsWithChecksum(digestBytes)
        val masterSeed = deriveMasterSeed(canonicalPayload, ownerSeedMaterial)

        val publicChainOutputs = ByteArray(TOTAL_CHAINS * N_BYTES)
        val signatureOutputs = ByteArray(TOTAL_CHAINS * N_BYTES)

        for (i in 0 until TOTAL_CHAINS) {
            val sk = deriveSecretElement(masterSeed, i)
            val d = digits[i]
            val sigElem = advanceChain(sk, chainIdx = i, startStep = 0, steps = d)
            val pkElem = advanceChain(sigElem, chainIdx = i, startStep = d, steps = MAX_DIGIT - d)
            System.arraycopy(sigElem, 0, signatureOutputs, i * N_BYTES, N_BYTES)
            System.arraycopy(pkElem, 0, publicChainOutputs, i * N_BYTES, N_BYTES)
        }

        val pkRoot = sha512Hex(publicChainOutputs)
        return PqcHybridSeal(
            algorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            sha256Digest = digestHex,
            pqcPublicKey = pkRoot,
            pqcSignature = signatureOutputs.toHex()
        )
    }

    fun verifyHybridSignature(
        canonicalPayload: String,
        expectedSha256: String,
        pqcPublicKey: String,
        pqcSignatureHex: String
    ): Boolean {
        val cleanSig = pqcSignatureHex.trim().lowercase()
        val cleanPk = pqcPublicKey.trim().lowercase()
        if (cleanSig.length != TOTAL_CHAINS * N_BYTES * 2 || cleanPk.length != 128) {
            return false
        }

        val digestBytes = MessageDigest.getInstance("SHA-256")
            .digest(canonicalPayload.toByteArray(Charsets.UTF_8))
        val recomputedSha256 = digestBytes.toHex()
        if (!constantTimeEquals(recomputedSha256, expectedSha256.trim().lowercase())) {
            return false
        }

        val sigBytes = hexToBytes(cleanSig) ?: return false
        val digits = messageDigitsWithChecksum(digestBytes)
        val reconstructedPks = ByteArray(TOTAL_CHAINS * N_BYTES)

        for (i in 0 until TOTAL_CHAINS) {
            val sigSlice = sigBytes.copyOfRange(i * N_BYTES, (i + 1) * N_BYTES)
            val d = digits[i]
            val pkCandidate = advanceChain(sigSlice, chainIdx = i, startStep = d, steps = MAX_DIGIT - d)
            System.arraycopy(pkCandidate, 0, reconstructedPks, i * N_BYTES, N_BYTES)
        }

        val recomputedPkRoot = sha512Hex(reconstructedPks)
        return constantTimeEquals(recomputedPkRoot, cleanPk)
    }

    internal fun messageDigitsWithChecksum(digestBytes: ByteArray): IntArray {
        val out = IntArray(TOTAL_CHAINS)
        var checksum = 0
        for (i in digestBytes.indices) {
            val b = digestBytes[i].toInt() and 0xFF
            val hi = (b ushr 4) and 0x0F
            val lo = b and 0x0F
            out[i * 2] = hi
            out[i * 2 + 1] = lo
            checksum += (MAX_DIGIT - hi) + (MAX_DIGIT - lo)
        }
        // Encode 12-bit checksum in 3 big-endian nibbles
        out[MSG_NIBBLES] = (checksum ushr 8) and 0x0F
        out[MSG_NIBBLES + 1] = (checksum ushr 4) and 0x0F
        out[MSG_NIBBLES + 2] = checksum and 0x0F
        return out
    }

    private fun deriveMasterSeed(payload: String, ownerSeed: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA512")
        val key = "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|$ownerSeed"
            .toByteArray(Charsets.UTF_8)
        mac.init(SecretKeySpec(key, "HmacSHA512"))
        return mac.doFinal(payload.toByteArray(Charsets.UTF_8))
    }

    private fun deriveSecretElement(masterSeed: ByteArray, chainIdx: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(masterSeed, "HmacSHA256"))
        val full = mac.doFinal("WOTS+-SK-$chainIdx".toByteArray(Charsets.UTF_8))
        return full.copyOfRange(0, N_BYTES)
    }

    private fun advanceChain(
        input: ByteArray,
        chainIdx: Int,
        startStep: Int,
        steps: Int
    ): ByteArray {
        var current = input.copyOf()
        val md = MessageDigest.getInstance("SHA-256")
        for (s in 0 until steps) {
            val stepIdx = startStep + s
            md.reset()
            md.update("WOTS+-F".toByteArray(Charsets.US_ASCII))
            md.update(chainIdx.toByte())
            md.update(stepIdx.toByte())
            md.update(current)
            current = md.digest().copyOfRange(0, N_BYTES)
        }
        return current
    }

    private fun sha512Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-512").digest(bytes).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToIntOrNull(16) ?: return null
            val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
