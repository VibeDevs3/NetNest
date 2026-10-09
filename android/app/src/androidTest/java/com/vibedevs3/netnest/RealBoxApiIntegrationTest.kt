package com.vibedevs3.netnest

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vibedevs3.netnest.core.network.di.NetworkModule
import com.vibedevs3.netnest.core.network.interceptor.AuthInterceptor
import com.vibedevs3.netnest.core.security.di.SecurityModule
import com.vibedevs3.netnest.data.auth.remote.AuthApi
import com.vibedevs3.netnest.data.device.remote.DeviceApi
import com.vibedevs3.netnest.data.device.remote.CreateDeviceRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RealBoxApiIntegrationTest {

    @Test
    fun testRealBoxIntegration() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        
        // Setup Security & DataStore
        val cipherManager = SecurityModule.provideCipherManager()
        val tokenDataStore = SecurityModule.provideTokenDataStore(appContext, cipherManager)
        
        // Clear token beforehand just in case
        tokenDataStore.clearToken()

        // Setup Network
        val authInterceptor = AuthInterceptor(tokenDataStore)
        val okHttpClient = NetworkModule.provideOkHttpClient(authInterceptor)
        val json = NetworkModule.provideJson()
        val retrofit = NetworkModule.provideRetrofit(okHttpClient, json)

        val authApi = retrofit.create(AuthApi::class.java)
        val deviceApi = retrofit.create(DeviceApi::class.java)

        // 1. Authenticate with real backend using BuildConfig
        val loginResponse = authApi.login(BuildConfig.TEST_USERNAME, BuildConfig.TEST_PASSWORD)
        assertNotNull(loginResponse.accessToken)
        
        // 2. Save the token (the interceptor will pick it up)
        tokenDataStore.saveToken(loginResponse.accessToken)

        // 3. Call authenticated endpoint (create a test device)
        val testMac = "00:11:22:${(10..99).random()}:${(10..99).random()}:${(10..99).random()}"
        val createRequest = CreateDeviceRequest(
            name = "Test Pixel 9",
            networkIdentifier = testMac,
            profileId = null
        )
        val createResponse = deviceApi.createDevice(createRequest)
        assertTrue(createResponse.isSuccessful)
        
        // 4. Verify device was added by fetching the list
        val devices = deviceApi.getDevices()
        assertTrue(devices.isNotEmpty())
        val addedDevice = devices.find { it.networkIdentifier == testMac }
        assertNotNull(addedDevice)
        assertEquals("Test Pixel 9", addedDevice?.name)
        
        // 4.5 Clean up the device
        val deleteResponse = deviceApi.deleteDevice(addedDevice!!.id)
        assertTrue(deleteResponse.isSuccessful)
        
        // 5. Verify error handling without valid token
        tokenDataStore.clearToken()
        var http401Thrown = false
        try {
            deviceApi.getDevices()
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 401) {
                http401Thrown = true
            }
        }
        assertTrue("Expected HTTP 401 when unauthorized", http401Thrown)
    }
}
