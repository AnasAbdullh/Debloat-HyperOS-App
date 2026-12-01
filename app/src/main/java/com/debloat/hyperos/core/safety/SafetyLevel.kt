package com.debloat.hyperos.core.safety

import kotlinx.serialization.Serializable

@Serializable
enum class SafetyLevel {
    RECOMMENDED, // Green: Safe to remove (ads, telemetry, bloatware)
    ADVANCED,    // Amber: Safe for most users; minor feature loss
    EXPERT,      // Orange: Core OEM integrations; remove only if replacing functionality
    UNSAFE,      // Red: Bootloop risk or breaks critical system functionality
    UNKNOWN      // Gray: Not listed in curated metadata database
}
