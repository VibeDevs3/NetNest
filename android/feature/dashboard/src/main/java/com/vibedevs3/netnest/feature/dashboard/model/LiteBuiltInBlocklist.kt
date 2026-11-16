package com.vibedevs3.netnest.feature.dashboard.model

import androidx.annotation.StringRes
import com.vibedevs3.netnest.feature.dashboard.R

/**
 * Canonical out-of-the-box protection list for NetNest Lite.
 *
 * DNS filtering only sees hostnames, not URL paths, so Reels/Shorts cannot be
 * isolated from the rest of their app. The Reels categories therefore block the
 * full parent platform (Facebook, YouTube, Instagram). This is intentional and
 * matches the approved product decision for this list.
 *
 * Keep this list in sync with:
 * - esp32-lite/firmware/src/device_registry.cpp (BUILTIN_DEFAULT_DOMAINS)
 * - esp32-lite/simulator/netnest_lite_sim.py (BUILTIN_DEFAULT_DOMAINS)
 */
internal data class LiteBuiltInCategory(
    val key: String,
    @param:StringRes val labelResId: Int,
    val domains: List<String>
)

internal val LITE_BUILT_IN_CATEGORIES: List<LiteBuiltInCategory> = listOf(
    LiteBuiltInCategory(
        key = "facebook_reels",
        labelResId = R.string.dashboard_lite_builtin_facebook_reels,
        domains = listOf(
            "facebook.com",
            "fb.com",
            "fb.watch",
            "fb.me",
            "fbcdn.net",
            "fbsbx.com",
            "facebook.net",
            "messenger.com",
            "m.me"
        )
    ),
    LiteBuiltInCategory(
        key = "youtube_reels",
        labelResId = R.string.dashboard_lite_builtin_youtube_reels,
        domains = listOf(
            "youtube.com",
            "youtu.be",
            "yt.be",
            "ytimg.com",
            "yt3.ggpht.com",
            "ggpht.com",
            "googlevideo.com",
            "youtubei.googleapis.com",
            "youtubekids.com",
            "youtube-nocookie.com",
            "youtubeeducation.com",
            "youtubegaming.com"
        )
    ),
    LiteBuiltInCategory(
        key = "instagram_reels",
        labelResId = R.string.dashboard_lite_builtin_instagram_reels,
        domains = listOf(
            "instagram.com",
            "cdninstagram.com",
            "igcdn.com",
            "ig.me",
            "instagr.am",
            "threads.net",
            "threads.com"
        )
    ),
    LiteBuiltInCategory(
        key = "tiktok",
        labelResId = R.string.dashboard_lite_builtin_tiktok,
        domains = listOf(
            "tiktok.com",
            "tiktokv.com",
            "tiktokv.us",
            "tiktokcdn.com",
            "tiktokcdn-in.com",
            "ttwstatic.com",
            "byteoversea.com",
            "ibytedtos.com",
            "ibyteimg.com",
            "musical.ly"
        )
    ),
    LiteBuiltInCategory(
        key = "adult",
        labelResId = R.string.dashboard_lite_builtin_adult,
        domains = listOf(
            "pornhub.com",
            "xvideos.com",
            "xvideos2.com",
            "xnxx.com",
            "xhamster.com",
            "redtube.com",
            "youporn.com",
            "chaturbate.com",
            "stripchat.com",
            "onlyfans.com",
            "fansly.com",
            "manyvids.com",
            "cam4.com",
            "livejasmin.com",
            "bongacams.com",
            "camsoda.com",
            "myfreecams.com",
            "brazzers.com",
            "spankbang.com",
            "beeg.com",
            "porn.com",
            "tube8.com",
            "tnaflix.com",
            "hclips.com",
            "upornia.com",
            "vjav.com",
            "javhd.com",
            "motherless.com",
            "heavy-r.com",
            "eporner.com",
            "porntrex.com",
            "hqporner.com",
            "pornhd.com",
            "pornone.com",
            "txxx.com",
            "ixxx.com",
            "redgifs.com",
            "literotica.com",
            "youjizz.com",
            "jizzbunker.com",
            "sunporno.com",
            "porn300.com",
            "pornhat.com",
            "vrporn.com",
            "nhentai.net",
            "hanime.tv",
            "hentaihaven.xxx",
            "rule34.xxx",
            "e621.net",
            "adultfriendfinder.com",
            "ashleymadison.com",
            "ome.tv",
            "chatroulette.com"
        )
    ),
    LiteBuiltInCategory(
        key = "ads",
        labelResId = R.string.dashboard_lite_builtin_ads,
        domains = listOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "google-analytics.com",
            "googletagmanager.com",
            "googletagservices.com",
            "adservice.google.com",
            "amazon-adsystem.com",
            "adnxs.com",
            "appnexus.com",
            "criteo.com",
            "criteo.net",
            "taboola.com",
            "outbrain.com",
            "moatads.com",
            "scorecardresearch.com",
            "quantserve.com",
            "quantcount.com",
            "zedo.com",
            "adcolony.com",
            "applovin.com",
            "unityads.unity3d.com",
            "vungle.com",
            "chartboost.com",
            "supersonicads.com",
            "mopub.com",
            "inmobi.com",
            "startapp.com",
            "tapjoy.com",
            "adform.net",
            "smartadserver.com",
            "rubiconproject.com",
            "pubmatic.com",
            "openx.net",
            "casalemedia.com",
            "33across.com",
            "sharethrough.com",
            "teads.tv",
            "spotxchange.com",
            "freewheel.tv",
            "adsafeprotected.com",
            "serving-sys.com",
            "flashtalking.com",
            "mathtag.com",
            "bluekai.com",
            "demdex.net",
            "krxd.net",
            "exelator.com",
            "rlcdn.com",
            "agkn.com",
            "hotjar.com",
            "mixpanel.com",
            "segment.io",
            "amplitude.com",
            "branch.io",
            "adjust.com",
            "appsflyer.com",
            "kochava.com",
            "clarity.ms"
        )
    ),
    LiteBuiltInCategory(
        key = "malware",
        labelResId = R.string.dashboard_lite_builtin_malware,
        domains = listOf(
            "malware-traffic-analysis.net",
            "vxvault.net",
            "cybercrime-tracker.net",
            "malwaredomainlist.com",
            "bfore.ai",
            "tracker.zemana.com",
            "amtso.org",
            "malware.wicar.org",
            "coinhive.com",
            "coin-hive.com",
            "crypto-loot.com",
            "cryptoloot.pro",
            "webminepool.com",
            "webmine.pro",
            "minero.cc",
            "authedmine.com",
            "deepminer.net"
        )
    )
)

internal val LITE_BUILT_IN_DOMAINS: Set<String> =
    LITE_BUILT_IN_CATEGORIES.flatMap { it.domains }.toSet()

/**
 * Returns the built-in category that already covers [rawDomain], or null when the
 * domain is not covered by out-of-the-box protection.
 *
 * Matching mirrors the firmware's suffix rule: `youtube.com` and `m.youtube.com`
 * both resolve to the `youtube_reels` category, while `notyoutube.com` does not.
 * Input is normalized first, so pasted URLs and mixed case are accepted.
 */
internal fun liteBuiltInCategoryFor(rawDomain: String): LiteBuiltInCategory? {
    val domain = rawDomain
        .trim()
        .lowercase()
        .removePrefix("https://")
        .removePrefix("http://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore(':')
        .trimEnd('.')
    if (domain.isEmpty() || !domain.contains('.')) return null

    return LITE_BUILT_IN_CATEGORIES.firstOrNull { category ->
        category.domains.any { rule -> domain == rule || domain.endsWith(".$rule") }
    }
}
