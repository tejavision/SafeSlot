package com.safeslot.app.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Every app or item has a category with sensible starter slots,
 * and users can add, rename, or remove as many slots as they want.
 */
@Serializable
enum class SlotCategory(
    val title: String,
    val defaultSlotLabels: List<String>
) {
    SOCIAL("Social Media", listOf("Username / Handle", "Email or Phone", "Password", "Recovery Code")),
    EMAIL("Email & Work", listOf("Email Address", "Password", "2FA Backup Code", "App Link")),
    BANKING("Banking & UPI", listOf("Customer ID / Login", "Password", "UPI ID", "ATM / App PIN", "IFSC / Branch")),
    CARDS("Cards", listOf("Card Holder", "Card Number", "Expiry (MM/YY)", "CVV", "Card PIN")),
    SHOPPING("Shopping & Food", listOf("Phone or Email", "Password", "Registered Address", "Notes")),
    STREAMING("Streaming & Games", listOf("Email / Gamertag", "Password", "Profile PIN", "Plan / Renewal")),
    WIFI("Wi-Fi & Devices", listOf("Network / Device Name", "Password / PIN", "Admin Login", "Location")),
    IDS("IDs & Notes", listOf("ID / Document Name", "Number", "Issued Date", "Expiry Date", "Notes")),
    CUSTOM("Custom", listOf("Label / Username", "Password / Secret", "Extra Info"))
}

@Serializable
data class PasswordSlot(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String = "",
    val isSecret: Boolean = false
)

@Serializable
data class SavedEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: SlotCategory = SlotCategory.SOCIAL,
    val isFavorite: Boolean = false,
    val slots: List<PasswordSlot> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        fun starterFor(category: SlotCategory, name: String = ""): SavedEntry {
            val defaultSlots = category.defaultSlotLabels.map { label ->
                val secret = label.contains("Password", true) ||
                    label.contains("PIN", true) ||
                    label.contains("CVV", true) ||
                    label.contains("Code", true) ||
                    label.contains("Secret", true)
                PasswordSlot(label = label, isSecret = secret)
            }
            return SavedEntry(name = name, category = category, slots = defaultSlots)
        }
    }
}
