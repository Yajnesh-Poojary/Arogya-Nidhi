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

            // Seed hospitals
            val hospitals = listOf(
                mapOf("id" to "h1", "name" to "District General Hospital", "district" to "Pune", "address" to "Main Road, Pune", "supportedSchemes" to "pmjay,state_health,scheme_senior"),
                mapOf("id" to "h2", "name" to "Sanjeevani Clinic", "district" to "Pune", "address" to "Shivaji Nagar, Pune", "supportedSchemes" to "pmjay"),
                mapOf("id" to "h3", "name" to "Rural Health Center", "district" to "Satara", "address" to "Village X", "supportedSchemes" to "pmjay,state_health")
            )
            for (hospital in hospitals) {
                hospitalsRef.document(hospital["id"] as String).set(hospital).await()
            }
        } catch (e: Exception) {
            // Silently fail — data may already exist or network unavailable
        }
    }
}
