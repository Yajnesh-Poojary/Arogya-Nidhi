package com.arogyanidhi.data

/**
 * Plain data classes for Firestore documents.
 * Each class has a no-arg constructor as required by Firestore deserialization.
 */

data class Scheme(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val maxIncomeLimit: Int? = null,
    val requiresBpl: Boolean = false
)

data class Document(
    val id: String = "",
    val name: String = "",
    val schemeId: String = "",
    val description: String = ""
)

data class Hospital(
    val id: String = "",
    val name: String = "",
    val district: String = "",
    val address: String = "",
    val supportedSchemes: String = "", // Comma separated scheme IDs
    val phoneNumber: String = "",
    val websiteUrl: String = ""
)
