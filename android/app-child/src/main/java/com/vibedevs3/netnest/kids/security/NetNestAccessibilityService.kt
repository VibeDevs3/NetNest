package com.vibedevs3.netnest.kids.security

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.vibedevs3.netnest.kids.ui.PinChallengeActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class NetNestAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var pinSessionManager: PinSessionManager

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString() ?: return

        // We only inspect Settings, Store, and Package Installers
        if (!isMonitoredPackage(packageName)) return

        if (pinSessionManager.isSessionUnlocked()) {
            return
        }

        val rootNode = rootInActiveWindow ?: return
        if (containsRestrictedContent(rootNode, packageName)) {
            // Immediately kick out to launcher Home to prevent tampering or modification
            performGlobalAction(GLOBAL_ACTION_HOME)

            // Trigger Parent PIN Challenge
            val intent = Intent(this, PinChallengeActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(intent)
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

    private fun containsRestrictedContent(node: AccessibilityNodeInfo, packageName: String): Boolean {
        val text = node.text?.toString()?.lowercase() ?: ""
        val contentDesc = node.contentDescription?.toString()?.lowercase() ?: ""
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        val combined = "$text $contentDesc $viewId"

        // 1. Google Play Store Uninstall Protection
        if (packageName == "com.android.vending") {
            val fullText = getSubtreeText(node).lowercase()
            if ((fullText.contains("netnest") || fullText.contains("netnest kids")) &&
                (fullText.contains("uninstall") || fullText.contains("open") || fullText.contains("update"))
            ) {
                return true
            }
        }

        // 2. Device Administrator Deactivation Protection
        if (combined.contains("device admin") || combined.contains("device administrator") ||
            combined.contains("admin apps") || combined.contains("device admin apps")
        ) {
            val fullText = getSubtreeText(node).lowercase()
            if (fullText.contains("netnest") || fullText.contains("deactivate") || fullText.contains("remove")) {
                return true
            }
        }

        // 3. Private DNS Bypass
        if (combined.contains("private dns") || combined.contains("dns.google") ||
            combined.contains("provider hostname") || combined.contains("one.one.one.one")
        ) {
            return true
        }

        // 4. VPN Slot & Always-On VPN Tampering
        if (combined.contains("vpn")) {
            if (combined.contains("add vpn") || combined.contains("vpn settings") ||
                combined.contains("always-on vpn") || combined.contains("disconnect") ||
                combined.contains("forget vpn")
            ) {
                return true
            }
        }

        // 5. Date & Time Tampering (Preventing bedtime schedule bypass)
        if (combined.contains("date & time") || combined.contains("date and time") ||
            combined.contains("automatic date") || combined.contains("set time")
        ) {
            return true
        }

        // 6. Developer Options & USB Debugging
        if (combined.contains("developer options") || combined.contains("usb debugging")) {
            return true
        }

        // 7. App Info: Force Stop, Clear Storage, Clear Data, or Uninstall of NetNest
        if (combined.contains("uninstall") || combined.contains("force stop") ||
            combined.contains("disable") || combined.contains("clear storage") ||
            combined.contains("clear data") || combined.contains("storage & cache")
        ) {
            val fullText = getSubtreeText(node).lowercase()
            if (fullText.contains("netnest") || fullText.contains("kids")) {
                return true
            }
        }

        // Recursively inspect children
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsRestrictedContent(child, packageName)) {
                return true
            }
        }
        return false
    }

    private fun getSubtreeText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        node.text?.let { sb.append(it).append(" ") }
        node.contentDescription?.let { sb.append(it).append(" ") }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            sb.append(getSubtreeText(child)).append(" ")
        }
        return sb.toString()
    }
}
