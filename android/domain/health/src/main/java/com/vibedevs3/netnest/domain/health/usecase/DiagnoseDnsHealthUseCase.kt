package com.vibedevs3.netnest.domain.health.usecase

import com.vibedevs3.netnest.domain.health.model.DnsDiagnosticReport
import com.vibedevs3.netnest.domain.health.repository.DnsDiagnosticRepository
import javax.inject.Inject

class DiagnoseDnsHealthUseCase @Inject constructor(
    private val repository: DnsDiagnosticRepository
) {
    suspend operator fun invoke(expectedBoxUrl: String?): DnsDiagnosticReport {
        return repository.diagnoseDnsHealth(expectedBoxUrl)
    }
}
