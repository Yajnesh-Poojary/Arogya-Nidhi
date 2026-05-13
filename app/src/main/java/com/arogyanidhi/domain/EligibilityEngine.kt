package com.arogyanidhi.domain

import com.arogyanidhi.data.Scheme

data class FamilyDetails(
    val annualIncome: Int,
    val isBpl: Boolean,
    val occupation: String,
    val familySize: Int,
    val hasSeniorCitizen: Boolean
)

class EligibilityEngine {

    /**
     * Decision tree logic to filter schemes based on family details.
     */
    fun evaluateEligibility(details: FamilyDetails, allSchemes: List<Scheme>): List<Scheme> {
        val eligibleSchemes = mutableListOf<Scheme>()

        for (scheme in allSchemes) {
            var isEligible = true

            // Check BPL status
            if (scheme.requiresBpl && !details.isBpl) {
                isEligible = false
            }

            // Check Income Limit
            if (scheme.maxIncomeLimit != null && details.annualIncome > scheme.maxIncomeLimit) {
                isEligible = false
            }

            // More complex rules can be added here
            // e.g., if scheme is only for senior citizens
            if (scheme.id == "scheme_senior" && !details.hasSeniorCitizen) {
                isEligible = false
            }

            if (isEligible) {
                eligibleSchemes.add(scheme)
            }
        }

        return eligibleSchemes
    }
}
