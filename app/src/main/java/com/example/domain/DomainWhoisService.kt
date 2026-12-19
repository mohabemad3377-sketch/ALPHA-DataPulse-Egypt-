package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class DomainStatus {
    AVAILABLE,
    REGISTERED,
    ERROR
}

data class DomainWhoisRecord(
    val fqdn: String,
    val status: DomainStatus,
    val registrar: String,
    val registeredAt: String,
    val expiresAt: String,
    val nameservers: List<String>,
    val resolvedIps: List<String>,
    val statusFlags: List<String>,
    val source: String,
    val errorMessage: String? = null
)

object DomainWhoisService {

    val supportedTlds = listOf(".com", ".eg", ".io", ".org", ".net", ".ai", ".dev", ".cloud")

    fun normalizeFqdn(rawInput: String, fallbackTld: String): String {
        val cleaned = rawInput.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .replace(Regex("[^a-z0-9.-]"), "")
        if (cleaned.isBlank()) return "alphadatapulse$fallbackTld"
        return if (cleaned.contains(".")) cleaned else "$cleaned$fallbackTld"
    }

    suspend fun lookup(rawInput: String, selectedTld: String): DomainWhoisRecord = withContext(Dispatchers.IO) {
        val fqdn = normalizeFqdn(rawInput, selectedTld)
        try {
            val dnsResult = queryGoogleDns(fqdn)
            val rdapResult = queryRdap(fqdn)

            if (rdapResult != null) {
                return@withContext rdapResult.copy(
                    resolvedIps = dnsResult.ips,
                    nameservers = if (rdapResult.nameservers.isNotEmpty()) rdapResult.nameservers else dnsResult.nameservers
                )
            }

            // Fallback to authoritative DNS status when TLD has no public RDAP (e.g. certain ccTLDs)
            when (dnsResult.dnsStatusCode) {
                3 -> DomainWhoisRecord(
                    fqdn = fqdn,
                    status = DomainStatus.AVAILABLE,
                    registrar = "Unregistered (NXDOMAIN via DNS)",
                    registeredAt = "—",
                    expiresAt = "—",
                    nameservers = emptyList(),
                    resolvedIps = emptyList(),
                    statusFlags = listOf("nxdomain"),
                    source = "DNS-over-HTTPS"
                )
                0 -> DomainWhoisRecord(
                    fqdn = fqdn,
                    status = DomainStatus.REGISTERED,
                    registrar = "Active Registry Zone",
                    registeredAt = "Active DNS Record",
                    expiresAt = "Registry Managed",
                    nameservers = dnsResult.nameservers,
                    resolvedIps = dnsResult.ips,
                    statusFlags = listOf("active-dns"),
                    source = "DNS-over-HTTPS"
                )
                else -> DomainWhoisRecord(
                    fqdn = fqdn,
                    status = DomainStatus.ERROR,
                    registrar = "—",
                    registeredAt = "—",
                    expiresAt = "—",
                    nameservers = emptyList(),
                    resolvedIps = emptyList(),
                    statusFlags = emptyList(),
                    source = "RDAP + DoH",
                    errorMessage = "Lookup unavailable for $fqdn"
                )
            }
        } catch (e: Exception) {
            DomainWhoisRecord(
                fqdn = fqdn,
                status = DomainStatus.ERROR,
                registrar = "—",
                registeredAt = "—",
                expiresAt = "—",
                nameservers = emptyList(),
                resolvedIps = emptyList(),
                statusFlags = emptyList(),
                source = "Network",
                errorMessage = e.localizedMessage ?: "Network unreachable"
            )
        }
    }

    private fun queryRdap(fqdn: String): DomainWhoisRecord? {
        val url = URL("https://rdap.org/domain/$fqdn")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Accept", "application/rdap+json, application/json")
            setRequestProperty("User-Agent", "AlphaDataPulse-Egypt/7.7")
        }
        return try {
            val code = conn.responseCode
            when (code) {
                200 -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    parseRdapJson(fqdn, JSONObject(body))
                }
                404 -> {
                    DomainWhoisRecord(
                        fqdn = fqdn,
                        status = DomainStatus.AVAILABLE,
                        registrar = "Available via RDAP Registry",
                        registeredAt = "Not Registered",
                        expiresAt = "Ready for Registration",
                        nameservers = emptyList(),
                        resolvedIps = emptyList(),
                        statusFlags = listOf("available"),
                        source = "RDAP (rdap.org)"
                    )
                }
                else -> null
            }
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseRdapJson(fqdn: String, json: JSONObject): DomainWhoisRecord {
        var registrar = "ICANN Accredited Registrar"
        val entities = json.optJSONArray("entities")
        if (entities != null) {
            for (i in 0 until entities.length()) {
                val ent = entities.optJSONObject(i) ?: continue
                val roles = ent.optJSONArray("roles")
                var isRegistrar = false
                if (roles != null) {
                    for (r in 0 until roles.length()) {
                        if (roles.optString(r) == "registrar") isRegistrar = true
                    }
                }
                if (isRegistrar) {
                    val vcard = ent.optJSONArray("vcardArray")?.optJSONArray(1)
                    if (vcard != null) {
                        for (v in 0 until vcard.length()) {
                            val item = vcard.optJSONArray(v) ?: continue
                            if (item.optString(0) == "fn") {
                                val fn = item.optString(3)
                                if (fn.isNotBlank()) registrar = fn
                            }
                        }
                    }
                }
            }
        }

        var created = "—"
        var expires = "—"
        val events = json.optJSONArray("events")
        if (events != null) {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                when (ev.optString("eventAction")) {
                    "registration" -> created = ev.optString("eventDate").take(10)
                    "expiration" -> expires = ev.optString("eventDate").take(10)
                }
            }
        }

        val nameservers = mutableListOf<String>()
        val nsArray = json.optJSONArray("nameservers")
        if (nsArray != null) {
            for (i in 0 until nsArray.length()) {
                val ldh = nsArray.optJSONObject(i)?.optString("ldhName").orEmpty()
                if (ldh.isNotBlank()) nameservers.add(ldh.lowercase())
            }
        }

        val statuses = mutableListOf<String>()
        val stArray = json.optJSONArray("status")
        if (stArray != null) {
            for (i in 0 until stArray.length()) {
                val st = stArray.optString(i)
                if (st.isNotBlank()) statuses.add(st)
            }
        }

        return DomainWhoisRecord(
            fqdn = fqdn,
            status = DomainStatus.REGISTERED,
            registrar = registrar,
            registeredAt = created,
            expiresAt = expires,
            nameservers = nameservers.take(4),
            resolvedIps = emptyList(),
            statusFlags = statuses.take(3),
            source = "RDAP (rdap.org)"
        )
    }

    private data class DnsSummary(
        val dnsStatusCode: Int,
        val ips: List<String>,
        val nameservers: List<String>
    )

    private fun queryGoogleDns(fqdn: String): DnsSummary {
        val aJson = fetchDnsJson("https://dns.google/resolve?name=$fqdn&type=A")
        val nsJson = fetchDnsJson("https://dns.google/resolve?name=$fqdn&type=NS")

        val status = aJson?.optInt("Status", -1) ?: -1
        val ips = mutableListOf<String>()
        val answersA = aJson?.optJSONArray("Answer")
        if (answersA != null) {
            for (i in 0 until answersA.length()) {
                val item = answersA.optJSONObject(i) ?: continue
                if (item.optInt("type") == 1) {
                    val data = item.optString("data")
                    if (data.isNotBlank()) ips.add(data)
                }
            }
        }

        val nss = mutableListOf<String>()
        val answersNs = nsJson?.optJSONArray("Answer")
        if (answersNs != null) {
            for (i in 0 until answersNs.length()) {
                val item = answersNs.optJSONObject(i) ?: continue
                if (item.optInt("type") == 2) {
                    val data = item.optString("data").trimEnd('.')
                    if (data.isNotBlank()) nss.add(data)
                }
            }
        }

        return DnsSummary(status, ips.take(3), nss.take(4))
    }

    private fun fetchDnsJson(endpoint: String): JSONObject? {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("Accept", "application/dns-json")
        }
        return try {
            if (conn.responseCode == 200) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(text)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
