package com.example.data.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.HostingOrderEntity
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

private fun maskEmailForLog(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return ""
    val atIdx = clean.indexOf('@')
    return if (atIdx > 1) {
        "${clean.first()}***${clean.substring(atIdx)}"
    } else {
        "***"
    }
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", maskEmailForLog(provider.email))
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", maskEmailForLog(currentUser?.email))
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLang: String = "AR",
    val vipAccent: String = "CYAN",
    val lastActiveCairo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCertificateRecord(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val certificateCode: String = "",
    val projectTitle: String = "",
    val ownerName: String = "",
    val category: String = "",
    val resourceUrl: String = "",
    val notes: String = "",
    val cairoTime: String = "",
    val utcTime: String = "",
    val epochMillis: Long = 0L,
    val sha256Hash: String = "",
    val brandSignature: String = "",
    val platformName: String = "",
    val signingAlgorithm: String = "SHA-256",
    val pqcPublicKey: String = "",
    val pqcSignature: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudOrderRecord(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val orderRef: String = "",
    val planId: String = "",
    val planTitle: String = "",
    val segmentLabel: String = "",
    val clientName: String = "",
    val domainOrProject: String = "",
    val regionCode: String = "",
    val billingCycle: String = "",
    val totalPriceUsd: Long = 0L,
    val cairoTime: String = "",
    val utcTime: String = "",
    val epochMillis: Long = 0L,
    val sha256Seal: String = "",
    val signingAlgorithm: String = "SHA-256",
    val pqcSeal: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OperatorActivityRecord(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = "",
    val title: String = "",
    val detail: String = "",
    val surface: String = "APP",
    val status: String = "OK",
    val cairoTime: String = "",
    val utcTime: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMemberApplicationRecord(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val applicationCode: String = "",
    val fullName: String = "",
    val nationalIdNumber: String = "",
    val email: String = "",
    val phone: String = "",
    val organizationOrRole: String = "",
    val requestedTier: String = "",
    val notes: String = "",
    val frontIdPhotoSha256: String = "",
    val backIdPhotoSha256: String = "",
    val idMediaSha256: String = "",
    val approvalStatus: String = MemberApprovalStatus.PENDING.id,
    val reviewerSignature: String = "",
    val reviewerNote: String = "",
    val reviewedAtCairo: String = "",
    val reviewedAtUtc: String = "",
    val cairoTime: String = "",
    val utcTime: String = "",
    val epochMillis: Long = 0L,
    val sha256Seal: String = "",
    val signingAlgorithm: String = "SHA-256",
    val pqcPublicKey: String = "",
    val pqcSignature: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudVaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private val activitySeq = java.util.concurrent.atomic.AtomicInteger(0)

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch observing profile" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<OperatorActivityRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch observing activities" }
        val path = "users/$uid/activities"
        emitAll(
            db.collection("users").document(uid).collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OperatorActivityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCertificates(userId: String): Flow<List<CloudCertificateRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch observing certificates" }
        val path = "users/$uid/certificates"
        emitAll(
            db.collection("users").document(uid).collection("certificates")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudCertificateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        userId: String,
        displayName: String,
        email: String?,
        preferredLang: String,
        vipAccent: String,
        lastActiveCairo: String
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile write" }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existingSnap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Alpha Operator" }.take(100)
            val safeLang = if (preferredLang in listOf("AR", "EN")) preferredLang else "AR"
            val safeAccent = if (vipAccent in listOf("CYAN", "EMERALD", "GOLD")) vipAccent else "CYAN"
            val safeCairo = lastActiveCairo.trim().ifBlank { CryptoTimestampEngine.captureNow().cairoDate }.take(40)

            if (existingSnap.exists()) {
                val updates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (!email.isNullOrBlank()) put("email", email.trim().take(160))
                    put("preferredLang", safeLang)
                    put("vipAccent", safeAccent)
                    put("lastActiveCairo", safeCairo)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updates).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!email.isNullOrBlank()) put("email", email.trim().take(160))
                    put("preferredLang", safeLang)
                    put("vipAccent", safeAccent)
                    put("lastActiveCairo", safeCairo)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncCertificate(userId: String, cert: TimestampCertificateEntity): Result<Unit> {
        val docId = sanitizeDocId(cert.certificateCode)
        val docPath = "users/$userId/certificates/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user certificate write" }
            val ref = db.collection("users").document(uid).collection("certificates").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "projectTitle" to cert.projectTitle.take(160).ifBlank { "Alpha Asset" },
                        "ownerName" to cert.ownerName.take(120).ifBlank { "AboYoussefJokerEgypt 7.7" },
                        "category" to cert.category.take(80).ifBlank { "Document" },
                        "resourceUrl" to cert.resourceUrl.take(300),
                        "notes" to cert.notes.take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("certificateCode", cert.certificateCode.take(40).ifBlank { "ADP-EG-000" })
                    put("projectTitle", cert.projectTitle.take(160).ifBlank { "Alpha Asset" })
                    put("ownerName", cert.ownerName.take(120).ifBlank { "AboYoussefJokerEgypt 7.7" })
                    put("category", cert.category.take(80).ifBlank { "Document" })
                    put("resourceUrl", cert.resourceUrl.take(300))
                    put("notes", cert.notes.take(1000))
                    put("cairoTime", cert.cairoTime.take(40).ifBlank { "2026-12-19 00:00:00" })
                    put("utcTime", cert.utcTime.take(40).ifBlank { "2026-12-19T00:00:00Z" })
                    put("epochMillis", cert.epochMillis.coerceAtLeast(1L))
                    put("sha256Hash", cert.sha256Hash.take(128).ifBlank { "00000000" })
                    put("brandSignature", cert.brandSignature.take(80).ifBlank { "AboYoussefJokerEgypt 7.7" })
                    put("platformName", cert.platformName.take(80).ifBlank { "ALPHA DATAPULSE EGYPT HOSTING" })
                    put("signingAlgorithm", cert.signingAlgorithm.take(60).ifBlank { "SHA-256" })
                    if (cert.pqcPublicKey.isNotBlank()) put("pqcPublicKey", cert.pqcPublicKey.take(256))
                    if (cert.pqcSignature.isNotBlank()) put("pqcSignature", cert.pqcSignature.take(4096))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncOrder(userId: String, order: HostingOrderEntity): Result<Unit> {
        val docId = sanitizeDocId(order.orderRef)
        val docPath = "users/$userId/orders/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user order write" }
            val ref = db.collection("users").document(uid).collection("orders").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "clientName" to order.clientName.take(120).ifBlank { "Client" },
                        "domainOrProject" to order.domainOrProject.take(200),
                        "regionCode" to order.regionCode.take(24).ifBlank { "EG-CAI-01" },
                        "billingCycle" to order.billingCycle.take(60).ifBlank { "Monthly" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("orderRef", order.orderRef.take(40).ifBlank { "ORD-000" })
                    put("planId", order.planId.take(80).ifBlank { "plan" })
                    put("planTitle", order.planTitle.take(140).ifBlank { "Dopamine Cloud" })
                    put("segmentLabel", order.segmentLabel.take(80).ifBlank { "Enterprise" })
                    put("clientName", order.clientName.take(120).ifBlank { "Client" })
                    put("domainOrProject", order.domainOrProject.take(200))
                    put("regionCode", order.regionCode.take(24).ifBlank { "EG-CAI-01" })
                    put("billingCycle", order.billingCycle.take(60).ifBlank { "Monthly" })
                    put("totalPriceUsd", order.totalPriceUsd.toLong().coerceIn(0L, 1_000_000L))
                    put("cairoTime", order.cairoTime.take(40).ifBlank { "2026-12-19 00:00:00" })
                    put("utcTime", order.utcTime.take(40).ifBlank { "2026-12-19T00:00:00Z" })
                    put("epochMillis", order.epochMillis.coerceAtLeast(1L))
                    put("sha256Seal", order.sha256Seal.take(128).ifBlank { "00000000" })
                    put("signingAlgorithm", order.signingAlgorithm.take(60).ifBlank { "SHA-256" })
                    if (order.pqcSeal.isNotBlank()) put("pqcSeal", order.pqcSeal.take(256))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordActivity(
        userId: String,
        actionType: String,
        title: String,
        detail: String,
        surface: String,
        status: String,
        cairoTime: String,
        utcTime: String
    ): Result<Unit> {
        val seq = activitySeq.incrementAndGet() and 0xFFFF
        val docId = sanitizeDocId("act_${System.currentTimeMillis()}_${seq}_${actionType}")
        val docPath = "users/$userId/activities/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user activity write" }
            val ref = db.collection("users").document(uid).collection("activities").document(docId)
            val safeSurface = if (surface in listOf("APP", "WEB", "CLOUD", "MAINT")) surface else "APP"
            val safeStatus = if (status in listOf("OK", "WARN", "FAIL")) status else "OK"
            val payload = mapOf(
                "userId" to uid,
                "actionType" to actionType.take(40).ifBlank { "EVENT" },
                "title" to title.take(160).ifBlank { "Operator Action" },
                "detail" to detail.take(500),
                "surface" to safeSurface,
                "status" to safeStatus,
                "cairoTime" to cairoTime.take(40).ifBlank { "2026-12-19 00:00:00" },
                "utcTime" to utcTime.take(40).ifBlank { "2026-12-19T00:00:00Z" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMemberApplications(userId: String): Flow<List<CloudMemberApplicationRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch observing member applications" }
        val path = "users/$uid/member_applications"
        emitAll(
            db.collection("users").document(uid).collection("member_applications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudMemberApplicationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncMemberApplication(userId: String, member: MemberApplicationEntity): Result<Unit> {
        val docId = sanitizeDocId(member.applicationCode)
        val docPath = "users/$userId/member_applications/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user member application write" }
            val ref = db.collection("users").document(uid).collection("member_applications").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existingStatus = snap.getString("approvalStatus") ?: MemberApprovalStatus.PENDING.id
                if (existingStatus in listOf(MemberApprovalStatus.PENDING.id, MemberApprovalStatus.UNDER_REVIEW.id)) {
                    val targetStatus = member.approvalStatus.takeIf {
                        it in listOf(
                            MemberApprovalStatus.UNDER_REVIEW.id,
                            MemberApprovalStatus.APPROVED.id,
                            MemberApprovalStatus.REJECTED.id
                        )
                    }
                    if (targetStatus != null) {
                        val updates = buildMap<String, Any> {
                            put("approvalStatus", targetStatus)
                            put("reviewerSignature", member.reviewerSignature.ifBlank { BrandConstants.BRAND_SIGNATURE }.take(80))
                            if (member.reviewerNote.isNotBlank()) put("reviewerNote", member.reviewerNote.take(500))
                            put("reviewedAtCairo", member.reviewedAtCairo.ifBlank { member.cairoTime }.take(40))
                            put("reviewedAtUtc", member.reviewedAtUtc.ifBlank { member.utcTime }.take(40))
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                        ref.update(updates).await()
                    }
                }
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("applicationCode", member.applicationCode.take(40).ifBlank { "MEM-EG-000" })
                    put("fullName", member.fullName.take(120).ifBlank { "Alpha Member" })
                    put("nationalIdNumber", CryptoTimestampEngine.maskNationalId(member.nationalIdNumber).take(40))
                    put("email", member.email.take(160).ifBlank { "member@alphadatapulse.eg" })
                    put("phone", member.phone.take(40).ifBlank { "+201000000000" })
                    put("organizationOrRole", member.organizationOrRole.take(120).ifBlank { "Member" })
                    put("requestedTier", member.requestedTier.take(80).ifBlank { "Enterprise" })
                    if (member.notes.isNotBlank()) put("notes", member.notes.take(500))
                    put("frontIdPhotoSha256", member.frontIdPhotoSha256.take(128).ifBlank { "00000000" })
                    put("backIdPhotoSha256", member.backIdPhotoSha256.take(128).ifBlank { "00000000" })
                    put("idMediaSha256", member.idMediaSha256.take(128).ifBlank { "00000000" })
                    put("approvalStatus", MemberApprovalStatus.PENDING.id)
                    put("cairoTime", member.cairoTime.take(40).ifBlank { "2026-12-26 00:00:00" })
                    put("utcTime", member.utcTime.take(40).ifBlank { "2026-12-26T00:00:00Z" })
                    put("epochMillis", member.epochMillis.coerceAtLeast(1L))
                    put("sha256Seal", member.sha256Seal.take(128).ifBlank { "00000000" })
                    put("signingAlgorithm", member.signingAlgorithm.take(60).ifBlank { "SHA-256" })
                    if (member.pqcPublicKey.isNotBlank()) put("pqcPublicKey", member.pqcPublicKey.take(256))
                    if (member.pqcSignature.isNotBlank()) put("pqcSignature", member.pqcSignature.take(4096))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberApplicationStatus(
        userId: String,
        applicationCode: String,
        newStatus: MemberApprovalStatus,
        reviewerSignature: String,
        reviewerNote: String,
        reviewedAtCairo: String,
        reviewedAtUtc: String
    ): Result<Unit> {
        val docId = sanitizeDocId(applicationCode)
        val docPath = "users/$userId/member_applications/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user member review write" }
            val ref = db.collection("users").document(uid).collection("member_applications").document(docId)
            val updates = buildMap<String, Any> {
                put("approvalStatus", newStatus.id)
                put("reviewerSignature", reviewerSignature.trim().ifBlank { BrandConstants.BRAND_SIGNATURE }.take(80))
                if (reviewerNote.isNotBlank()) put("reviewerNote", reviewerNote.trim().take(500))
                put("reviewedAtCairo", reviewedAtCairo.take(40).ifBlank { "2026-12-26 00:00:00" })
                put("reviewedAtUtc", reviewedAtUtc.take(40).ifBlank { "2026-12-26T00:00:00Z" })
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
