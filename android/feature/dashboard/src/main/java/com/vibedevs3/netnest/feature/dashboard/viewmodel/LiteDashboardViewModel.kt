package com.vibedevs3.netnest.feature.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetLocalAdminSessionUseCase
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.LoginLocalAdminUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.domain.device.model.Device
import com.vibedevs3.netnest.domain.device.usecase.ObserveDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.SyncDevicesUseCase
import com.vibedevs3.netnest.domain.device.usecase.UpdateDeviceUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetFilteringStateUseCase
import com.vibedevs3.netnest.domain.health.usecase.GetSystemInfoUseCase
import com.vibedevs3.netnest.domain.health.usecase.PauseFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.ProbeBoxHealthUseCase
import com.vibedevs3.netnest.domain.health.usecase.ResumeFilteringUseCase
import com.vibedevs3.netnest.domain.health.usecase.SetFilteringStatusUseCase
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.usecase.AddPolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.DeletePolicyRuleUseCase
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.policy.usecase.SyncPoliciesUseCase
import com.vibedevs3.netnest.feature.dashboard.model.UserUiModel
import com.vibedevs3.netnest.feature.dashboard.model.liteBuiltInCategoryFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiteDashboardViewModel @Inject constructor(
    private val cloudAuthRepository: CloudAuthRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val probeBoxHealthUseCase: ProbeBoxHealthUseCase,
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val syncUserProfileUseCase: SyncUserProfileUseCase,
    private val setFilteringStatusUseCase: SetFilteringStatusUseCase,
    private val getFilteringStateUseCase: GetFilteringStateUseCase,
    private val getSystemInfoUseCase: GetSystemInfoUseCase,
    private val pauseFilteringUseCase: PauseFilteringUseCase,
    private val resumeFilteringUseCase: ResumeFilteringUseCase,
    private val observePoliciesUseCase: ObservePoliciesUseCase,
    private val syncPoliciesUseCase: SyncPoliciesUseCase,
    private val addPolicyRuleUseCase: AddPolicyRuleUseCase,
    private val deletePolicyRuleUseCase: DeletePolicyRuleUseCase,
    private val observeDevicesUseCase: ObserveDevicesUseCase,
    private val syncDevicesUseCase: SyncDevicesUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val getLocalAdminSessionUseCase: GetLocalAdminSessionUseCase? = null,
    private val loginLocalAdminUseCase: LoginLocalAdminUseCase? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiteDashboardUiState())
    val uiState: StateFlow<LiteDashboardUiState> = _uiState.asStateFlow()

    private var reachabilityJob: Job? = null

    init {
        observeCurrentUser()
        observeConfiguredBox()
        observePolicies()
        observeDevices()
        observeBoxSessionExpiration()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            cloudAuthRepository.currentUser.collect { user ->
                _uiState.update { current ->
                    current.copy(user = user?.toUiModel(current.user))
                }
                if (user != null && _uiState.value.user?.role == null) {
                    applyParentProfile(user)
                }
            }
        }
    }

    private fun applyParentProfile(user: CloudUser) {
        viewModelScope.launch {
            val profile = getUserProfileUseCase(user.uid).getOrNull()
                ?: syncUserProfileUseCase(user).getOrNull()
                ?: return@launch
            _uiState.update { current ->
                val base = current.user ?: user.toUiModel()
                val name = profile.displayName?.takeIf { it.isNotBlank() } ?: base.displayName
                val initials = when {
                    name.isNotBlank() -> name.take(2).uppercase()
                    base.email.isNotBlank() -> base.email.take(2).uppercase()
                    else -> "NN"
                }
                current.copy(
                    user = base.copy(
                        displayName = name,
                        initials = initials,
                        role = profile.role ?: base.role,
                        avatarUrl = profile.avatarUrl ?: base.avatarUrl
                    )
                )
            }
        }
    }

    private fun observeConfiguredBox() {
        viewModelScope.launch {
            appSettingsRepository.boxBaseUrl.collect { result ->
                val configuredUrl = result.getOrNull()
                val isConfigured = !configuredUrl.isNullOrBlank()
                _uiState.update { current ->
                    current.copy(
                        isBoxConfigured = isConfigured,
                        configuredBoxUrl = configuredUrl,
                        isBoxReachable = isConfigured && current.isBoxReachable
                    )
                }
                if (!configuredUrl.isNullOrBlank()) {
                    checkBoxReachability(configuredUrl)
                }
            }
        }
    }

    private fun observeBoxSessionExpiration() {
        val sessionUseCase = getLocalAdminSessionUseCase ?: return
        viewModelScope.launch {
            sessionUseCase.sessionExpiredEvents.collect {
                _uiState.update { current ->
                    current.copy(
                        isBoxSessionExpired = true,
                        showReauthPasscodeSheet = true,
                        reauthError = null
                    )
                }
            }
        }
    }

    fun showReauthPasscodeSheet() {
        _uiState.update { it.copy(showReauthPasscodeSheet = true, reauthError = null) }
    }

    fun dismissReauthPasscodeSheet() {
        _uiState.update { it.copy(showReauthPasscodeSheet = false, reauthError = null) }
    }

    fun reauthenticateBox(passcode: String) {
        if (_uiState.value.isReauthenticating) return
        if (passcode.isBlank()) {
            _uiState.update { it.copy(reauthError = "Passcode cannot be empty") }
            return
        }
        _uiState.update { it.copy(isReauthenticating = true, reauthError = null) }
        viewModelScope.launch {
            val loginUseCase = loginLocalAdminUseCase
            if (loginUseCase != null) {
                val result = loginUseCase(passcode)
                if (result.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isReauthenticating = false,
                            isBoxSessionExpired = false,
                            showReauthPasscodeSheet = false,
                            reauthError = null,
                            userMessage = "Re-authenticated with NetNest Box successfully"
                        )
                    }
                    refreshDashboard(isPullToRefresh = false)
                } else {
                    val error = result.exceptionOrNull()
                    val message = when (error) {
                        is InvalidCredentialsException -> "Incorrect passcode"
                        is RateLimitedException -> "Too many failed attempts. Please wait 5 minutes."
                        is BoxUnreachableException -> "Cannot connect to NetNest Box"
                        else -> error?.localizedMessage ?: "Authentication failed"
                    }
                    _uiState.update { it.copy(isReauthenticating = false, reauthError = message) }
                }
            } else {
                _uiState.update { it.copy(isReauthenticating = false, reauthError = "Authentication service unavailable") }
            }
        }
    }

    fun retryBoxConnection() {
        val url = _uiState.value.configuredBoxUrl ?: return
        checkBoxReachability(url, isPullToRefresh = false)
    }

    fun refreshDashboard(isPullToRefresh: Boolean = false) {
        val url = _uiState.value.configuredBoxUrl
        if (!url.isNullOrBlank()) {
            checkBoxReachability(url, isPullToRefresh = isPullToRefresh)
        } else {
            if (isPullToRefresh) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun onResumeRevalidate() {
        val url = _uiState.value.configuredBoxUrl ?: return
        val lastChecked = _uiState.value.lastCheckedTimestamp
        val now = System.currentTimeMillis()
        if (lastChecked == null || (now - lastChecked) > 5_000L || !_uiState.value.isBoxReachable) {
            checkBoxReachability(url, isPullToRefresh = false)
        }
    }

    private fun checkBoxReachability(url: String, isPullToRefresh: Boolean = false) {
        reachabilityJob?.cancel()
        reachabilityJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingReachability = true,
                    isRefreshing = isPullToRefresh || it.isRefreshing
                )
            }
            val probeResult = probeBoxHealthUseCase(url)
            val boxHealth = probeResult.getOrNull()
            val isReachable = probeResult.isSuccess && (boxHealth?.isHealthy == true)
            val isFiltering = boxHealth?.filteringEnabled ?: true
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isBoxReachable = isReachable,
                    isCheckingReachability = false,
                    isRefreshing = false,
                    lastCheckedTimestamp = now,
                    isFilteringEnabled = if (isReachable) isFiltering else it.isFilteringEnabled
                )
            }
            if (isReachable) {
                fetchBoxData()
            }
        }
    }

    private fun fetchBoxData() {
        viewModelScope.launch {
            try {
                coroutineScope {
                    val filteringDeferred = async { getFilteringStateUseCase() }
                    val systemDeferred = async { getSystemInfoUseCase() }
                    val policiesDeferred = async { syncPoliciesUseCase() }
                    val devicesDeferred = async { syncDevicesUseCase() }

                    val filteringResult = filteringDeferred.await()
                    val systemInfo = systemDeferred.await().getOrNull()
                    policiesDeferred.await()
                    devicesDeferred.await()

                    if (systemInfo != null) {
                        _uiState.update {
                            it.copy(
                                boxName = systemInfo.boxName,
                                boxModel = systemInfo.boxModel
                            )
                        }
                    }

                    if (filteringResult.isSuccess) {
                        val state = filteringResult.getOrThrow()
                        _uiState.update {
                            it.copy(
                                isFilteringEnabled = state.enabled,
                                filteringPausedUntil = state.pausedUntil,
                                isBoxReachable = true
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep local state on transient fetch error
            }
        }
    }

    private fun observePolicies() {
        viewModelScope.launch {
            observePoliciesUseCase()
                .catch { /* keep existing on db error */ }
                .collect { policies ->
                    val defaultPolicy = policies.firstOrNull { it.id == 1 } ?: policies.firstOrNull()
                    val blockedDomains = defaultPolicy?.rules
                        ?.filter { it.type.equals("DOMAIN", ignoreCase = true) }
                        ?.map { LiteBlockedDomain(id = it.id, domain = it.target) }
                        ?: emptyList()

                    _uiState.update { current ->
                        current.copy(blockedDomains = blockedDomains)
                    }
                }
        }
    }

    private fun observeDevices() {
        viewModelScope.launch {
            observeDevicesUseCase()
                .catch { /* keep existing on db error */ }
                .collect { devices ->
                    val uiDevices = devices.map { it.toLiteUiModel() }
                    _uiState.update { current ->
                        current.copy(devices = uiDevices)
                    }
                }
        }
    }

    fun toggleGlobalFiltering(enabled: Boolean) {
        if (!_uiState.value.isBoxReachable) return
        val previous = _uiState.value.isFilteringEnabled
        _uiState.update { it.copy(isTogglingFiltering = true, isFilteringEnabled = enabled) }
        viewModelScope.launch {
            val result = setFilteringStatusUseCase(enabled)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isTogglingFiltering = false,
                        isFilteringEnabled = enabled,
                        filteringPausedUntil = if (enabled) null else it.filteringPausedUntil
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isTogglingFiltering = false,
                        isFilteringEnabled = previous,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to change DNS filtering"
                    )
                }
            }
        }
    }

    fun pauseProtection(durationMinutes: Int) {
        if (!_uiState.value.isBoxReachable) return
        _uiState.update { it.copy(isPausingFiltering = true) }
        viewModelScope.launch {
            val result = pauseFilteringUseCase(durationMinutes)
            if (result.isSuccess) {
                val state = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        isPausingFiltering = false,
                        isFilteringEnabled = state.enabled,
                        filteringPausedUntil = state.pausedUntil
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isPausingFiltering = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to pause protection"
                    )
                }
            }
        }
    }

    fun resumeProtection() {
        if (!_uiState.value.isBoxReachable) return
        _uiState.update { it.copy(isPausingFiltering = true) }
        viewModelScope.launch {
            val result = resumeFilteringUseCase()
            if (result.isSuccess) {
                val state = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        isPausingFiltering = false,
                        isFilteringEnabled = state.enabled,
                        filteringPausedUntil = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isPausingFiltering = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to resume protection"
                    )
                }
            }
        }
    }

    // --- Blocked Domains ---

    fun openBlockedDomainsSheet() {
        _uiState.update { it.copy(showBlockedDomainsSheet = true, newDomainInput = "", domainActionError = null) }
    }

    fun dismissBlockedDomainsSheet() {
        _uiState.update { it.copy(showBlockedDomainsSheet = false, newDomainInput = "", domainActionError = null) }
    }

    fun openAddDomainDialog() {
        _uiState.update { it.copy(isAddingDomain = true, newDomainInput = "", domainActionError = null) }
    }

    fun dismissAddDomainDialog() {
        _uiState.update { it.copy(isAddingDomain = false, newDomainInput = "", domainActionError = null) }
    }

    fun updateNewDomainInput(input: String) {
        _uiState.update { it.copy(newDomainInput = input, domainActionError = null) }
    }

    fun addBlockedDomain() {
        val domain = _uiState.value.newDomainInput.trim().lowercase()
        if (domain.isBlank()) {
            _uiState.update { it.copy(domainActionError = "Domain cannot be empty") }
            return
        }
        val cleanDomain = domain.removePrefix("http://").removePrefix("https://").substringBefore("/")
        if (!cleanDomain.contains(".")) {
            _uiState.update { it.copy(domainActionError = "Enter a valid domain name (e.g. example.com)") }
            return
        }

        if (liteBuiltInCategoryFor(cleanDomain) != null) {
            _uiState.update {
                it.copy(domainActionError = "This domain is already covered by built-in protection")
            }
            return
        }

        if (_uiState.value.blockedDomains.any { it.domain.equals(cleanDomain, ignoreCase = true) }) {
            _uiState.update { it.copy(domainActionError = "Domain is already blocked") }
            return
        }

        _uiState.update { it.copy(isSavingDomain = true, domainActionError = null) }
        viewModelScope.launch {
            val result = addPolicyRuleUseCase(
                policyId = 1,
                type = "DOMAIN",
                target = cleanDomain,
                action = "BLOCK"
            )
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSavingDomain = false,
                        isAddingDomain = false,
                        newDomainInput = "",
                        userMessage = "Domain added to blocklist"
                    )
                }
                syncPoliciesUseCase()
            } else {
                _uiState.update {
                    it.copy(
                        isSavingDomain = false,
                        domainActionError = result.exceptionOrNull()?.message ?: "Failed to add domain"
                    )
                }
            }
        }
    }

    fun deleteBlockedDomain(domainId: Int) {
        viewModelScope.launch {
            val result = deletePolicyRuleUseCase(ruleId = domainId)
            if (result.isSuccess) {
                _uiState.update { it.copy(userMessage = "Domain removed from blocklist") }
                syncPoliciesUseCase()
            } else {
                _uiState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Failed to remove domain")
                }
            }
        }
    }

    // --- Device Management ---

    fun setDeviceFilter(filter: LiteDeviceFilter) {
        _uiState.update { it.copy(deviceFilter = filter) }
    }

    fun toggleDeviceProtection(deviceId: String, enableProtection: Boolean) {
        val idInt = deviceId.toIntOrNull() ?: return
        _uiState.update { current ->
            current.copy(
                devices = current.devices.map {
                    if (it.id == deviceId) it.copy(isToggling = true) else it
                }
            )
        }
        viewModelScope.launch {
            val result = updateDeviceUseCase(id = idInt, enabled = enableProtection)
            if (result.isSuccess) {
                syncDevicesUseCase()
            } else {
                _uiState.update { current ->
                    current.copy(
                        devices = current.devices.map {
                            if (it.id == deviceId) it.copy(isToggling = false) else it
                        },
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to update device"
                    )
                }
            }
        }
    }

    fun openRenameDialog(device: LiteDeviceUiModel) {
        _uiState.update {
            it.copy(
                selectedDeviceForRename = device,
                renameInput = device.name
            )
        }
    }

    fun dismissRenameDialog() {
        _uiState.update {
            it.copy(
                selectedDeviceForRename = null,
                renameInput = ""
            )
        }
    }

    fun updateRenameInput(input: String) {
        _uiState.update { it.copy(renameInput = input) }
    }

    fun confirmRenameDevice() {
        val device = _uiState.value.selectedDeviceForRename ?: return
        val idInt = device.id.toIntOrNull() ?: return
        val newName = _uiState.value.renameInput.trim()
        if (newName.isBlank()) return

        _uiState.update { it.copy(isRenamingDevice = true) }
        viewModelScope.launch {
            val result = updateDeviceUseCase(id = idInt, customName = newName)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isRenamingDevice = false,
                        selectedDeviceForRename = null,
                        renameInput = "",
                        userMessage = "Device renamed successfully"
                    )
                }
                syncDevicesUseCase()
            } else {
                _uiState.update {
                    it.copy(
                        isRenamingDevice = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to rename device"
                    )
                }
            }
        }
    }

    fun openDeviceDetail(device: LiteDeviceUiModel) {
        _uiState.update { it.copy(selectedDeviceForDetail = device) }
    }

    fun dismissDeviceDetail() {
        _uiState.update { it.copy(selectedDeviceForDetail = null) }
    }

    fun dismissErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun Device.toLiteUiModel(): LiteDeviceUiModel {
        val displayName = customName?.takeIf { it.isNotBlank() } ?: name.takeIf { it.isNotBlank() } ?: "Device #${id}"
        return LiteDeviceUiModel(
            id = id.toString(),
            name = displayName,
            ip = ipAddress ?: "Unknown IP",
            mac = networkIdentifier,
            isOnline = isOnline,
            isBlocked = !enabled,
            deviceCategory = deviceCategory
        )
    }

    private fun CloudUser.toUiModel(existingUser: UserUiModel? = null): UserUiModel {
        val safeEmail = email ?: existingUser?.email ?: ""
        val safeName = existingUser?.displayName?.takeIf { it.isNotBlank() }
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: safeEmail.substringBefore("@")
        val initials = when {
            safeName.isNotBlank() -> safeName.take(2).uppercase()
            safeEmail.isNotBlank() -> safeEmail.take(2).uppercase()
            else -> "NN"
        }
        return UserUiModel(
            email = safeEmail,
            displayName = safeName,
            initials = initials,
            role = existingUser?.role,
            avatarUrl = existingUser?.avatarUrl ?: avatarUrl
        )
    }
}
