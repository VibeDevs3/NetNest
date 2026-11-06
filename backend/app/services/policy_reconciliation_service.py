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
    ]
}

# Authoritative domain bundles for specific popular child services (ADR-019)
SERVICE_DOMAINS: Dict[str, List[str]] = {
    "youtube": [
        "youtube.com", "youtu.be", "ytimg.com", "googlevideo.com", "youtubei.googleapis.com"
    ],
    "tiktok": [
        "tiktok.com", "tiktokv.com", "tiktokcdn.com", "byteoversea.com", "musical.ly", "ibytedtos.com"
    ],
    "instagram": [
        "instagram.com", "cdninstagram.com", "igcdn.com"
    ],
    "facebook": [
        "facebook.com", "fbcdn.net", "messenger.com", "fbsbx.com"
    ],
    "roblox": [
        "roblox.com", "rbxcdn.com", "roblox.cn"
    ],
    "discord": [
        "discord.com", "discordapp.com", "discord.gg", "discordapp.net"
    ]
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
from app.services.schedule_evaluator import is_policy_active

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

        # Evaluate if policy is active by schedule window (Layer 3)
        if not is_policy_active(db, active_policy.id, eval_time):
            continue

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

        # Safety shields compilation for active policy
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

    # 2. General/Global policy rules (e.g. unassigned policies, network-wide default protection)
    # Child-specific and device-override policies are strictly excluded to maintain client isolation.
    if assigned_policy_ids:
        active_policies = db.query(Policy).filter(
            Policy.enabled == True,
            ~Policy.id.in_(assigned_policy_ids)
        ).all()
    else:
        active_policies = db.query(Policy).filter(Policy.enabled == True).all()

    for policy in active_policies:
        if not is_policy_active(db, policy.id, eval_time):
            continue

        for rule in policy.rules:
            if not rule.enabled:
                continue

            action_is_allow = rule.action.strip().upper() == "ALLOW"
            prefix = "@@||" if action_is_allow else "||"

            rule_type = rule.type.strip().upper()
            if rule_type == "DOMAIN":
                clean_target = rule.target.strip().lstrip("*.").strip()
                if clean_target:
                    # Global rule (no client modifier)
                    rule_str = f"{prefix}{clean_target}^"
                    add_rule(rule_str, action_is_allow)

            elif rule_type == "CATEGORY":
                category_key = rule.target.strip().lower()
                for cat_domain in CATEGORY_DOMAINS.get(category_key, []):
                    rule_str = f"{prefix}{cat_domain}^"
                    add_rule(rule_str, action_is_allow)

            elif rule_type == "SERVICE":
                service_key = rule.target.strip().lower()
                for svc_domain in SERVICE_DOMAINS.get(service_key, []):
                    rule_str = f"{prefix}{svc_domain}^"
                    add_rule(rule_str, action_is_allow)

        # Safety shields compilation for global policy
        if policy.safe_search_enabled:
            for s_domain, s_rewrite in SAFE_SEARCH_REWRITES.items():
                rule_str = f"||{s_domain}^$dnsrewrite={s_rewrite}"
                add_rule(rule_str, is_allow=False)

        if policy.safe_browsing_enabled:
            for sb_domain in SAFE_BROWSING_DOMAINS:
                rule_str = f"||{sb_domain}^"
                add_rule(rule_str, is_allow=False)

        if policy.parental_control_enabled:
            for adult_domain in CATEGORY_DOMAINS.get("adult", []):
                rule_str = f"||{adult_domain}^"
                add_rule(rule_str, is_allow=False)

    # AdGuard convention: exceptions/allowlist first, then blocklist
    return allow_rules + block_rules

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
    else:
        logger.debug("AdGuard not configured, skipping remote rules push. Compiled %d rules.", len(compiled_rules))

    return compiled_rules
