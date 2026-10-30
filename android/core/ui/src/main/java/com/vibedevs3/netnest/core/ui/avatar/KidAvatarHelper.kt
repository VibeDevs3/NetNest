package com.vibedevs3.netnest.core.ui.avatar

import com.vibedevs3.netnest.core.ui.R
import kotlin.math.abs

data class KidAvatar(
    val id: Int,
    val key: String,
    val drawableResId: Int
)

object KidAvatarHelper {

    val ALL_AVATARS: List<KidAvatar> = listOf(
        KidAvatar(1, "avatar:1", R.drawable.ic_avatar_kid_1),
        KidAvatar(2, "avatar:2", R.drawable.ic_avatar_kid_2),
        KidAvatar(3, "avatar:3", R.drawable.ic_avatar_kid_3),
        KidAvatar(4, "avatar:4", R.drawable.ic_avatar_kid_4),
        KidAvatar(5, "avatar:5", R.drawable.ic_avatar_kid_5),
        KidAvatar(6, "avatar:6", R.drawable.ic_avatar_kid_6),
        KidAvatar(7, "avatar:7", R.drawable.ic_avatar_kid_7),
        KidAvatar(8, "avatar:8", R.drawable.ic_avatar_kid_8),
        KidAvatar(9, "avatar:9", R.drawable.ic_avatar_kid_9),
        KidAvatar(10, "avatar:10", R.drawable.ic_avatar_kid_10),
        KidAvatar(11, "avatar:11", R.drawable.ic_avatar_kid_11),
        KidAvatar(12, "avatar:12", R.drawable.ic_avatar_kid_12),
        KidAvatar(13, "avatar:13", R.drawable.ic_avatar_kid_13),
        KidAvatar(14, "avatar:14", R.drawable.ic_avatar_kid_14),
        KidAvatar(15, "avatar:15", R.drawable.ic_avatar_kid_15),
        KidAvatar(16, "avatar:16", R.drawable.ic_avatar_kid_16),
        KidAvatar(17, "avatar:17", R.drawable.ic_avatar_kid_17),
        KidAvatar(18, "avatar:18", R.drawable.ic_avatar_kid_18),
        KidAvatar(19, "avatar:19", R.drawable.ic_avatar_kid_19),
        KidAvatar(20, "avatar:20", R.drawable.ic_avatar_kid_20),
        KidAvatar(21, "avatar:21", R.drawable.ic_avatar_kid_21),
        KidAvatar(22, "avatar:22", R.drawable.ic_avatar_kid_22),
        KidAvatar(23, "avatar:23", R.drawable.ic_avatar_kid_23),
        KidAvatar(24, "avatar:24", R.drawable.ic_avatar_kid_24),
        KidAvatar(25, "avatar:25", R.drawable.ic_avatar_kid_25),
        KidAvatar(26, "avatar:26", R.drawable.ic_avatar_kid_26),
        KidAvatar(27, "avatar:27", R.drawable.ic_avatar_kid_27),
        KidAvatar(28, "avatar:28", R.drawable.ic_avatar_kid_28),
        KidAvatar(29, "avatar:29", R.drawable.ic_avatar_kid_29),
        KidAvatar(30, "avatar:30", R.drawable.ic_avatar_kid_30),
        KidAvatar(31, "avatar:31", R.drawable.ic_avatar_kid_31),
        KidAvatar(32, "avatar:32", R.drawable.ic_avatar_kid_32),
        KidAvatar(33, "avatar:33", R.drawable.ic_avatar_kid_33),
        KidAvatar(34, "avatar:34", R.drawable.ic_avatar_kid_34),
        KidAvatar(35, "avatar:35", R.drawable.ic_avatar_kid_35),
        KidAvatar(36, "avatar:36", R.drawable.ic_avatar_kid_36),
        KidAvatar(37, "avatar:37", R.drawable.ic_avatar_kid_37),
        KidAvatar(38, "avatar:38", R.drawable.ic_avatar_kid_38),
        KidAvatar(39, "avatar:39", R.drawable.ic_avatar_kid_39),
        KidAvatar(40, "avatar:40", R.drawable.ic_avatar_kid_40),
        KidAvatar(41, "avatar:41", R.drawable.ic_avatar_kid_41),
        KidAvatar(42, "avatar:42", R.drawable.ic_avatar_kid_42),
        KidAvatar(43, "avatar:43", R.drawable.ic_avatar_kid_43),
        KidAvatar(44, "avatar:44", R.drawable.ic_avatar_kid_44),
        KidAvatar(45, "avatar:45", R.drawable.ic_avatar_kid_45),
        KidAvatar(46, "avatar:46", R.drawable.ic_avatar_kid_46),
        KidAvatar(47, "avatar:47", R.drawable.ic_avatar_kid_47),
        KidAvatar(48, "avatar:48", R.drawable.ic_avatar_kid_48),
        KidAvatar(49, "avatar:49", R.drawable.ic_avatar_kid_49),
        KidAvatar(50, "avatar:50", R.drawable.ic_avatar_kid_50),
        KidAvatar(51, "avatar:51", R.drawable.ic_avatar_kid_51),
        KidAvatar(52, "avatar:52", R.drawable.ic_avatar_kid_52),
        KidAvatar(53, "avatar:53", R.drawable.ic_avatar_kid_53),
        KidAvatar(54, "avatar:54", R.drawable.ic_avatar_kid_54),
        KidAvatar(55, "avatar:55", R.drawable.ic_avatar_kid_55),
        KidAvatar(56, "avatar:56", R.drawable.ic_avatar_kid_56),
        KidAvatar(57, "avatar:57", R.drawable.ic_avatar_kid_57),
        KidAvatar(58, "avatar:58", R.drawable.ic_avatar_kid_58),
        KidAvatar(59, "avatar:59", R.drawable.ic_avatar_kid_59),
        KidAvatar(60, "avatar:60", R.drawable.ic_avatar_kid_60),
        KidAvatar(61, "avatar:61", R.drawable.ic_avatar_kid_61),
        KidAvatar(62, "avatar:62", R.drawable.ic_avatar_kid_62),
        KidAvatar(63, "avatar:63", R.drawable.ic_avatar_kid_63),
        KidAvatar(64, "avatar:64", R.drawable.ic_avatar_kid_64),
        KidAvatar(65, "avatar:65", R.drawable.ic_avatar_kid_65),
        KidAvatar(66, "avatar:66", R.drawable.ic_avatar_kid_66),
        KidAvatar(67, "avatar:67", R.drawable.ic_avatar_kid_67),
        KidAvatar(68, "avatar:68", R.drawable.ic_avatar_kid_68),
        KidAvatar(69, "avatar:69", R.drawable.ic_avatar_kid_69),
        KidAvatar(70, "avatar:70", R.drawable.ic_avatar_kid_70),
        KidAvatar(71, "avatar:71", R.drawable.ic_avatar_kid_71),
        KidAvatar(72, "avatar:72", R.drawable.ic_avatar_kid_72),
        KidAvatar(73, "avatar:73", R.drawable.ic_avatar_kid_73),
        KidAvatar(74, "avatar:74", R.drawable.ic_avatar_kid_74),
        KidAvatar(75, "avatar:75", R.drawable.ic_avatar_kid_75),
        KidAvatar(76, "avatar:76", R.drawable.ic_avatar_kid_76),
        KidAvatar(77, "avatar:77", R.drawable.ic_avatar_kid_77),
        KidAvatar(78, "avatar:78", R.drawable.ic_avatar_kid_78),
        KidAvatar(79, "avatar:79", R.drawable.ic_avatar_kid_79),
        KidAvatar(80, "avatar:80", R.drawable.ic_avatar_kid_80),
        KidAvatar(81, "avatar:81", R.drawable.ic_avatar_kid_81),
        KidAvatar(82, "avatar:82", R.drawable.ic_avatar_kid_82),
        KidAvatar(83, "avatar:83", R.drawable.ic_avatar_kid_83),
        KidAvatar(84, "avatar:84", R.drawable.ic_avatar_kid_84),
        KidAvatar(85, "avatar:85", R.drawable.ic_avatar_kid_85),
        KidAvatar(86, "avatar:86", R.drawable.ic_avatar_kid_86),
        KidAvatar(87, "avatar:87", R.drawable.ic_avatar_kid_87),
        KidAvatar(88, "avatar:88", R.drawable.ic_avatar_kid_88),
        KidAvatar(89, "avatar:89", R.drawable.ic_avatar_kid_89),
        KidAvatar(90, "avatar:90", R.drawable.ic_avatar_kid_90),
        KidAvatar(91, "avatar:91", R.drawable.ic_avatar_kid_91),
        KidAvatar(92, "avatar:92", R.drawable.ic_avatar_kid_92),
        KidAvatar(93, "avatar:93", R.drawable.ic_avatar_kid_93),
        KidAvatar(94, "avatar:94", R.drawable.ic_avatar_kid_94),
        KidAvatar(95, "avatar:95", R.drawable.ic_avatar_kid_95),
        KidAvatar(96, "avatar:96", R.drawable.ic_avatar_kid_96),
        KidAvatar(97, "avatar:97", R.drawable.ic_avatar_kid_97),
        KidAvatar(98, "avatar:98", R.drawable.ic_avatar_kid_98),
        KidAvatar(99, "avatar:99", R.drawable.ic_avatar_kid_99),
        KidAvatar(100, "avatar:100", R.drawable.ic_avatar_kid_100),
        KidAvatar(101, "avatar:101", R.drawable.ic_avatar_kid_101),
        KidAvatar(102, "avatar:102", R.drawable.ic_avatar_kid_102),
        KidAvatar(103, "avatar:103", R.drawable.ic_avatar_kid_103),
        KidAvatar(104, "avatar:104", R.drawable.ic_avatar_kid_104),
        KidAvatar(105, "avatar:105", R.drawable.ic_avatar_kid_105),
        KidAvatar(106, "avatar:106", R.drawable.ic_avatar_kid_106),
        KidAvatar(107, "avatar:107", R.drawable.ic_avatar_kid_107),
        KidAvatar(108, "avatar:108", R.drawable.ic_avatar_kid_108),
        KidAvatar(109, "avatar:109", R.drawable.ic_avatar_kid_109),
        KidAvatar(110, "avatar:110", R.drawable.ic_avatar_kid_110),
        KidAvatar(111, "avatar:111", R.drawable.ic_avatar_kid_111),
        KidAvatar(112, "avatar:112", R.drawable.ic_avatar_kid_112),
        KidAvatar(113, "avatar:113", R.drawable.ic_avatar_kid_113),
        KidAvatar(114, "avatar:114", R.drawable.ic_avatar_kid_114),
        KidAvatar(115, "avatar:115", R.drawable.ic_avatar_kid_115),
        KidAvatar(116, "avatar:116", R.drawable.ic_avatar_kid_116),
        KidAvatar(117, "avatar:117", R.drawable.ic_avatar_kid_117),
        KidAvatar(118, "avatar:118", R.drawable.ic_avatar_kid_118),
        KidAvatar(119, "avatar:119", R.drawable.ic_avatar_kid_119),
        KidAvatar(120, "avatar:120", R.drawable.ic_avatar_kid_120),
        KidAvatar(121, "avatar:121", R.drawable.ic_avatar_kid_121),
        KidAvatar(122, "avatar:122", R.drawable.ic_avatar_kid_122),
        KidAvatar(123, "avatar:123", R.drawable.ic_avatar_kid_123),
        KidAvatar(124, "avatar:124", R.drawable.ic_avatar_kid_124),
        KidAvatar(125, "avatar:125", R.drawable.ic_avatar_kid_125),
        KidAvatar(126, "avatar:126", R.drawable.ic_avatar_kid_126),
        KidAvatar(127, "avatar:127", R.drawable.ic_avatar_kid_127),
        KidAvatar(128, "avatar:128", R.drawable.ic_avatar_kid_128),
        KidAvatar(129, "avatar:129", R.drawable.ic_avatar_kid_129),
        KidAvatar(130, "avatar:130", R.drawable.ic_avatar_kid_130),
        KidAvatar(131, "avatar:131", R.drawable.ic_avatar_kid_131),
        KidAvatar(132, "avatar:132", R.drawable.ic_avatar_kid_132),
        KidAvatar(133, "avatar:133", R.drawable.ic_avatar_kid_133),
        KidAvatar(134, "avatar:134", R.drawable.ic_avatar_kid_134),
        KidAvatar(135, "avatar:135", R.drawable.ic_avatar_kid_135),
        KidAvatar(136, "avatar:136", R.drawable.ic_avatar_kid_136),
        KidAvatar(137, "avatar:137", R.drawable.ic_avatar_kid_137),
        KidAvatar(138, "avatar:138", R.drawable.ic_avatar_kid_138),
        KidAvatar(139, "avatar:139", R.drawable.ic_avatar_kid_139),
        KidAvatar(140, "avatar:140", R.drawable.ic_avatar_kid_140),
        KidAvatar(141, "avatar:141", R.drawable.ic_avatar_kid_141),
        KidAvatar(142, "avatar:142", R.drawable.ic_avatar_kid_142),
        KidAvatar(143, "avatar:143", R.drawable.ic_avatar_kid_143),
        KidAvatar(144, "avatar:144", R.drawable.ic_avatar_kid_144),
        KidAvatar(145, "avatar:145", R.drawable.ic_avatar_kid_145)
    )

    private val avatarMap: Map<String, KidAvatar> = ALL_AVATARS.associateBy { it.key }

    /**
     * Top featured avatars for quick horizontal carousel selection.
     */
    val FEATURED_AVATARS: List<KidAvatar> = listOf(
        ALL_AVATARS[0],   // 1
        ALL_AVATARS[4],   // 5
        ALL_AVATARS[11],  // 12
        ALL_AVATARS[24],  // 25
        ALL_AVATARS[32],  // 33
        ALL_AVATARS[47],  // 48
        ALL_AVATARS[60],  // 61
        ALL_AVATARS[77],  // 78
        ALL_AVATARS[99],  // 100
        ALL_AVATARS[120]  // 121
    )

    fun getAvatarByKey(key: String?): KidAvatar? {
        if (key.isNullOrBlank()) return null
        return avatarMap[key] ?: run {
            // Also accept numeric string like "12" or "avatar:12"
            val num = key.removePrefix("avatar:").toIntOrNull()
            if (num != null && num in 1..145) {
                ALL_AVATARS[num - 1]
            } else null
        }
    }

    /**
     * Returns the assigned avatar if present in description, or a deterministic fallback
     * based on profileId so every child profile displays a distinct, colorful avatar.
     */
    fun getAvatarForProfile(profileId: Int, description: String?): KidAvatar {
        val parsedKey = parseAvatarKey(description)
        getAvatarByKey(parsedKey)?.let { return it }

        // Deterministic fallback using profileId
        val fallbackIndex = (abs(profileId) % ALL_AVATARS.size)
        return ALL_AVATARS[fallbackIndex]
    }

    /**
     * Encodes the chosen avatar with the age stage string into description.
     * E.g. "avatar:12|Kid (6-12)" or "|Kid (6-12)"
     */
    fun buildDescription(avatarKey: String?, ageStage: String): String {
        val trimmedStage = ageStage.trim()
        return if (!avatarKey.isNullOrBlank()) {
            "$avatarKey|$trimmedStage"
        } else {
            trimmedStage
        }
    }

    /**
     * Extracts the displayable age stage from a possibly avatar-encoded description string.
     */
    fun parseAgeStage(description: String?): String {
        if (description.isNullOrBlank()) return ""
        return if (description.contains("|")) {
            description.substringAfter("|").trim()
        } else {
            description.trim()
        }
    }

    /**
     * Extracts the avatar key (e.g. "avatar:12") if encoded in description.
     */
    fun parseAvatarKey(description: String?): String? {
        if (description.isNullOrBlank()) return null
        val prefix = if (description.contains("|")) {
            description.substringBefore("|").trim()
        } else {
            description.trim()
        }
        return if (prefix.startsWith("avatar:")) prefix else null
    }
}
