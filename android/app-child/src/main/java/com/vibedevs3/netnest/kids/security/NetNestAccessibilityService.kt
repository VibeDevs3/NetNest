package com.vibedevs3.netnest.kids.security

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.vibedevs3.netnest.kids.pairing.KidsPairingManager
import com.vibedevs3.netnest.kids.ui.PinChallengeActivity
import dagger.hilt.android.AndroidEntryPoint
import java.util.ArrayDeque
import javax.inject.Inject

@AndroidEntryPoint
class NetNestAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var pinSessionManager: PinSessionManager

    @Inject
    lateinit var kidsPairingManager: KidsPairingManager

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
            if (!::kidsPairingManager.isInitialized || !::pinSessionManager.isInitialized) {
                return
            }

            val pairingInfo = kidsPairingManager.getPairingInfo()
            // CRITICAL: Never intercept before initial onboarding setup is completed by parent
            if (!pairingInfo.isPaired || !pairingInfo.isSetupComplete) {
                return
            }

            // If parent has unlocked session with PIN, allow temporary settings management
            if (pinSessionManager.isSessionUnlocked()) {
                return
            }

            val packageName = event.packageName?.toString() ?: return
            if (!isMonitoredPackage(packageName)) return

            val rootNode = rootInActiveWindow ?: return
            if (containsRestrictedContent(rootNode, packageName)) {
                Log.w(TAG, "Restricted settings tampering detected in $packageName. Intercepting.")
                performGlobalAction(GLOBAL_ACTION_HOME)

                val intent = Intent(this, PinChallengeActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling accessibility event", e)
        }
    }

    override fun onInterrupt() {}

    private fun isMonitoredPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower == "com.android.settings" ||
                lower == "com.android.vending" || // Google Play Store
                lower.contains("packageinstaller") ||
                lower == "com.google.android.packageinstaller" ||
                lower == "com.miui.securitycenter" || // Xiaomi Security
                lower == "com.samsung.android.lool" ||  // Samsung Device Care
                lower == "com.samsung.android.sm"      // Samsung Smart Manager
    }

    private fun containsRestrictedContent(rootNode: AccessibilityNodeInfo, packageName: String): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(rootNode)
        var nodesVisited = 0
        val maxNodes = 120

        val collectedTexts = ArrayList<String>(64)

        while (queue.isNotEmpty() && nodesVisited < maxNodes) {
            val node = queue.poll() ?: continue
            nodesVisited++

            try {
                node.text?.toString()?.takeIf { it.isNotBlank() }?.let { collectedTexts.add(it.lowercase()) }
                node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { collectedTexts.add(it.lowercase()) }
                node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let { collectedTexts.add(it.lowercase()) }

                val childCount = node.childCount
                for (i in 0 until childCount) {
                    val child = node.getChild(i)
                    if (child != null) {
                        queue.add(child)
                    }
                }
            } catch (_: Exception) {
                // Ignore transient accessibility node recycler/binder exceptions
            }
        }

        val fullText = collectedTexts.joinToString(" ")
        return isRestrictedContent(fullText, packageName)
    }

    private fun isRestrictedContent(fullText: String, packageName: String): Boolean {
        // 1. Google Play Store Uninstall Protection for NetNest
        if (packageName == "com.android.vending") {
            if ((fullText.contains("netnest") || fullText.contains("netnest kids")) &&
                (fullText.contains("uninstall") || fullText.contains("open") || fullText.contains("update"))
            ) {
                Log.w(TAG, "Blocked Play Store NetNest management")
                return true
            }
        }

        // 2. Device Administrator Deactivation Protection
        if (fullText.contains("device admin") || fullText.contains("device administrator") ||
            fullText.contains("admin apps") || fullText.contains("device admin apps")
        ) {
            if (fullText.contains("netnest") || fullText.contains("deactivate") || fullText.contains("remove")) {
                Log.w(TAG, "Blocked Device Admin deactivation")
                return true
            }
        }

        // 3. Accessibility Settings Tampering (Disabling NetNest Settings Guardian)
        if (fullText.contains("netnest settings guardian") || fullText.contains("netnest kids")) {
            if (fullText.contains("turn off") || fullText.contains("stop") || fullText.contains("disable")) {
                Log.w(TAG, "Blocked Accessibility Guardian disabling")
                return true
            }
        }

        // Dashboard Detection: Don't block parent dashboards that merely list items
        val isNetworkDashboard = (fullText.contains("airplane mode") || fullText.contains("hotspot") ||
                fullText.contains("tethering") || fullText.contains("sims") || fullText.contains("mobile network")) &&
                (fullText.contains("network & internet") || fullText.contains("network and internet") || fullText.contains("internet"))

        val isSystemDashboard = (fullText.contains("system update") || fullText.contains("gestures") ||
                fullText.contains("backup") || fullText.contains("languages")) &&
                fullText.contains("system")

        // 4. Private DNS Bypass (Block actual Private DNS configuration dialog / edit screen, NOT the Network & internet dashboard)
        if (!isNetworkDashboard) {
            val isPrivateDnsDialog = fullText.contains("private dns provider hostname") ||
                    fullText.contains("enter hostname of dns provider") ||
                    fullText.contains("select private dns mode") ||
                    fullText.contains("dns provider hostname") ||
                    (fullText.contains("private dns") && (fullText.contains("provider hostname") ||
                            (fullText.contains("automatic") && fullText.contains("off") && (fullText.contains("save") || fullText.contains("cancel"))))) ||
                    fullText.contains("dns.google") ||
                    fullText.contains("one.one.one.one") ||
                    fullText.contains("adguard-dns")

            if (isPrivateDnsDialog) {
                Log.w(TAG, "Blocked Private DNS tampering dialog/screen: $fullText")
                return true
            }
        }

        // 5. VPN Slot & Always-On VPN Tampering (Block VPN configuration / modification, NOT the dashboard or notification shade)
        if (!isNetworkDashboard && !fullText.contains("notifications_container") && fullText.contains("vpn")) {
            val isVpnTampering = fullText.contains("add vpn") ||
                    fullText.contains("add vpn profile") ||
                    fullText.contains("always-on vpn") ||
                    fullText.contains("forget vpn") ||
                    fullText.contains("vpn settings") ||
                    fullText.contains("server address") ||
                    fullText.contains("type: ikev2") ||
                    fullText.contains("built-in vpn") ||
                    (fullText.contains("vpn") && fullText.contains("netnest") && fullText.contains("settings"))

            if (isVpnTampering) {
                Log.w(TAG, "Blocked VPN tampering/configuration screen: $fullText")
                return true
            }
        }

        // 6. Date & Time Tampering (Block actual Date & Time configuration screen, NOT the System dashboard)
        if (!isSystemDashboard) {
            val isDateTimeTampering = fullText.contains("set time automatically") ||
                    fullText.contains("automatic date & time") ||
                    fullText.contains("automatic date and time") ||
                    (fullText.contains("date & time") && (fullText.contains("set date") || fullText.contains("set time") || fullText.contains("time zone")))

            if (isDateTimeTampering) {
                Log.w(TAG, "Blocked Date & Time tampering screen: $fullText")
                return true
            }
        }

        // 7. Developer Options & USB Debugging
        if (fullText.contains("developer options") || fullText.contains("usb debugging") || fullText.contains("oem unlocking")) {
            Log.w(TAG, "Blocked Developer Options / USB Debugging")
            return true
        }

        // 8. App Info: Force Stop, Clear Storage, Clear Data, or Uninstall of NetNest Kids
        if ((fullText.contains("netnest") || fullText.contains("kids")) &&
            (fullText.contains("uninstall") || fullText.contains("force stop") ||
             fullText.contains("disable") || fullText.contains("clear storage") ||
             fullText.contains("clear data") || fullText.contains("storage & cache"))
        ) {
            Log.w(TAG, "Blocked NetNest App Info modification/uninstall: $fullText")
            return true
        }

        return false
    }

    companion object {
        private const val TAG = "NetNestAccessibility"
    }
}
