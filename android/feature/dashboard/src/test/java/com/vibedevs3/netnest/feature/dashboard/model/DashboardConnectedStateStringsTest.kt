package com.vibedevs3.netnest.feature.dashboard.model

import com.vibedevs3.netnest.feature.dashboard.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class DashboardConnectedStateStringsTest {

    @Test
    fun `verify required string resource IDs exist in dashboard R`() {
        assertNotNull(R.string.dashboard_home_box_title)
        assertNotNull(R.string.dashboard_home_box_subtitle)
        assertNotNull(R.string.dashboard_home_status_online)
        assertNotNull(R.string.dashboard_home_connected_ip)
        assertNotNull(R.string.dashboard_home_manage_box)
        assertNotNull(R.string.dashboard_home_unpaired_headline)
        assertNotNull(R.string.dashboard_home_unpaired_description)
        assertNotNull(R.string.dashboard_home_pair_box_button)
        assertNotNull(R.string.dashboard_home_box_unreachable_title)
        assertNotNull(R.string.dashboard_home_box_unreachable_desc)
        assertNotNull(R.string.dashboard_home_retry_connection)
        assertNotNull(R.string.dashboard_home_status_connected)
        assertNotNull(R.string.dashboard_home_status_protected)
        assertNotNull(R.string.dashboard_home_status_not_protected)
        assertNotNull(R.string.dashboard_home_status_protection_unavailable)
        assertNotNull(R.string.dashboard_home_status_dns_cached_pill)
        assertNotNull(R.string.dashboard_home_unreachable_dns_active_title)
        assertNotNull(R.string.dashboard_home_unreachable_checklist_title)
        assertNotNull(R.string.dashboard_home_unreachable_check_power)
        assertNotNull(R.string.dashboard_home_unreachable_check_cable)
        assertNotNull(R.string.dashboard_home_unreachable_check_wifi)
        assertNotNull(R.string.dashboard_home_checking_connection)

        // Children Tab Contextual States
        assertNotNull(R.string.dashboard_children_connected_empty_title)
        assertNotNull(R.string.dashboard_children_connected_empty_desc)
        assertNotNull(R.string.dashboard_children_create_profile_button)
        assertNotNull(R.string.dashboard_children_unreachable_title)
        assertNotNull(R.string.dashboard_children_unreachable_desc)

        // Redesigned M3 Expressive Home Dashboard Strings
        assertNotNull(R.string.dashboard_home_family_profiles_title)
        assertNotNull(R.string.dashboard_home_edit_rules_cta)
        assertNotNull(R.string.dashboard_home_dns_traffic_today)
        assertNotNull(R.string.dashboard_home_queries_label)
        assertNotNull(R.string.dashboard_home_blocked_badge)
        assertNotNull(R.string.dashboard_home_filtering_efficacy)
        assertNotNull(R.string.dashboard_home_zero_bypasses)
        assertNotNull(R.string.dashboard_home_peak_protection)
        assertNotNull(R.string.dashboard_home_bedtime_transition)
        assertNotNull(R.string.dashboard_home_schedules_running)
        assertNotNull(R.string.dashboard_home_crosses_midnight)
        assertNotNull(R.string.dashboard_home_study_lists_enabled)
        assertNotNull(R.string.dashboard_home_schedule_active_tag)
        assertNotNull(R.string.dashboard_home_recent_requests_title)
        assertNotNull(R.string.dashboard_home_view_live_log)
        assertNotNull(R.string.dashboard_home_action_rule)
        assertNotNull(R.string.dashboard_home_action_info)
        assertNotNull(R.string.dashboard_home_status_blocked)
        assertNotNull(R.string.dashboard_home_status_allowed)
        assertNotNull(R.string.dashboard_dns_boundary_card_text)
        assertNotNull(R.string.dashboard_home_add_child_profile_button)

        // Add Child Profile Bottom Sheet Strings
        assertNotNull(R.string.dashboard_add_child_title)
        assertNotNull(R.string.dashboard_add_child_profile_picture_title)
        assertNotNull(R.string.dashboard_add_child_choose_photo)
        assertNotNull(R.string.dashboard_add_child_name_label)
        assertNotNull(R.string.dashboard_add_child_name_placeholder)
        assertNotNull(R.string.dashboard_add_child_name_error_required)
        assertNotNull(R.string.dashboard_add_child_age_stage_title)
        assertNotNull(R.string.dashboard_add_child_age_stage_subtitle)
        assertNotNull(R.string.dashboard_add_child_age_toddler)
        assertNotNull(R.string.dashboard_add_child_age_toddler_range)
        assertNotNull(R.string.dashboard_add_child_age_toddler_desc)
        assertNotNull(R.string.dashboard_add_child_age_kid)
        assertNotNull(R.string.dashboard_add_child_age_kid_range)
        assertNotNull(R.string.dashboard_add_child_age_kid_desc)
        assertNotNull(R.string.dashboard_add_child_age_teen)
        assertNotNull(R.string.dashboard_add_child_age_teen_range)
        assertNotNull(R.string.dashboard_add_child_age_teen_desc)
        assertNotNull(R.string.dashboard_add_child_devices_title)
        assertNotNull(R.string.dashboard_add_child_devices_subtitle)
        assertNotNull(R.string.dashboard_add_child_devices_count)
        assertNotNull(R.string.dashboard_add_child_no_devices_title)
        assertNotNull(R.string.dashboard_add_child_no_devices_desc)
        assertNotNull(R.string.dashboard_add_child_unassigned_badge)
        assertNotNull(R.string.dashboard_add_child_create_cta)
        assertNotNull(R.string.dashboard_add_child_cancel)
        assertNotNull(R.string.dashboard_add_child_success)
        assertNotNull(R.string.dashboard_add_child_error_create)
    }

    @Test
    fun `verify English strings contain accurate neutral status without unverified claims`() {
        val rootDir = findProjectRoot()
        val englishStringsFile = File(rootDir, "feature/dashboard/src/main/res/values/strings.xml")

        assertTrue(englishStringsFile.exists(), "English strings.xml must exist at: ${englishStringsFile.absolutePath}")

        val englishMap = parseStringResources(englishStringsFile)

        // Verify status online and connected are neutral and not inferring unverified protection
        assertEquals("Online", englishMap["dashboard_home_status_online"])
        assertEquals("Connected", englishMap["dashboard_home_status_connected"])

        // Verify protection status strings in English
        assertEquals("Protected", englishMap["dashboard_home_status_protected"])
        assertEquals("Not protected", englishMap["dashboard_home_status_not_protected"])
        assertEquals("Protection unavailable", englishMap["dashboard_home_status_protection_unavailable"])

        // Ensure "Protection active" or "Protected" is not part of the online status chip
        assertFalse(englishMap["dashboard_home_status_online"]!!.contains("Protected", ignoreCase = true))

        // Verify device fallback title
        assertEquals("NetNest Box", englishMap["dashboard_home_box_title"])
        assertEquals("NetNest One", englishMap["dashboard_home_box_subtitle"])

        // Verify gateway diagnostics format
        assertTrue(englishMap["dashboard_home_connected_ip"]!!.contains("%1\$s"))

        // Verify manage box action
        assertEquals("Manage Box", englishMap["dashboard_home_manage_box"])

        // Verify unpaired empty state strings
        assertEquals("No NetNest Box paired", englishMap["dashboard_home_unpaired_headline"])
        assertEquals("Connect your NetNest Box to start protecting your home network", englishMap["dashboard_home_unpaired_description"])
        assertEquals("Pair a Box", englishMap["dashboard_home_pair_box_button"])

        // Verify Children contextual state strings
        assertEquals("No Profiles Yet", englishMap["dashboard_children_connected_empty_title"])
        assertEquals("Create Child Profile", englishMap["dashboard_children_create_profile_button"])
        assertEquals("NetNest Box Unreachable", englishMap["dashboard_children_unreachable_title"])

        // Verify Dedicated Unreachable Card Strings
        assertEquals("DNS Active", englishMap["dashboard_home_status_dns_cached_pill"])
        assertEquals("Local DNS Protection Active", englishMap["dashboard_home_unreachable_dns_active_title"])
        assertEquals("Troubleshooting Checklist", englishMap["dashboard_home_unreachable_checklist_title"])
        assertEquals("Checking…", englishMap["dashboard_home_checking_connection"])

        // Verify M3 Expressive Home Dashboard Section Strings
        assertEquals("Family Profiles", englishMap["dashboard_home_family_profiles_title"])
        assertEquals("Edit Rules", englishMap["dashboard_home_edit_rules_cta"])
        assertEquals("DNS TRAFFIC TODAY", englishMap["dashboard_home_dns_traffic_today"])
        assertEquals("Filtering Efficacy", englishMap["dashboard_home_filtering_efficacy"])
        assertEquals("Peak Protection", englishMap["dashboard_home_peak_protection"])
        assertEquals("Recent DNS Requests", englishMap["dashboard_home_recent_requests_title"])
        assertEquals("View live log", englishMap["dashboard_home_view_live_log"])
        assertEquals("Rule", englishMap["dashboard_home_action_rule"])
        assertEquals("Info", englishMap["dashboard_home_action_info"])
        assertEquals("Blocked", englishMap["dashboard_home_status_blocked"])
        assertEquals("Allowed", englishMap["dashboard_home_status_allowed"])
        assertEquals("Add Child Profile", englishMap["dashboard_home_add_child_profile_button"])

        // Verify Add Child Profile Bottom Sheet Strings
        assertEquals("Add Child Profile", englishMap["dashboard_add_child_title"])
        assertEquals("Toddler", englishMap["dashboard_add_child_age_toddler"])
        assertEquals("Kid", englishMap["dashboard_add_child_age_kid"])
        assertEquals("Teen", englishMap["dashboard_add_child_age_teen"])
        assertEquals("Assign Devices", englishMap["dashboard_add_child_devices_title"])
        assertEquals("Create Child Profile", englishMap["dashboard_add_child_create_cta"])
    }

    @Test
    fun `verify BoxProtectionStatus enum maps to existing string and drawable resources`() {
        for (status in BoxProtectionStatus.entries) {
            assertTrue(status.labelResId != 0, "Status $status must have a valid labelResId")
            assertTrue(status.iconResId != 0, "Status $status must have a valid iconResId")
        }
        assertEquals(R.string.dashboard_home_status_protected, BoxProtectionStatus.PROTECTED.labelResId)
        assertEquals(R.string.dashboard_home_status_not_protected, BoxProtectionStatus.NOT_PROTECTED.labelResId)
        assertEquals(R.string.dashboard_home_status_protection_unavailable, BoxProtectionStatus.UNAVAILABLE.labelResId)
    }

    private fun parseStringResources(file: File): Map<String, String> {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(file)
        doc.documentElement.normalize()

        val stringNodes = doc.getElementsByTagName("string")
        val map = mutableMapOf<String, String>()
        for (i in 0 until stringNodes.length) {
            val element = stringNodes.item(i) as Element
            val name = element.getAttribute("name")
            val content = element.textContent.trim()
            map[name] = content
        }
        return map
    }

    private fun findProjectRoot(): File {
        var current: File? = File(System.getProperty("user.dir") ?: ".")
        while (current != null) {
            if (File(current, "feature/dashboard").exists()) {
                return current
            }
            if (File(current, "android/feature/dashboard").exists()) {
                return File(current, "android")
            }
            current = current.parentFile
        }
        return File(".")
    }
}
