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

        // We only inspect Settings and Package Installers
        if (!isMonitoredPackage(packageName)) return

        if (pinSessionManager.isSessionUnlocked()) {
            return
        }

        val rootNode = rootInActiveWindow ?: return
        if (containsRestrictedContent(rootNode)) {
            // Immediately back out to prevent modification
            performGlobalAction(GLOBAL_ACTION_BACK)

            // Trigger Parent PIN Challenge
            val intent = Intent(this, PinChallengeActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(intent)
        }
    }

    override fun onInterrupt() {}

    private fun isMonitoredPackage(pkg: String): Boolean {
        return pkg == "com.android.settings" ||
                pkg.contains("packageinstaller") ||
                pkg == "com.google.android.packageinstaller"
    }

    private fun containsRestrictedContent(node: AccessibilityNodeInfo): Boolean {
        val text = node.text?.toString()?.lowercase() ?: ""
        val contentDesc = node.contentDescription?.toString()?.lowercase() ?: ""
        val viewId = node.viewIdResourceName?.lowercase() ?: ""

        // Check for Private DNS
        if (text.contains("private dns") || contentDesc.contains("private dns") ||
            viewId.contains("private_dns") ||
            text.contains("dns.google") || text.contains("provider hostname")
        ) {
            return true
        }

        // Check for VPN modifications
        if (text.contains("vpn") || contentDesc.contains("vpn") || viewId.contains("vpn")) {
            if (text.contains("add vpn") || text.contains("vpn settings") ||
                contentDesc.contains("add vpn") || text.contains("always-on vpn")
            ) {
                return true
            }
        }

        // Check for Uninstallation / Force Stop of NetNest Kids
        if (text.contains("uninstall") || text.contains("force stop") || text.contains("disable")) {
            val fullText = getSubtreeText(node).lowercase()
            if (fullText.contains("netnest") || fullText.contains("kids")) {
                return true
            }
        }

        // Recursively inspect children
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsRestrictedContent(child)) {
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
