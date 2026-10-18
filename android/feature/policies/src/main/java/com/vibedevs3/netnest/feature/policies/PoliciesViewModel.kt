package com.vibedevs3.netnest.feature.policies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.CreatePolicyUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.UpdatePolicyUseCase
import com.vibedevs3.netnest.domain.profile.model.Profile
import com.vibedevs3.netnest.domain.profile.usecase.ObserveProfilesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class PoliciesViewModel @Inject constructor(
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val observeProfilesUseCase: ObserveProfilesUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val syncPoliciesUseCase: SyncPoliciesUseCase,
    private val createPolicyUseCase: CreatePolicyUseCase,
    private val updatePolicyUseCase: UpdatePolicyUseCase,
    private val addPolicyRuleUseCase: AddPolicyRuleUseCase,
    private val deletePolicyRuleUseCase: DeletePolicyRuleUseCase,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PoliciesUiState())
    val uiState: StateFlow<PoliciesUiState> = _uiState.asStateFlow()

    private val _events = Channel<PoliciesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val domainPattern = Regex("^[a-zA-Z0-9*.-]+\\.[a-zA-Z]{2,}$")

    private var currentProfiles: List<Profile> = emptyList()
    private var currentDevices: List<Device> = emptyList()

    init {
        observeBoxConnection()
        observePersistedPolicies()
    }

    private fun observeBoxConnection() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConnected = !configuredUrl.isNullOrBlank()
                _uiState.update { it.copy(isBoxConnected = isConnected) }

                if (isConnected) {
                    refreshPolicies(isInitial = true)
                }
            }
        }
    }

    private fun observePersistedPolicies() {
        viewModelScope.launch {
            combine(
                observePoliciesUseCase(),
                observeProfilesUseCase(),
                observeDevicesUseCase()
            ) { domainPolicies, domainProfiles, domainDevices ->
                Triple(domainPolicies, domainProfiles, domainDevices)
            }.collect { (domainPolicies, domainProfiles, domainDevices) ->
                currentProfiles = domainProfiles
                currentDevices = domainDevices

                val uiPolicies = domainPolicies.map { it.toUiModel() }
                _uiState.update { current ->
                    val updatedSelected = if (current.selectedPolicy != null) {
                        uiPolicies.find { it.id == current.selectedPolicy.id } ?: uiPolicies.firstOrNull()
                    } else {
                        uiPolicies.firstOrNull()
                    }
                    val scope = computeScope(updatedSelected, domainProfiles, domainDevices)
                    current.copy(
                        policies = uiPolicies,
                        selectedPolicy = updatedSelected,
                        policyScope = scope,
                        isLoading = false
                    )
                }

                if (uiPolicies.isEmpty() && _uiState.value.isBoxConnected && !_uiState.value.isLoading) {
                    createDefaultPolicy()
                }
            }
        }
    }

    private fun computeScope(
        selectedPolicy: PolicyUiModel?,
        profiles: List<Profile>,
        devices: List<Device>
    ): PolicyScopeUiModel {
        if (selectedPolicy == null) return PolicyScopeUiModel()
        val assigned = profiles.filter { it.policyId == selectedPolicy.id }.map { it.name }
        val overrides = devices.filter { it.overridePolicyId == selectedPolicy.id }
            .map { it.customName?.takeIf { name -> name.isNotBlank() } ?: it.name }
        val isDefault = selectedPolicy.id == 1 || selectedPolicy.name.equals("Default Protection", ignoreCase = true)
        return PolicyScopeUiModel(
            assignedProfileNames = assigned,
            overrideDeviceNames = overrides,
            isDefaultPolicy = isDefault
        )
    }

    private fun createDefaultPolicy() {
        viewModelScope.launch {
            createPolicyUseCase(
                name = "Default Protection",
                safeSearch = true,
                safeBrowsing = true,
                parentalControl = true,
                rules = emptyList()
            )
        }
    }

    fun refreshPolicies(isPullToRefresh: Boolean = false, isInitial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) it.copy(isRefreshing = true, errorMessage = null)
                else if (isInitial && it.policies.isEmpty()) it.copy(isLoading = true, errorMessage = null)
                else it.copy(errorMessage = null)
            }

            val result = syncPoliciesUseCase()
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = UiText.StringResource(R.string.policies_error_sync_failed)
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
            }
        }
    }

    fun toggleSafeSearch(enabled: Boolean) {
        val policy = _uiState.value.selectedPolicy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingToggle = "safesearch") }
            val result = updatePolicyUseCase(
                id = policy.id,
                safeSearch = enabled
            )
            _uiState.update { it.copy(updatingToggle = null) }
            if (result.isSuccess) {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_success_policy_updated)))
            } else {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_update_failed)))
            }
        }
    }

    fun toggleSafeBrowsing(enabled: Boolean) {
        val policy = _uiState.value.selectedPolicy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingToggle = "safebrowsing") }
            val result = updatePolicyUseCase(
                id = policy.id,
                safeBrowsing = enabled
            )
            _uiState.update { it.copy(updatingToggle = null) }
            if (result.isSuccess) {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_success_policy_updated)))
            } else {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_update_failed)))
            }
        }
    }

    fun toggleParentalControl(enabled: Boolean) {
        val policy = _uiState.value.selectedPolicy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingToggle = "parental") }
            val result = updatePolicyUseCase(
                id = policy.id,
                parentalControl = enabled
            )
            _uiState.update { it.copy(updatingToggle = null) }
            if (result.isSuccess) {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_success_policy_updated)))
            } else {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_update_failed)))
            }
        }
    }

    fun toggleCategory(categoryKey: String, shouldBlock: Boolean) {
        val policy = _uiState.value.selectedPolicy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingToggle = categoryKey) }
            val existingRule = policy.rules.find {
                it.type.equals("category", ignoreCase = true) && it.target.equals(categoryKey, ignoreCase = true)
            }

            if (shouldBlock) {
                if (existingRule == null) {
                    val result = addPolicyRuleUseCase(
                        policyId = policy.id,
                        type = "category",
                        target = categoryKey.lowercase(Locale.ROOT),
                        action = "block"
                    )
                    _uiState.update { it.copy(updatingToggle = null) }
                    if (result.isFailure) {
                        _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_update_failed)))
                    }
                } else {
                    _uiState.update { it.copy(updatingToggle = null) }
                }
            } else {
                if (existingRule != null) {
                    val result = deletePolicyRuleUseCase(existingRule.id)
                    _uiState.update { it.copy(updatingToggle = null) }
                    if (result.isFailure) {
                        _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_update_failed)))
                    }
                } else {
                    _uiState.update { it.copy(updatingToggle = null) }
                }
            }
        }
    }

    fun selectPolicy(policy: PolicyUiModel) {
        val scope = computeScope(policy, currentProfiles, currentDevices)
        _uiState.update { it.copy(selectedPolicy = policy, policyScope = scope) }
    }

    fun setRulesFilter(filter: RuleFilter) {
        _uiState.update { it.copy(rulesFilter = filter) }
    }

    fun openAddRuleDialog() {
        _uiState.update {
            it.copy(
                isAddingRule = true,
                addRuleTargetInput = "",
                addRuleAction = "block",
                addRuleTargetError = null
            )
        }
    }

    fun closeAddRuleDialog() {
        _uiState.update { it.copy(isAddingRule = false, addRuleTargetError = null) }
    }

    fun onAddRuleTargetChange(input: String) {
        _uiState.update { it.copy(addRuleTargetInput = input, addRuleTargetError = null) }
    }

    fun onAddRuleActionChange(action: String) {
        _uiState.update { it.copy(addRuleAction = action) }
    }

    fun submitAddRule() {
        val state = _uiState.value
        val policy = state.selectedPolicy ?: return

        val rawInput = state.addRuleTargetInput.trim()
        val sanitized = rawInput
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

        if (sanitized.isBlank() || !sanitized.matches(domainPattern)) {
            _uiState.update {
                it.copy(addRuleTargetError = UiText.StringResource(R.string.policies_add_rule_error_invalid_domain))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRule = true) }
            val result = addPolicyRuleUseCase(
                policyId = policy.id,
                type = "domain",
                target = sanitized.lowercase(Locale.ROOT),
                action = state.addRuleAction
            )
            _uiState.update { it.copy(isSubmittingRule = false) }

            if (result.isSuccess) {
                closeAddRuleDialog()
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_success_rule_added)))
            } else {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_add_rule_failed)))
            }
        }
    }

    fun requestDeleteRule(rule: PolicyRuleUiModel) {
        _uiState.update { it.copy(ruleToDelete = rule) }
    }

    fun dismissDeleteRule() {
        _uiState.update { it.copy(ruleToDelete = null) }
    }

    fun executeDeleteRule() {
        val rule = _uiState.value.ruleToDelete ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingRule = true) }
            val result = deletePolicyRuleUseCase(rule.id)
            _uiState.update { it.copy(isDeletingRule = false, ruleToDelete = null) }

            if (result.isSuccess) {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_success_rule_deleted)))
            } else {
                _events.send(PoliciesEvent.ShowMessage(UiText.StringResource(R.string.policies_error_delete_rule_failed)))
            }
        }
    }
}
