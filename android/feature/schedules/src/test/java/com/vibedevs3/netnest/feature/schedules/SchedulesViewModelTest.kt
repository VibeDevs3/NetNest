package com.vibedevs3.netnest.feature.schedules

import app.cash.turbine.test
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import com.vibedevs3.netnest.domain.policy.model.Policy
import com.vibedevs3.netnest.domain.policy.model.PolicyRule
import com.vibedevs3.netnest.domain.policy.repository.PolicyRepository
import com.vibedevs3.netnest.domain.policy.usecase.ObservePoliciesUseCase
import com.vibedevs3.netnest.domain.schedule.model.Schedule
import com.vibedevs3.netnest.domain.schedule.repository.ScheduleRepository
import com.vibedevs3.netnest.domain.schedule.usecase.CreateScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.DeleteScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ObserveSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.PauseScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ResumeScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.SyncSchedulesUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.ToggleScheduleUseCase
import com.vibedevs3.netnest.domain.schedule.usecase.UpdateScheduleUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class SchedulesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    /** Locale captured before pinning, so the JVM is restored for other classes. */
    private lateinit var originalLocale: Locale

    private class FakeAppSettingsRepository : AppSettingsRepository {
        val storedUrl = MutableStateFlow<String?>("http://192.168.1.100:8000")

        override val isOnboardingCompleted: Flow<Result<Boolean>>
            get() = MutableStateFlow(Result.success(true))

        override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> = Result.success(Unit)

        override val boxBaseUrl: Flow<Result<String?>>
            get() = storedUrl.asStateFlow().map { Result.success(it) }

        override suspend fun getBoxBaseUrl(): Result<String?> = Result.success(storedUrl.value)

        override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
            storedUrl.value = url
            return Result.success(Unit)
        }

        override suspend fun clearBoxBaseUrl(): Result<Unit> {
            storedUrl.value = null
            return Result.success(Unit)
        }
    }

    private class FakeScheduleRepository : ScheduleRepository {
        val schedulesFlow = MutableStateFlow<List<Schedule>>(emptyList())
        var syncResultToReturn: Result<Unit> = Result.success(Unit)
        var createResultToReturn: Result<Schedule>? = null
        var updateResultToReturn: Result<Schedule>? = null
        var deleteResultToReturn: Result<Unit> = Result.success(Unit)
        var toggleResultToReturn: Result<Schedule>? = null

        var lastCreatedName: String? = null
        var lastCreatedPolicyId: Int? = null
        var lastCreatedDays: String? = null
        var lastCreatedStartTime: String? = null
        var lastCreatedEndTime: String? = null

        var lastUpdatedId: Int? = null
        var lastUpdatedName: String? = null

        var lastToggledId: Int? = null
        var lastToggledEnabled: Boolean? = null

        var lastDeletedId: Int? = null
        var lastPausedId: Int? = null
        var lastPausedDurationMinutes: Int? = null
        var lastResumedId: Int? = null

        override fun observeSchedules(): Flow<List<Schedule>> = schedulesFlow

        override fun observeSchedule(id: Int): Flow<Schedule?> =
            schedulesFlow.map { list -> list.find { it.id == id } }

        override suspend fun syncSchedules(): Result<Unit> = syncResultToReturn

        override suspend fun createSchedule(
            name: String,
            policyId: Int,
            days: String,
            startTime: String,
            endTime: String,
            timezone: String,
            enabled: Boolean,
            targetProfileId: Int?,
            targetDeviceId: Int?
        ): Result<Schedule> {
            lastCreatedName = name
            lastCreatedPolicyId = policyId
            lastCreatedDays = days
            lastCreatedStartTime = startTime
            lastCreatedEndTime = endTime

            return createResultToReturn ?: run {
                val created = Schedule(
                    id = 10,
                    name = name,
                    policyId = policyId,
                    days = days,
                    startTime = startTime,
                    endTime = endTime,
                    timezone = timezone,
                    enabled = enabled,
                    createdAt = 0L,
                    updatedAt = 0L
                )
                schedulesFlow.value = schedulesFlow.value + created
                Result.success(created)
            }
        }

        override suspend fun updateSchedule(
            id: Int,
            name: String?,
            policyId: Int?,
            days: String?,
            startTime: String?,
            endTime: String?,
            timezone: String?,
            enabled: Boolean?,
            targetProfileId: Int?,
            targetDeviceId: Int?
        ): Result<Schedule> {
            lastUpdatedId = id
            lastUpdatedName = name

            return updateResultToReturn ?: run {
                val existing = schedulesFlow.value.find { it.id == id }
                    ?: Schedule(id, name ?: "Test", policyId ?: 1, days ?: "0,1,2,3,4", startTime ?: "21:00", endTime ?: "07:00", timezone ?: "UTC", enabled ?: true, 0L, 0L)
                val updated = existing.copy(
                    name = name ?: existing.name,
                    policyId = policyId ?: existing.policyId,
                    days = days ?: existing.days,
                    startTime = startTime ?: existing.startTime,
                    endTime = endTime ?: existing.endTime,
                    timezone = timezone ?: existing.timezone,
                    enabled = enabled ?: existing.enabled
                )
                schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) updated else it }
                Result.success(updated)
            }
        }

        override suspend fun deleteSchedule(id: Int): Result<Unit> {
            lastDeletedId = id
            schedulesFlow.value = schedulesFlow.value.filterNot { it.id == id }
            return deleteResultToReturn
        }

        override suspend fun toggleSchedule(id: Int, enabled: Boolean): Result<Schedule> {
            lastToggledId = id
            lastToggledEnabled = enabled

            return toggleResultToReturn ?: run {
                val existing = schedulesFlow.value.find { it.id == id }
                    ?: Schedule(id, "Test", 1, "0,1,2,3,4", "21:00", "07:00", "UTC", !enabled, 0L, 0L)
                val toggled = existing.copy(enabled = enabled)
                schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) toggled else it }
                Result.success(toggled)
            }
        }

        override suspend fun pauseSchedule(id: Int, durationMinutes: Int): Result<Schedule> {
            lastPausedId = id
            lastPausedDurationMinutes = durationMinutes
            val existing = schedulesFlow.value.find { it.id == id }
                ?: Schedule(id, "Test", 1, "0,1,2,3,4", "21:00", "07:00", "UTC", true, 0L, 0L)
            val paused = existing.copy(pausedUntil = System.currentTimeMillis() + durationMinutes * 60_000L)
            schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) paused else it }
            return Result.success(paused)
        }

        override suspend fun resumeSchedule(id: Int): Result<Schedule> {
            lastResumedId = id
            val existing = schedulesFlow.value.find { it.id == id }
                ?: Schedule(id, "Test", 1, "0,1,2,3,4", "21:00", "07:00", "UTC", true, 0L, 0L)
            val resumed = existing.copy(pausedUntil = null)
            schedulesFlow.value = schedulesFlow.value.map { if (it.id == id) resumed else it }
            return Result.success(resumed)
        }
    }

    private class FakePolicyRepository : PolicyRepository {
        val policiesFlow = MutableStateFlow<List<Policy>>(emptyList())

        override fun observePolicies(): Flow<List<Policy>> = policiesFlow
        override fun observePolicy(id: Int): Flow<Policy?> = policiesFlow.map { list -> list.find { it.id == id } }
        override suspend fun syncPolicies(): Result<Unit> = Result.success(Unit)
        override suspend fun createPolicy(name: String, safeSearch: Boolean, safeBrowsing: Boolean, parentalControl: Boolean, rules: List<PolicyRule>): Result<Policy> =
            Result.success(Policy(id = 1, name = name, safeSearchEnabled = safeSearch, safeBrowsingEnabled = safeBrowsing, parentalControlEnabled = parentalControl, enabled = true, rules = rules))
        override suspend fun updatePolicy(id: Int, name: String?, safeSearch: Boolean?, safeBrowsing: Boolean?, parentalControl: Boolean?, enabled: Boolean?): Result<Policy> =
            Result.success(Policy(id = id, name = name ?: "Policy", safeSearchEnabled = safeSearch ?: true, safeBrowsingEnabled = safeBrowsing ?: true, parentalControlEnabled = parentalControl ?: true, enabled = enabled ?: true, rules = emptyList()))
        override suspend fun deletePolicy(id: Int): Result<Unit> = Result.success(Unit)
        override suspend fun addRule(policyId: Int, type: String, target: String, action: String): Result<PolicyRule> =
            Result.success(PolicyRule(1, policyId, type, target, action))
        override suspend fun deleteRule(ruleId: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var appSettingsRepository: FakeAppSettingsRepository
    private lateinit var scheduleRepository: FakeScheduleRepository
    private lateinit var policyRepository: FakePolicyRepository

    private fun createViewModel(): SchedulesViewModel {
        val observeSchedules = ObserveSchedulesUseCase(scheduleRepository)
        val observePolicies = ObservePoliciesUseCase(policyRepository)
        val syncSchedules = SyncSchedulesUseCase(scheduleRepository)
        val createSchedule = CreateScheduleUseCase(scheduleRepository)
        val updateSchedule = UpdateScheduleUseCase(scheduleRepository)
        val deleteSchedule = DeleteScheduleUseCase(scheduleRepository)
        val toggleSchedule = ToggleScheduleUseCase(scheduleRepository)
        val pauseSchedule = PauseScheduleUseCase(scheduleRepository)
        val resumeSchedule = ResumeScheduleUseCase(scheduleRepository)

        return SchedulesViewModel(
            appSettingsRepository = appSettingsRepository,
            observeSchedulesUseCase = observeSchedules,
            observePoliciesUseCase = observePolicies,
            syncSchedulesUseCase = syncSchedules,
            createScheduleUseCase = createSchedule,
            updateScheduleUseCase = updateSchedule,
            deleteScheduleUseCase = deleteSchedule,
            toggleScheduleUseCase = toggleSchedule,
            pauseScheduleUseCase = pauseSchedule,
            resumeScheduleUseCase = resumeSchedule
        )
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        // Time rendering is locale-dependent (AM/PM text and digits); pin it so the
        // assertions describe the product contract rather than the build machine.
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        appSettingsRepository = FakeAppSettingsRepository()
        scheduleRepository = FakeScheduleRepository()
        policyRepository = FakePolicyRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `initial state connects to box and loads schedules and policies`() = runTest {
        policyRepository.policiesFlow.value = listOf(
            Policy(id = 1, name = "Default Home", safeSearchEnabled = true, safeBrowsingEnabled = true, parentalControlEnabled = false, rules = emptyList())
        )
        scheduleRepository.schedulesFlow.value = listOf(
            Schedule(
                id = 1,
                name = "Bedtime Downtime",
                policyId = 1,
                days = "0,1,2,3,4,5,6",
                startTime = "21:30",
                endTime = "07:00",
                timezone = "UTC",
                enabled = true,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val vm = createViewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.isBoxConnected)
        assertFalse(state.isLoading)
        assertEquals(1, state.schedules.size)
        val item = state.schedules.first()
        assertEquals("Bedtime Downtime", item.name)
        assertEquals("Default Home", item.policyName)
        assertTrue(item.isCrossMidnight)
        assertEquals("9:30 PM – 7:00 AM", item.formattedTimeWindow)
        assertEquals(7, item.activeDays.size)
    }

    @Test
    fun `box not connected state reflects in uiState`() = runTest {
        appSettingsRepository.storedUrl.value = null

        val vm = createViewModel()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isBoxConnected)
    }

    @Test
    fun `toggleSchedule calls repository and emits success event`() = runTest {
        val schedule = Schedule(
            id = 5,
            name = "Homework Time",
            policyId = 1,
            days = "0,1,2,3,4",
            startTime = "16:00",
            endTime = "18:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()

        vm.events.test {
            vm.toggleSchedule(uiModel, false)
            advanceUntilIdle()

            assertEquals(5, scheduleRepository.lastToggledId)
            assertEquals(false, scheduleRepository.lastToggledEnabled)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `openCreateDialog resets form fields with sensible defaults`() = runTest {
        policyRepository.policiesFlow.value = listOf(
            Policy(id = 2, name = "Child Shield", safeSearchEnabled = true, safeBrowsingEnabled = true, parentalControlEnabled = true, rules = emptyList())
        )
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openCreateDialog()

        val state = vm.uiState.value
        assertTrue(state.isFormOpen)
        assertNull(state.editingScheduleId)
        assertEquals("", state.formName)
        assertEquals(2, state.formPolicyId)
        assertEquals(setOf(0, 1, 2, 3, 4), state.formDays)
        assertEquals("21:00", state.formStartTime)
        assertEquals("07:00", state.formEndTime)
        assertTrue(state.isFormCrossMidnight)
    }

    @Test
    fun `openEditDialog loads schedule data into form fields`() = runTest {
        val schedule = Schedule(
            id = 7,
            name = "Dinner Pause",
            policyId = 1,
            days = "5,6",
            startTime = "19:00",
            endTime = "20:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()
        vm.openEditDialog(uiModel)

        val state = vm.uiState.value
        assertTrue(state.isFormOpen)
        assertEquals(7, state.editingScheduleId)
        assertEquals("Dinner Pause", state.formName)
        assertEquals(setOf(5, 6), state.formDays)
        assertEquals("19:00", state.formStartTime)
        assertEquals("20:00", state.formEndTime)
        assertFalse(state.isFormCrossMidnight)
    }

    @Test
    fun `submitForm with blank name shows validation error`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openCreateDialog()
        vm.onFormNameChange("   ")
        vm.submitForm()

        assertNotNull(vm.uiState.value.formNameError)
        assertNull(scheduleRepository.lastCreatedName)
    }

    @Test
    fun `submitForm creates new schedule when editingId is null`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openCreateDialog()
        vm.onFormNameChange("Evening Study")
        vm.onFormStartTimeChange("18:00")
        vm.onFormEndTimeChange("20:30")

        vm.events.test {
            vm.submitForm()
            advanceUntilIdle()

            assertEquals("Evening Study", scheduleRepository.lastCreatedName)
            assertEquals("18:00", scheduleRepository.lastCreatedStartTime)
            assertEquals("20:30", scheduleRepository.lastCreatedEndTime)
            assertFalse(vm.uiState.value.isFormOpen)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `submitForm updates schedule when editingId is present`() = runTest {
        val schedule = Schedule(
            id = 3,
            name = "Original Name",
            policyId = 1,
            days = "0,1",
            startTime = "10:00",
            endTime = "12:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()
        vm.openEditDialog(uiModel)
        vm.onFormNameChange("Renamed Schedule")

        vm.events.test {
            vm.submitForm()
            advanceUntilIdle()

            assertEquals(3, scheduleRepository.lastUpdatedId)
            assertEquals("Renamed Schedule", scheduleRepository.lastUpdatedName)
            assertFalse(vm.uiState.value.isFormOpen)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `applyPreset creates bedtime downtime schedule with correct times`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.applyPreset("bedtime")
            advanceUntilIdle()

            assertEquals("Bedtime Downtime", scheduleRepository.lastCreatedName)
            assertEquals("21:30", scheduleRepository.lastCreatedStartTime)
            assertEquals("07:00", scheduleRepository.lastCreatedEndTime)
            assertEquals("0,1,2,3,4,5,6", scheduleRepository.lastCreatedDays)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `requestDeleteSchedule and confirmDeleteSchedule deletes schedule`() = runTest {
        val schedule = Schedule(
            id = 9,
            name = "Temporary Schedule",
            policyId = 1,
            days = "0",
            startTime = "01:00",
            endTime = "02:00",
            timezone = "UTC",
            enabled = false,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()
        vm.requestDeleteSchedule(uiModel)
        assertEquals(uiModel, vm.uiState.value.scheduleToDelete)

        vm.events.test {
            vm.confirmDeleteSchedule()
            advanceUntilIdle()

            assertEquals(9, scheduleRepository.lastDeletedId)
            assertNull(vm.uiState.value.scheduleToDelete)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `refreshSchedules with network error flags isOffline`() = runTest {
        scheduleRepository.syncResultToReturn = Result.failure(IOException("Connection refused"))

        val vm = createViewModel()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isOffline)
    }

    @Test
    fun `applyPresetToForm sets form fields and opens dialog`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openCreateDialog()
        vm.applyPresetToForm(
            presetName = "Bedtime",
            days = setOf(0, 1, 2, 3, 4),
            startTime = "21:30",
            endTime = "07:00"
        )

        val state = vm.uiState.value
        assertTrue(state.isFormOpen)
        assertEquals("Bedtime", state.formName)
        assertEquals(setOf(0, 1, 2, 3, 4), state.formDays)
        assertEquals("21:30", state.formStartTime)
        assertEquals("07:00", state.formEndTime)
        assertTrue(state.isFormCrossMidnight)
    }

    @Test
    fun `onFormDaysSelect updates selectedDays directly`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openCreateDialog()
        vm.onFormDaysSelect(setOf(5, 6))

        assertEquals(setOf(5, 6), vm.uiState.value.formDays)
    }

    @Test
    fun `openPauseDialog sets scheduleToPause in uiState and dismissPauseDialog clears it`() = runTest {
        val schedule = Schedule(
            id = 42,
            name = "Bedtime Downtime",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "21:00",
            endTime = "07:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()
        vm.openPauseDialog(uiModel)

        assertEquals(uiModel, vm.uiState.value.scheduleToPause)

        vm.dismissPauseDialog()
        assertNull(vm.uiState.value.scheduleToPause)
    }

    @Test
    fun `confirmPauseSchedule calls use case and emits success message`() = runTest {
        val schedule = Schedule(
            id = 42,
            name = "Bedtime Downtime",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "21:00",
            endTime = "07:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        val uiModel = vm.uiState.value.schedules.first()
        vm.openPauseDialog(uiModel)

        vm.events.test {
            vm.confirmPauseSchedule(42, 30)
            advanceUntilIdle()

            assertEquals(42, scheduleRepository.lastPausedId)
            assertEquals(30, scheduleRepository.lastPausedDurationMinutes)
            assertNull(vm.uiState.value.scheduleToPause)
            assertFalse(vm.uiState.value.isPausingSchedule)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }

    @Test
    fun `resumeSchedule calls use case and emits success message`() = runTest {
        val schedule = Schedule(
            id = 42,
            name = "Bedtime Downtime",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "21:00",
            endTime = "07:00",
            timezone = "UTC",
            enabled = true,
            createdAt = 0L,
            updatedAt = 0L,
            pausedUntil = System.currentTimeMillis() + 1800_000L
        )
        scheduleRepository.schedulesFlow.value = listOf(schedule)

        val vm = createViewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.resumeSchedule(42)
            advanceUntilIdle()

            assertEquals(42, scheduleRepository.lastResumedId)

            val event = awaitItem()
            assertTrue(event is SchedulesEvent.ShowMessage)
        }
    }
}
