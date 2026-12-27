package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

enum class DnsRecordType(val label: String) {
    A("A"),
    AAAA("AAAA"),
    MX("MX"),
    NS("NS"),
    TXT("TXT")
}

data class TlsCertificateInspection(
    val host: String,
    val reachable: Boolean,
    val protocol: String,
    val cipherSuite: String,
    val subjectCn: String,
    val issuerCn: String,
    val validFromIso: String,
    val validToIso: String,
    val daysRemaining: Long,
    val sanDomains: List<String>,
    val sha256Fingerprint: String,
    val handshakeMs: Long,
    val errorReason: String? = null
)

data class DnsResolverCheck(
    val resolverName: String,
    val endpointLabel: String,
    val reachable: Boolean,
    val statusCode: Int,
    val statusText: String,
    val records: List<String>,
    val minTtlSeconds: Int?,
    val latencyMs: Long,
    val errorReason: String? = null
)

data class SslDnsInspectionReport(
    val host: String,
    val recordType: DnsRecordType,
    val tls: TlsCertificateInspection,
    val dnsChecks: List<DnsResolverCheck>,
    val consensusPercent: Int,
    val inspectedAtCairo: String,
    val inspectedAtUtc: String,
    val reportSha256: String
)

object SslDnsInspectorService {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        .withZone(ZoneOffset.UTC)

    fun normalizeHost(raw: String): String {
        val cleaned = raw.trim()
            .lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore(":")
            .trim()
        return if (cleaned.contains(".")) cleaned else "${cleaned.ifBlank { "alphadatapulse" }}.eg"
    }

    fun evaluateTlsSessionMetrics(
        host: String,
        protocol: String,
        cipherSuite: String,
        subjectDn: String,
        issuerDn: String,
        notBeforeEpochMs: Long,
        notAfterEpochMs: Long,
        nowEpochMs: Long,
        sanDomains: List<String>,
        encodedCertBytes: ByteArray?,
        handshakeMs: Long
    ): TlsCertificateInspection {
        val daysLeft = ChronoUnit.DAYS.between(
            Instant.ofEpochMilli(nowEpochMs),
            Instant.ofEpochMilli(notAfterEpochMs)
        )
        val fp = if (encodedCertBytes != null && encodedCertBytes.isNotEmpty()) {
            val digest = MessageDigest.getInstance("SHA-256").digest(encodedCertBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } else {
            ""
        }
        return TlsCertificateInspection(
            host = host,
            reachable = true,
            protocol = protocol.ifBlank { "TLSv1.3" },
            cipherSuite = cipherSuite.ifBlank { "TLS_AES_256_GCM_SHA384" },
            subjectCn = extractCnOrRaw(subjectDn),
            issuerCn = extractCnOrRaw(issuerDn),
            validFromIso = isoDateFormatter.format(Instant.ofEpochMilli(notBeforeEpochMs)),
            validToIso = isoDateFormatter.format(Instant.ofEpochMilli(notAfterEpochMs)),
            daysRemaining = daysLeft,
            sanDomains = sanDomains.distinct().take(8),
            sha256Fingerprint = fp,
            handshakeMs = handshakeMs.coerceAtLeast(1L),
            errorReason = null
        )
    }

    fun computePropagationConsensus(checks: List<DnsResolverCheck>): Int {
        val reachable = checks.filter { it.reachable }
        if (reachable.isEmpty()) return 0
        val normalizedSets = reachable.map { check ->
            check.records.map { it.trim().lowercase().trimEnd('.') }.sorted().joinToString("|")
        }
        val topGroupCount = normalizedSets.groupingBy { it }.eachCount().maxOfOrNull { it.value } ?: 0
        return ((topGroupCount * 100) / checks.size).coerceIn(0, 100)
    }

    suspend fun inspectHost(
        rawHost: String,
        recordType: DnsRecordType
    ): SslDnsInspectionReport = withContext(Dispatchers.IO) {
        val host = normalizeHost(rawHost)
        val now = CryptoTimestampEngine.captureNow()

        val (tls, dnsList) = coroutineScope {
            val tlsDeferred = async { inspectTlsHandshake(host, now.epochMillis) }
            val cfDeferred = async {
                queryDohResolver(
                    resolverName = "Cloudflare",
                    endpointLabel = "1.1.1.1 DoH",
                    baseUrl = "https://cloudflare-dns.com/dns-query",
                    host = host,
                    recordType = recordType
                )
            }
            val googleDeferred = async {
                queryDohResolver(
                    resolverName = "Google DNS",
                    endpointLabel = "8.8.8.8 DoH",
                    baseUrl = "https://dns.google/resolve",
                    host = host,
                    recordType = recordType
                )
            }
            val quad9Deferred = async {
                queryDohResolver(
                    resolverName = "Quad9",
                    endpointLabel = "9.9.9.9 DoH",
                    baseUrl = "https://dns.quad9.net:5053/dns-query",
                    host = host,
                    recordType = recordType
                )
            }
            val tlsResult = tlsDeferred.await()
            val dnsResults = awaitAll(cfDeferred, googleDeferred, quad9Deferred)
            tlsResult to dnsResults
        }

        val consensus = computePropagationConsensus(dnsList)
        val canonical = buildString {
            append(host)
            append("|").append(recordType.label)
            append("|TLS=").append(tls.protocol).append(":").append(tls.sha256Fingerprint)
            append("|CONSENSUS=").append(consensus)
            append("|UTC=").append(now.utcIso)
        }
        val digest = CryptoTimestampEngine.sha256Hex(canonical)

        SslDnsInspectionReport(
            host = host,
            recordType = recordType,
            tls = tls,
            dnsChecks = dnsList,
            consensusPercent = consensus,
            inspectedAtCairo = "${now.cairoDate} ${now.cairoTime}",
            inspectedAtUtc = now.utcIso,
            reportSha256 = digest
        )
    }

    private fun inspectTlsHandshake(host: String, nowEpochMs: Long): TlsCertificateInspection {
        val startNs = System.nanoTime()
        return try {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = (factory.createSocket() as SSLSocket)
            socket.use { sslSocket ->
                sslSocket.soTimeout = 4500
                sslSocket.connect(InetSocketAddress(host, 443), 4500)
                sslSocket.startHandshake()
                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
                val session = sslSocket.session
                val x509 = session.peerCertificates.firstOrNull() as? X509Certificate
                if (x509 == null) {
                    TlsCertificateInspection(
                        host = host,
                        reachable = false,
                        protocol = session.protocol.orEmpty(),
                        cipherSuite = session.cipherSuite.orEmpty(),
                        subjectCn = host,
                        issuerCn = "Unknown",
                        validFromIso = "--",
                        validToIso = "--",
                        daysRemaining = 0L,
                        sanDomains = emptyList(),
                        sha256Fingerprint = "",
                        handshakeMs = elapsedMs,
                        errorReason = "No X.509 certificate presented"
                    )
                } else {
                    val sans = runCatching {
                        x509.subjectAlternativeNames.orEmpty()
                            .mapNotNull { entry -> entry.getOrNull(1)?.toString() }
                    }.getOrDefault(emptyList())
                    evaluateTlsSessionMetrics(
                        host = host,
                        protocol = session.protocol.orEmpty(),
                        cipherSuite = session.cipherSuite.orEmpty(),
                        subjectDn = x509.subjectX500Principal?.name.orEmpty(),
                        issuerDn = x509.issuerX500Principal?.name.orEmpty(),
                        notBeforeEpochMs = x509.notBefore.time,
                        notAfterEpochMs = x509.notAfter.time,
                        nowEpochMs = nowEpochMs,
                        sanDomains = sans,
                        encodedCertBytes = runCatching { x509.encoded }.getOrNull(),
                        handshakeMs = elapsedMs
                    )
                }
            }
        } catch (e: Exception) {
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
            TlsCertificateInspection(
                host = host,
                reachable = false,
                protocol = "Unavailable",
                cipherSuite = "None",
                subjectCn = host,
                issuerCn = "Unreachable",
                validFromIso = "--",
                validToIso = "--",
                daysRemaining = 0L,
                sanDomains = emptyList(),
                sha256Fingerprint = "",
                handshakeMs = elapsedMs,
                errorReason = e.localizedMessage ?: e.javaClass.simpleName
            )
        }
    }

    private fun queryDohResolver(
        resolverName: String,
        endpointLabel: String,
        baseUrl: String,
        host: String,
        recordType: DnsRecordType
    ): DnsResolverCheck {
        val startNs = System.nanoTime()
        return try {
            val encoded = URLEncoder.encode(host, "UTF-8")
            val url = URL("$baseUrl?name=$encoded&type=${recordType.label}")
            val conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("Accept", "application/dns-json")
            }
            val code = conn.responseCode
            val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
            if (code !in 200..299) {
                conn.disconnect()
                return DnsResolverCheck(
                    resolverName = resolverName,
                    endpointLabel = endpointLabel,
                    reachable = false,
                    statusCode = code,
                    statusText = "HTTP $code",
                    records = emptyList(),
                    minTtlSeconds = null,
                    latencyMs = latencyMs,
                    errorReason = "HTTP $code"
                )
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val dnsStatus = json.optInt("Status", -1)
            val answers = json.optJSONArray("Answer")
            val records = mutableListOf<String>()
            var minTtl: Int? = null
            if (answers != null) {
                for (i in 0 until answers.length()) {
                    val obj = answers.optJSONObject(i) ?: continue
                    val data = obj.optString("data").trim()
                    val ttl = obj.optInt("TTL", -1)
                    if (data.isNotBlank()) records.add(data)
                    if (ttl >= 0) {
                        minTtl = minOf(minTtl ?: ttl, ttl)
                    }
                }
            }
            val statusLabel = when (dnsStatus) {
                0 -> "NOERROR"
                2 -> "SERVFAIL"
                3 -> "NXDOMAIN"
                else -> "RCODE_$dnsStatus"
            }
            DnsResolverCheck(
                resolverName = resolverName,
                endpointLabel = endpointLabel,
                reachable = true,
                statusCode = dnsStatus,
                statusText = statusLabel,
                records = records.take(5),
                minTtlSeconds = minTtl,
                latencyMs = latencyMs
            )
        } catch (e: Exception) {
            val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
            DnsResolverCheck(
                resolverName = resolverName,
                endpointLabel = endpointLabel,
                reachable = false,
                statusCode = -1,
                statusText = "ERR",
                records = emptyList(),
                minTtlSeconds = null,
                latencyMs = latencyMs,
                errorReason = e.javaClass.simpleName
            )
        }
    }

    private fun extractCnOrRaw(dn: String): String {
        val cn = dn.split(",")
            .map { it.trim() }
            .firstOrNull { it.startsWith("CN=", ignoreCase = true) }
            ?.substringAfter("=")
            ?.trim()
        return cn?.ifBlank { null } ?: dn.ifBlank { "Unknown" }
    }
}
