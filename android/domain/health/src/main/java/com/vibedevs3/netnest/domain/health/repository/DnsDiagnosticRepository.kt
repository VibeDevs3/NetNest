package com.vibedevs3.netnest.domain.health.repository

import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport

interface DnsDiagnosticRepository {
    suspend fun diagnoseDnsHealth(expectedBoxUrl: String?): DnsDiagnosticReport
}
