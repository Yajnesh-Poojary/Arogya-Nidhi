package com.arogyanidhi.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Repository wrapping all Firestore operations.
 * Replaces the old Room DAO layer.
 */
class FirestoreRepository {

    private val db = FirebaseFirestore.getInstance()
    private val schemesRef = db.collection("schemes")
    private val documentsRef = db.collection("documents")
    private val hospitalsRef = db.collection("hospitals")

    suspend fun getAllSchemes(): List<Scheme> {
        return try {
            schemesRef.get().await().documents.mapNotNull { doc ->
                doc.toObject(Scheme::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getDocumentsForSchemes(schemeIds: List<String>): List<Document> {
        if (schemeIds.isEmpty()) return emptyList()
        return try {
            // Firestore 'in' query supports up to 10 items
            val chunks = schemeIds.chunked(10)
            val results = mutableListOf<Document>()
            for (chunk in chunks) {
                val snapshot = documentsRef.whereIn("schemeId", chunk).get().await()
                results.addAll(snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Document::class.java)?.copy(id = doc.id)
                })
            }
            results
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchHospitalsByDistrict(district: String): List<Hospital> {
        return try {
            if (district.isBlank()) {
                // Return all hospitals
                hospitalsRef.get().await().documents.mapNotNull { doc ->
                    doc.toObject(Hospital::class.java)?.copy(id = doc.id)
                }
            } else {
                // Firestore doesn't support LIKE queries, so we fetch all and filter locally
                hospitalsRef.get().await().documents.mapNotNull { doc ->
                    doc.toObject(Hospital::class.java)?.copy(id = doc.id)
                }.filter { it.district.contains(district, ignoreCase = true) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Returns all unique district names from the hospitals collection.
     * Used for filter chips in the UI.
     */
    suspend fun getDistinctDistricts(): List<String> {
        return try {
            hospitalsRef.get().await().documents
                .mapNotNull { doc ->
                    doc.toObject(Hospital::class.java)?.district
                }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Saves the user's eligible scheme IDs to Firestore under their UID.
     * This allows schemes to persist across sessions.
     */
    suspend fun saveUserSchemes(userId: String, schemes: List<Scheme>) {
        try {
            val data = mapOf(
                "schemeIds" to schemes.map { it.id },
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            db.collection("user_results").document(userId).set(data).await()
        } catch (_: Exception) {
            // Best-effort save — don't crash if it fails
        }
    }

    /**
     * Loads previously saved scheme IDs for the user, then fetches the
     * full Scheme objects. Returns empty list if no saved data exists.
     */
    suspend fun loadUserSchemes(userId: String): List<Scheme> {
        return try {
            val doc = db.collection("user_results").document(userId).get().await()
            if (!doc.exists()) return emptyList()

            @Suppress("UNCHECKED_CAST")
            val schemeIds = doc.get("schemeIds") as? List<String> ?: return emptyList()
            if (schemeIds.isEmpty()) return emptyList()

            // Fetch the actual scheme objects
            val allSchemes = getAllSchemes()
            allSchemes.filter { it.id in schemeIds }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Seeds Firestore with default data if the schemes collection is empty.
     */
    suspend fun seedDataIfEmpty() {
        try {
            val existing = schemesRef.limit(1).get().await()
            if (!existing.isEmpty) return

            // Seed schemes
            val schemes = listOf(
                mapOf("id" to "pmjay", "name" to "Ayushman Bharat PM-JAY", "description" to "Provides free health insurance up to 5 Lakhs per family.", "maxIncomeLimit" to null, "requiresBpl" to true),
                mapOf("id" to "state_health", "name" to "State Free Surgery Scheme", "description" to "Free surgeries for low-income families.", "maxIncomeLimit" to 200000, "requiresBpl" to false),
                mapOf("id" to "scheme_senior", "name" to "Senior Citizen Health Care", "description" to "Specialized care for seniors.", "maxIncomeLimit" to null, "requiresBpl" to false)
            )
            for (scheme in schemes) {
                schemesRef.document(scheme["id"] as String).set(scheme).await()
            }

            // Seed documents
            val docs = listOf(
                mapOf("id" to "doc_1", "name" to "Aadhar Card", "schemeId" to "pmjay", "description" to "Required for identity verification."),
                mapOf("id" to "doc_2", "name" to "BPL Ration Card", "schemeId" to "pmjay", "description" to "Proof of Below Poverty Line status."),
                mapOf("id" to "doc_3", "name" to "Income Certificate", "schemeId" to "state_health", "description" to "Required if not BPL."),
                mapOf("id" to "doc_4", "name" to "Age Proof", "schemeId" to "scheme_senior", "description" to "To verify senior citizen status.")
            )
            for (doc in docs) {
                documentsRef.document(doc["id"] as String).set(doc).await()
            }

            // Seed hospitals — real Karnataka government / empaneled hospitals
            val hospitals = listOf(
                mapOf(
                    "id" to "h1", "name" to "KMC Hospital, Mangalore",
                    "district" to "Dakshina Kannada", "address" to "Ambedkar Circle, Mangalore - 575001",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0824-2445858", "websiteUrl" to "https://manipal.edu/kmc-mangalore.html"
                ),
                mapOf(
                    "id" to "h2", "name" to "Government Wenlock Hospital",
                    "district" to "Dakshina Kannada", "address" to "KS Rao Road, Hampankatta, Mangalore - 575001",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0824-2426930", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h3", "name" to "Father Muller Medical College Hospital",
                    "district" to "Dakshina Kannada", "address" to "Kankanady, Mangalore - 575002",
                    "supportedSchemes" to "pmjay,state_health",
                    "phoneNumber" to "0824-2238000", "websiteUrl" to "https://www.fathermuller.in"
                ),
                mapOf(
                    "id" to "h4", "name" to "AJ Institute of Medical Sciences",
                    "district" to "Dakshina Kannada", "address" to "NH 17, Kuntikana, Mangalore - 575004",
                    "supportedSchemes" to "pmjay,state_health",
                    "phoneNumber" to "0824-2225533", "websiteUrl" to "https://www.ajims.edu.in"
                ),
                mapOf(
                    "id" to "h5", "name" to "TMA Pai Hospital, Udupi",
                    "district" to "Udupi", "address" to "Manipal, Udupi - 576104",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0820-2571201", "websiteUrl" to "https://manipal.edu/kmc-manipal.html"
                ),
                mapOf(
                    "id" to "h6", "name" to "District Government Hospital, Udupi",
                    "district" to "Udupi", "address" to "Court Road, Udupi - 576101",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0820-2523533", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h7", "name" to "Victoria Hospital",
                    "district" to "Bengaluru Urban", "address" to "Fort, K.R. Market, Bengaluru - 560002",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "080-26701150", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h8", "name" to "Bowring & Lady Curzon Hospital",
                    "district" to "Bengaluru Urban", "address" to "Shivaji Nagar, Bengaluru - 560001",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "080-25591325", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h9", "name" to "Jayadeva Institute of Cardiovascular Sciences",
                    "district" to "Bengaluru Urban", "address" to "Bannerghatta Road, Bengaluru - 560069",
                    "supportedSchemes" to "pmjay,scheme_senior",
                    "phoneNumber" to "080-26580738", "websiteUrl" to "https://www.jayadevacardiology.com"
                ),
                mapOf(
                    "id" to "h10", "name" to "K.R. Hospital (MMC&RI)",
                    "district" to "Mysuru", "address" to "Irwin Road, Mysuru - 570001",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0821-2520512", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h11", "name" to "JSS Hospital, Mysuru",
                    "district" to "Mysuru", "address" to "MG Road, Mysuru - 570004",
                    "supportedSchemes" to "pmjay,state_health",
                    "phoneNumber" to "0821-2548400", "websiteUrl" to "https://www.jsshospital.in"
                ),
                mapOf(
                    "id" to "h12", "name" to "KIMS Hospital, Hubli",
                    "district" to "Dharwad", "address" to "Vidyanagar, Hubli - 580021",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0836-2373773", "websiteUrl" to "https://www.kimshubli.in"
                ),
                mapOf(
                    "id" to "h13", "name" to "SDM College of Medical Sciences",
                    "district" to "Dharwad", "address" to "Sattur, Dharwad - 580009",
                    "supportedSchemes" to "pmjay,state_health",
                    "phoneNumber" to "0836-2462253", "websiteUrl" to "https://www.sdmcms.ac.in"
                ),
                mapOf(
                    "id" to "h14", "name" to "Belagavi Institute of Medical Sciences (BIMS)",
                    "district" to "Belagavi", "address" to "Dr. B.R. Ambedkar Road, Belagavi - 590001",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0831-2470727", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h15", "name" to "KLE's Dr. Prabhakar Kore Hospital",
                    "district" to "Belagavi", "address" to "Nehru Nagar, Belagavi - 590010",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "0831-2473777", "websiteUrl" to "https://www.klehospital.org"
                ),
                mapOf(
                    "id" to "h16", "name" to "Hassan Institute of Medical Sciences",
                    "district" to "Hassan", "address" to "B.M. Road, Hassan - 573201",
                    "supportedSchemes" to "pmjay,state_health",
                    "phoneNumber" to "08172-268430", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h17", "name" to "McGann District Hospital",
                    "district" to "Shivamogga", "address" to "SH 57, Shivamogga - 577201",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "08182-222043", "websiteUrl" to ""
                ),
                mapOf(
                    "id" to "h18", "name" to "Raichur Institute of Medical Sciences (RIMS)",
                    "district" to "Raichur", "address" to "Hyderabad Road, Raichur - 584102",
                    "supportedSchemes" to "pmjay,state_health,scheme_senior",
                    "phoneNumber" to "08532-226415", "websiteUrl" to ""
                )
            )
            for (hospital in hospitals) {
                hospitalsRef.document(hospital["id"] as String).set(hospital).await()
            }
        } catch (e: Exception) {
            // Silently fail — data may already exist or network unavailable
        }
    }
}

