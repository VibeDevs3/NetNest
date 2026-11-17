import logging
from typing import List, Dict, Set
from sqlalchemy.orm import Session
from app.models.device import Device
from app.models.profile import Profile
from app.models.policy import Policy, Rule
from app.core.config import settings
from app.integrations.adguard.client import AdGuardClient, AdGuardError

logger = logging.getLogger(__name__)

# Standard domains for category blocklists when converted to DNS rules
CATEGORY_DOMAINS: Dict[str, List[str]] = {
    "adult": [
        "pornhub.com", "xvideos.com", "xnxx.com", "redtube.com", "youporn.com",
        "chaturbate.com", "stripchat.com", "onlyfans.com", "cam4.com", "livejasmin.com"
    ],
    "gambling": [
        "bet365.com", "pokerstars.com", "bovada.lv", "draftkings.com", "fanduel.com",
        "1xbet.com", "betway.com", "stake.com", "888casino.com", "roobet.com"
    ],
    "social": [
        "tiktok.com", "instagram.com", "facebook.com", "snapchat.com",
        "twitter.com", "x.com", "reddit.com"
    ],
    "gaming": [
        "roblox.com", "steampowered.com", "epicgames.com", "twitch.tv", "discord.com"
    ],
    "streaming": [
        "netflix.com", "nflxvideo.net", "disneyplus.com", "primevideo.com", "hulu.com", "spotify.com"
    ],
    "p2p": [
        "thepiratebay.org", "1337x.to", "yts.mx", "rarbg.to", "torrentfreak.com", "tracker.opentrackr.org"
    ],
    "ads": [
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "google-analytics.com", "googletagmanager.com", "googletagservices.com",
        "adservice.google.com", "amazon-adsystem.com", "adnxs.com",
        "appnexus.com", "criteo.com", "criteo.net", "taboola.com",
        "outbrain.com", "moatads.com", "scorecardresearch.com", "quantserve.com",
        "quantcount.com", "zedo.com", "adcolony.com", "applovin.com",
        "unityads.unity3d.com", "vungle.com", "chartboost.com",
        "supersonicads.com", "mopub.com", "inmobi.com", "startapp.com",
        "tapjoy.com", "adform.net", "smartadserver.com", "rubiconproject.com",
        "pubmatic.com", "openx.net", "casalemedia.com", "33across.com",
        "sharethrough.com", "teads.tv", "spotxchange.com", "freewheel.tv",
        "adsafeprotected.com", "serving-sys.com", "flashtalking.com",
        "mathtag.com", "bluekai.com", "demdex.net", "krxd.net", "exelator.com",
        "rlcdn.com", "agkn.com", "hotjar.com", "mixpanel.com", "segment.io",
        "amplitude.com", "branch.io", "adjust.com", "appsflyer.com",
        "kochava.com", "clarity.ms"
    ],
    "malware": [
        "malware-traffic-analysis.net", "vxvault.net", "cybercrime-tracker.net",
        "malwaredomainlist.com", "bfore.ai", "tracker.zemana.com", "amtso.org",
        "malware.wicar.org", "coinhive.com", "coin-hive.com", "crypto-loot.com",
        "cryptoloot.pro", "webminepool.com", "webmine.pro", "minero.cc",
        "authedmine.com", "deepminer.net"
    ]
}

# Authoritative domain bundles for specific popular child services (ADR-019 & Commercial Engine)
SERVICE_DOMAINS: Dict[str, List[str]] = {
    # ── Social Platforms ──
    "youtube": [
        "youtube.com", "youtu.be", "ytimg.com", "googlevideo.com", "youtubei.googleapis.com",
        "youtubekids.com", "yt.be", "youtube-nocookie.com", "yt3.ggpht.com", "ggpht.com",
        "wide-youtube.l.google.com", "youtubeeducation.com", "youtubegaming.com"
    ],
    "tiktok": [
        "tiktok.com", "tiktokv.com", "tiktokcdn.com", "byteoversea.com", "musical.ly",
        "ibytedtos.com", "tiktokv.us", "ibyteimg.com", "tiktokcdn-in.com", "ttwstatic.com"
    ],
    "instagram": [
        "instagram.com", "cdninstagram.com", "igcdn.com", "ig.me", "threads.net", "threads.com"
    ],
    "facebook": [
        "facebook.com", "fbcdn.net", "messenger.com", "fbsbx.com", "facebook.net", "fb.com", "fb.watch", "fb.me", "m.me"
    ],
    "discord": [
        "discord.com", "discordapp.com", "discord.gg", "discordapp.net", "discord.media", "discordcdn.com"
    ],

    # ── Gaming Platforms ──
    "roblox": [
        "roblox.com", "rbxcdn.com", "roblox.cn", "rbx.com", "robloxlabs.com", "rbxauth.com"
    ],
    "pubg": [
        "pubgmobile.com", "gpubgm.com", "pubg.com", "krafton.com", "proximabeta.com",
        "levelinfinite.com", "gcloudcs.com", "cloudshield.tencent.com", "intlgame.com",
        "tpns.tencent.com", "vrmatrix.com", "midasbuy.com", "igamebuy.com", "tencentmusic.com",
        "broker.intlgame.com"
    ],
    "freefire": [
        "freefiremobile.com", "freefire.com", "garena.com", "garenanow.com", "ff.garena.com",
        "dpub.freefiremobile.com", "dl.dir.freefiremobile.com", "client.freefiremobile.com",
        "ff.akamaized.net", "ffcdn.freefiremobile.com", "freefire.games"
    ],
    "fcmobile": [
        "ea.com", "ea-sports.com", "origin.com", "fifa.com", "fut.ea.com", "tiberius.ea.com",
        "pin-api.ea.com", "gosredirector.ea.com", "nucleus.ea.com", "biware.com", "eamobile.com"
    ],
    "efootball": [
        "konami.net", "konami.com", "konamiam.com", "konami.jp", "pes.konami.net",
        "efootball.konami.net", "e-football.konami.net", "my.konami.net", "prog.konami.net"
    ]
}

# Reels/Shorts cannot be isolated at the DNS layer, so these service keys
# intentionally block the full parent platform (ADR-019).
SERVICE_DOMAINS["facebook_reels"] = SERVICE_DOMAINS["facebook"]
SERVICE_DOMAINS["youtube_reels"] = SERVICE_DOMAINS["youtube"]
SERVICE_DOMAINS["instagram_reels"] = SERVICE_DOMAINS["instagram"]

# Anti-Circumvention Shields: Blocks Android Private DNS (DoT), Apple iCloud Private Relay,
# browser DoH canaries, and top mobile VPN endpoints so devices cannot bypass local LAN DNS.
ANTI_CIRCUMVENTION_DOMAINS: List[str] = [
    # Canary domains (disables Firefox/Chrome DoH & Apple Private Relay auto-upgrade)
    "use-application-dns.net",
    "mask.icloud.com",
    "mask-h2.icloud.com",
    "mask-api.icloud.com",

    # Android Private DNS & DoT bootstrap endpoints
    "dns.google",
    "dns.google.com",
    "cloudflare-dns.com",
    "one.one.one.one",
    "1dot1dot1dot1.cloudflare-dns.com",
    "dns.quad9.net",
    "dns.adguard-dns.com",
    "dns.adguard.com",
    "doh.cleanbrowsing.org",
    "doh.opendns.com",
    "dns.nextdns.io",
    "doh.mullvad.net",

    # Cloudflare WARP (1.1.1.1 app bypass)
    "cloudflareclient.com",
    "warp.cloudflare.com",

    # Top Mobile VPNs Popular in Bangladesh & South Asia
    "turbovpn.co",
    "turbovpn.com",
    "innovativeconnecting.com",
    "supervpn.top",
    "supervpn.net",
    "supervpn.org",
    "thundervpn.net",
    "thundervpn.com",
    "signallab.org",
    "protonvpn.com",
    "protonvpn.ch",
    "nordvpn.com",
    "nordsec.com",
    "expressvpn.com",
    "expressapis.com",
    "surfshark.com",
    "surfshark.net",
    "psiphon3.com",
    "psiphon.ca",
    "windscribe.com",
    "cyberghostvpn.com",
    "hotspotshield.com",
    "anchorfree.com",
    "speedify.com",
    "tunnelbear.com",
    "hideman.net",
    "betternet.co",
    "touchvpn.net",
    "hola.org",
    "purevpn.com",
    "zenmate.com",
    "browsec.com",
    "urban-vpn.com",
]

# Native AdGuard Home blocked services that map directly to NetNest service keys
NATIVE_ADGUARD_SERVICE_MAP: Dict[str, str] = {
    "youtube": "youtube",
    "tiktok": "tiktok",
    "instagram": "instagram",
    "facebook": "facebook",
    "discord": "discord",
    "roblox": "roblox",
}

SAFE_SEARCH_REWRITES: Dict[str, str] = {
    "google.com": "forcesafesearch.google.com",
    "www.google.com": "forcesafesearch.google.com",
    "bing.com": "strict.bing.com",
    "www.bing.com": "strict.bing.com",
    "duckduckgo.com": "safe.duckduckgo.com",
    "youtube.com": "restrict.youtube.com",
    "www.youtube.com": "restrict.youtube.com",
    "m.youtube.com": "restrict.youtube.com",
    "youtubei.googleapis.com": "restrict.youtube.com",
}

SAFE_BROWSING_DOMAINS: List[str] = [
    "malware-traffic-analysis.net",
    "openphish.com",
    "vxvault.net",
    "tracker.zemana.com",
    "malwaredomainlist.com",
    "cybercrime-tracker.net",
    "bfore.ai",
    "phishtank.org",
]

from datetime import datetime, timezone
from app.services.schedule_evaluator import is_policy_active, is_curfew_active

def compile_adguard_rules(db: Session, current_time_utc: datetime | None = None) -> List[str]:
    """
    Compiles all active policies, device assignments, and rules from SQLite
    into AdGuard Home client-scoped and global filter rules.
    Takes into account active schedule windows (Layer 3 enforcement).
    Syntax:
      - Block: ||domain.com^$client=192.168.0.x
      - Allow: @@||domain.com^$client=192.168.0.x (exception rule)
    """
    eval_time = current_time_utc or datetime.now(timezone.utc)
    allow_rules: List[str] = []
    block_rules: List[str] = []
    seen_rules: Set[str] = set()

    def add_rule(rule_str: str, is_allow: bool):
        if rule_str not in seen_rules:
            seen_rules.add(rule_str)
            if is_allow:
                allow_rules.append(rule_str)
            else:
                block_rules.append(rule_str)

    # ── Global Anti-Circumvention Rules (Layer 1 Shield) ──
    # Blocks Private DNS (DoT) and Apple iCloud Private Relay network-wide
    for ac_domain in ANTI_CIRCUMVENTION_DOMAINS:
        add_rule(f"||{ac_domain}^", is_allow=False)

    # Track policies assigned to child profiles or devices so they are NEVER leaked as global network rules
    assigned_policy_ids: Set[int] = set()

    # 1. Device-specific rules via assigned Profile or Override Policy
    devices = db.query(Device).filter(Device.enabled == True).all()
    for device in devices:
        ip = (device.ip_address or "").strip()
        if not ip:
            continue

        active_policy: Policy | None = None
        if device.override_policy_id:
            assigned_policy_ids.add(device.override_policy_id)
            active_policy = db.query(Policy).filter(Policy.id == device.override_policy_id, Policy.enabled == True).first()
        elif device.profile_id:
            profile = db.query(Profile).filter(Profile.id == device.profile_id).first()
            if profile and profile.policy_id:
                assigned_policy_ids.add(profile.policy_id)
                if profile.enabled:
                    active_policy = db.query(Policy).filter(Policy.id == profile.policy_id, Policy.enabled == True).first()

        if not active_policy:
            continue

        # ── Anti-Bypass: Block QUIC (HTTP/3) UDP 443 for this child client ──
        add_rule(f"||*^$quic,client={ip}", is_allow=False)

        # ── Layer 3: Curfew / Bedtime Downtime Schedule ──
        # When curfew is active (and not paused by bonus time), inject total internet pause blackout rule
        if is_curfew_active(db, active_policy.id, eval_time):
            add_rule(f"||*^$client={ip}", is_allow=False)
            add_rule(f"/.*/$client={ip}", is_allow=False)

        # ── Layer 2: 24/7 Policy Content & Service Protection ──
        # Rules (Adult, Gaming, Apps, Custom Domains) are ALWAYS enforced for this child
        for rule in active_policy.rules:
            if not rule.enabled:
                continue

            action_is_allow = rule.action.strip().upper() == "ALLOW"
            prefix = "@@||" if action_is_allow else "||"

            rule_type = rule.type.strip().upper()
            if rule_type == "DOMAIN":
                clean_target = rule.target.strip().lstrip("*.").strip()
                if clean_target:
                    rule_str = f"{prefix}{clean_target}^$client={ip}"
                    add_rule(rule_str, action_is_allow)

            elif rule_type == "CATEGORY":
                category_key = rule.target.strip().lower()
                for cat_domain in CATEGORY_DOMAINS.get(category_key, []):
                    rule_str = f"{prefix}{cat_domain}^$client={ip}"
                    add_rule(rule_str, action_is_allow)

            elif rule_type == "SERVICE":
                service_key = rule.target.strip().lower()
                for svc_domain in SERVICE_DOMAINS.get(service_key, []):
                    rule_str = f"{prefix}{svc_domain}^$client={ip}"
                    add_rule(rule_str, action_is_allow)

        # Safety shields compilation for active policy (always 24/7)
        if active_policy.safe_search_enabled:
            for s_domain, s_rewrite in SAFE_SEARCH_REWRITES.items():
                rule_str = f"||{s_domain}^$dnsrewrite={s_rewrite},client={ip}"
                add_rule(rule_str, is_allow=False)

        if active_policy.safe_browsing_enabled:
            for sb_domain in SAFE_BROWSING_DOMAINS:
                rule_str = f"||{sb_domain}^$client={ip}"
                add_rule(rule_str, is_allow=False)

        if active_policy.parental_control_enabled:
            for adult_domain in CATEGORY_DOMAINS.get("adult", []):
                rule_str = f"||{adult_domain}^$client={ip}"
                add_rule(rule_str, is_allow=False)

    # Also record any policy assigned to existing profiles or devices (even if disabled or without IP)
    # so their rules NEVER leak as global network rules
    for p in db.query(Profile).filter(Profile.policy_id.isnot(None)).all():
        assigned_policy_ids.add(p.policy_id)
    for d in db.query(Device).filter(Device.override_policy_id.isnot(None)).all():
        assigned_policy_ids.add(d.override_policy_id)

    # 2. Strict Client Isolation Guarantee
    # Content, category, and service blocking policies are strictly client-scoped to assigned child devices.
    # Unassigned devices (parents, IoT, smart TVs, guests) are NEVER blocked by parental policies.
    # Unassigned policies in the database remain dormant until explicitly linked to a child profile or device.

    # AdGuard convention: exceptions/allowlist first, then blocklist
    return allow_rules + block_rules

def sync_persistent_clients(db: Session, client: AdGuardClient) -> None:
    """
    Synchronizes child devices and assigned policies into AdGuard Home's persistent client registry.
    This registers each child device with IP + MAC, sets parental/safesearch flags, and applies
    AdGuard Home's native blocked services directly to the client.
    """
    if not hasattr(client, "sync_client"):
        return

    devices = db.query(Device).filter(Device.enabled == True).all()
    for device in devices:
        ip = (device.ip_address or "").strip()
        mac = (device.network_identifier or "").strip()
        ids = [i for i in [ip, mac] if i]
        if not ids:
            continue

        active_policy: Policy | None = None
        profile_name = "Device"
        if device.override_policy_id:
            active_policy = db.query(Policy).filter(Policy.id == device.override_policy_id, Policy.enabled == True).first()
            profile_name = f"Override ({device.name})"
        elif device.profile_id:
            profile = db.query(Profile).filter(Profile.id == device.profile_id).first()
            if profile and profile.enabled and profile.policy_id:
                active_policy = db.query(Policy).filter(Policy.id == profile.policy_id, Policy.enabled == True).first()
                profile_name = f"{profile.name} ({device.name})"

        if not active_policy:
            continue

        # Extract native blocked services for this policy
        blocked_svcs: List[str] = []
        for rule in active_policy.rules:
            if rule.enabled and rule.action.strip().upper() == "BLOCK" and rule.type.strip().upper() == "SERVICE":
                svc_key = rule.target.strip().lower()
                if svc_key in NATIVE_ADGUARD_SERVICE_MAP:
                    blocked_svcs.append(NATIVE_ADGUARD_SERVICE_MAP[svc_key])

        client_payload = {
            "name": profile_name,
            "ids": ids,
            "use_global_settings": False,
            "filtering_enabled": True,
            "parental_enabled": bool(active_policy.parental_control_enabled),
            "safebrowsing_enabled": bool(active_policy.safe_browsing_enabled),
            "safesearch_enabled": bool(active_policy.safe_search_enabled),
            "use_global_blocked_services": False,
            "blocked_services": blocked_svcs,
            "upstreams": [],
            "tags": ["user_child"]
        }

        try:
            client.sync_client(client_payload)
        except Exception as e:
            logger.warning("Failed to sync client %s to AdGuard Home: %s", profile_name, e)

_last_reconciled_rules: List[str] | None = None

def reconcile_policies(db: Session, client: AdGuardClient | None = None, force: bool = False) -> List[str]:
    """
    Reconciles all database policy definitions with AdGuard Home filter rules.
    If AdGuard client is not provided or unconfigured, compilation still completes gracefully.
    If rules haven't changed since last reconciliation and force is False, skips remote push.
    """
    global _last_reconciled_rules
    compiled_rules = compile_adguard_rules(db)

    adguard_client = client
    if adguard_client is None:
        if settings.ADGUARD_USERNAME and settings.ADGUARD_PASSWORD:
            adguard_client = AdGuardClient(
                base_url=settings.ADGUARD_BASE_URL,
                username=settings.ADGUARD_USERNAME,
                password=settings.ADGUARD_PASSWORD.get_secret_value() if settings.ADGUARD_PASSWORD else None,
                timeout_seconds=settings.ADGUARD_TIMEOUT_SECONDS
            )

    if adguard_client:
        if not force and _last_reconciled_rules is not None and _last_reconciled_rules == compiled_rules:
            logger.debug("AdGuard rules unchanged (%d rules), skipping remote push.", len(compiled_rules))
            return compiled_rules

        try:
            adguard_client.set_rules(compiled_rules)
            _last_reconciled_rules = list(compiled_rules)
            logger.info("Successfully reconciled %d policy rules to AdGuard Home", len(compiled_rules))
        except AdGuardError as e:
            logger.warning("AdGuard reconciliation failed (non-blocking): %s", e)
        except Exception as e:
            logger.warning("Unexpected error during AdGuard reconciliation: %s", e)

        try:
            sync_persistent_clients(db, adguard_client)
        except Exception as e:
            logger.debug("AdGuard persistent client sync non-blocking error: %s", e)

        try:
            sync_appliance_nat_redirects()
        except Exception as e:
            logger.debug("Appliance NAT redirect sync non-blocking error: %s", e)

        try:
            sync_secondary_virtual_ip()
        except Exception as e:
            logger.debug("Appliance secondary virtual IP sync non-blocking error: %s", e)
    else:
        logger.debug("AdGuard not configured, skipping remote rules push. Compiled %d rules.", len(compiled_rules))

    return compiled_rules


def sync_appliance_nat_redirects() -> bool:
    """
    Ensures appliance-level NAT redirection for port 53 (DNS) is active.
    Catches queries sent to secondary DNS or hardcoded DNS and forces them to local AdGuard Home (port 53).
    Safe no-op on non-Linux development environments (Windows/macOS).
    """
    import sys
    import shutil
    import subprocess

    if sys.platform != "linux":
        return False

    iptables_bin = shutil.which("iptables")
    if not iptables_bin:
        return False

    try:
        # Base redirect: any UDP/TCP port 53 packet received by appliance is redirected to local port 53
        for proto in ("udp", "tcp"):
            check_cmd = [iptables_bin, "-t", "nat", "-C", "PREROUTING", "-p", proto, "--dport", "53", "-j", "REDIRECT", "--to-ports", "53"]
            res = subprocess.run(check_cmd, capture_output=True)
            if res.returncode != 0:
                add_cmd = [iptables_bin, "-t", "nat", "-A", "PREROUTING", "-p", proto, "--dport", "53", "-j", "REDIRECT", "--to-ports", "53"]
                subprocess.run(add_cmd, capture_output=True)
        return True
    except Exception as e:
        logger.debug("Appliance NAT redirect sync error (non-blocking): %s", e)
        return False


def sync_secondary_virtual_ip() -> bool:
    """
    Ensures the appliance has a secondary virtual IP alias on the primary network interface.
    This allows routers that enforce different Primary and Secondary DNS IPs (such as Tenda
    and TP-Link) to accept both without falling back to the router's unfiltered IP.
    """
    import sys
    import shutil
    import subprocess
    import re

    if sys.platform != "linux":
        return False

    ip_bin = shutil.which("ip")
    if not ip_bin:
        return False

    try:
        # 1. Determine primary interface from default route
        route_proc = subprocess.run([ip_bin, "route", "show", "default"], capture_output=True, text=True)
        if route_proc.returncode != 0 or not route_proc.stdout:
            return False

        match_dev = re.search(r"dev\s+(\S+)", route_proc.stdout)
        if not match_dev:
            return False
        iface = match_dev.group(1)

        # 2. Get primary IP on this interface
        addr_proc = subprocess.run([ip_bin, "-4", "addr", "show", "dev", iface], capture_output=True, text=True)
        if addr_proc.returncode != 0:
            return False

        match_ip = re.search(r"inet\s+(\d+\.\d+\.\d+\.)(\d+)/(\d+)", addr_proc.stdout)
        if not match_ip:
            return False

        prefix = match_ip.group(1)
        last_octet = int(match_ip.group(2))
        cidr = match_ip.group(3)

        sec_octet = last_octet + 1 if last_octet < 254 else last_octet - 1
        secondary_ip = f"{prefix}{sec_octet}"

        # 3. Check if secondary IP is already assigned
        if f"{secondary_ip}/{cidr}" in addr_proc.stdout:
            return True

        # 4. Add secondary IP alias
        add_cmd = [ip_bin, "addr", "add", f"{secondary_ip}/{cidr}", "dev", iface, "label", f"{iface}:1"]
        res = subprocess.run(add_cmd, capture_output=True)
        return res.returncode == 0
    except Exception as e:
        logger.debug("Appliance secondary virtual IP sync error (non-blocking): %s", e)
        return False

