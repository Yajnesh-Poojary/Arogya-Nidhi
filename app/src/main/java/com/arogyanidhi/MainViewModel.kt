package com.arogyanidhi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arogyanidhi.data.*
import com.arogyanidhi.domain.EligibilityEngine
import com.arogyanidhi.domain.FamilyDetails
import com.arogyanidhi.network.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirestoreRepository()
    private val engine = EligibilityEngine()

    private val _eligibleSchemes = MutableStateFlow<List<Scheme>>(emptyList())
    val eligibleSchemes: StateFlow<List<Scheme>> = _eligibleSchemes.asStateFlow()

    private val _documents = MutableStateFlow<List<Document>>(emptyList())
    val documents: StateFlow<List<Document>> = _documents.asStateFlow()

    private val _hospitals = MutableStateFlow<List<Hospital>>(emptyList())
    val hospitals: StateFlow<List<Hospital>> = _hospitals.asStateFlow()

    private val _aiSummary = MutableStateFlow<String>("Loading explanation...")
    val aiSummary: StateFlow<String> = _aiSummary.asStateFlow()

    // Replace with your Groq API Key
    private val groqApiKey = "YOUR_GROQ_API_KEY"

    init {
        // Seed Firestore with default data if empty
        viewModelScope.launch {
            repository.seedDataIfEmpty()
        }
    }

    fun submitQuiz(details: FamilyDetails) {
        viewModelScope.launch {
            val allSchemes = repository.getAllSchemes()
            val eligible = engine.evaluateEligibility(details, allSchemes)
            _eligibleSchemes.value = eligible

            if (eligible.isNotEmpty()) {
                fetchDocuments(eligible.map { it.id })
                fetchAiSummary(details, eligible)
            } else {
                _aiSummary.value = "Based on the details provided, we couldn't find matching schemes currently. Please visit your nearest health center for personal counseling."
            }
        }
    }

    private fun fetchDocuments(schemeIds: List<String>) {
        viewModelScope.launch {
            _documents.value = repository.getDocumentsForSchemes(schemeIds)
        }
    }

    fun searchHospitals(district: String) {
        viewModelScope.launch {
            _hospitals.value = repository.searchHospitalsByDistrict(district)
        }
    }

    private fun fetchAiSummary(details: FamilyDetails, schemes: List<Scheme>) {
        viewModelScope.launch {
            _aiSummary.value = "Generating explanation..."
            try {
                val schemeNames = schemes.joinToString { it.name }
                val prompt = "A family has an annual income of ${details.annualIncome}, BPL status: ${details.isBpl}, occupation: ${details.occupation}. They are eligible for: $schemeNames. In 2-3 short, empathetic sentences, explain why these schemes are good for them and encourage them to use them. Do not use markdown."
                
                val request = ChatRequest(
                    messages = listOf(ChatMessage("user", prompt))
                )
                
                // Note: Authorization header needs "Bearer " prefix
                val response = RetrofitInstance.api.getChatCompletion("Bearer $groqApiKey", request)
                if (response.choices.isNotEmpty()) {
                    _aiSummary.value = response.choices.first().message.content
                }
            } catch (e: Exception) {
                _aiSummary.value = "You are eligible for these schemes! They provide financial protection for your medical needs. Make sure to keep your documents ready."
            }
        }
    }
}
