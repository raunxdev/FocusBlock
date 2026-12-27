package com.focusblock.data

import android.content.Context

private fun loadDomainAsset(context: Context, assetName: String): Set<String> = runCatching {
    context.assets.open(assetName).bufferedReader().useLines { lines ->
        lines.map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('.') }
            .filter { !it.contains(' ') }
            .toSet()
    }
}.getOrDefault(emptySet())

/** Bundled adult domain list, read once from assets and cached for the process. */
object AdultDomains {
    @Volatile
    private var cache: Set<String>? = null

    fun get(context: Context): Set<String> =
        cache ?: loadDomainAsset(context, "adult_domains.txt").also { cache = it }
}

/** Bundled ad & tracker domain list, read once from assets and cached for the process. */
object AdDomains {
    @Volatile
    private var cache: Set<String>? = null

    fun get(context: Context): Set<String> =
        cache ?: loadDomainAsset(context, "ad_domains.txt").also { cache = it }
}

/** Bundled analytics/telemetry tracker list, read once from assets and cached for the process. */
object TrackerDomains {
    @Volatile
    private var cache: Set<String>? = null

    fun get(context: Context): Set<String> =
        cache ?: loadDomainAsset(context, "tracker_domains.txt").also { cache = it }
}

enum class BlockReason {
    NONE,
    ADULT,
    SOCIAL,
    GAMING,
    GAMBLING,
    CUSTOM_SITE,
    KEYWORD,
    APP,
    STRICT_LOCKOUT,
}

/**
 * Snapshot of the rules the services need on the hot path, so a packet or an
 * accessibility event never has to wait on DataStore.
 */
data class FilterRules(
    val enabled: Boolean,
    val domains: Set<String>,
    val adDomains: Set<String> = emptySet(),
    val trackerDomains: Set<String> = emptySet(),
    val keywords: Set<String>,
    val adultDomains: Set<String> = emptySet(),
    val adultStems: Set<String> = emptySet(),
    val socialDomains: Set<String> = emptySet(),
    val gamingDomains: Set<String> = emptySet(),
    val gamblingDomains: Set<String> = emptySet(),
    val aggressiveAdHosts: Boolean = false,
) {
    private fun matchesDomainSet(host: String, set: Set<String>): Boolean {
        if (set.isEmpty()) return false
        var candidate = host
        while (true) {
            if (candidate in set) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    private fun isAggressiveAdSubdomain(host: String): Boolean {
        if (!aggressiveAdHosts) return false
        val firstLabel = host.substringBefore('.')
        if (firstLabel in AGGRESSIVE_AD_LABELS && host.contains('.')) return true
        return AGGRESSIVE_AD_PREFIXES.any { host.startsWith(it) }
    }

    fun isTrackerBlocked(host: String): Boolean =
        enabled && host.isNotEmpty() && matchesDomainSet(host, trackerDomains)

    fun isAdBlocked(host: String): Boolean =
        enabled && host.isNotEmpty() && (matchesDomainSet(host, adDomains) || isAggressiveAdSubdomain(host))

    fun isBlocked(host: String): Boolean {
        if (!enabled || host.isEmpty()) return false
        if (matchesDomainSet(host, domains) ||
            matchesDomainSet(host, adDomains) ||
            matchesDomainSet(host, trackerDomains) ||
            isAggressiveAdSubdomain(host)
        ) return true
        for (keyword in keywords) {
            if (keyword.isNotEmpty() && host.contains(keyword)) return true
        }
        return false
    }

    /**
     * Checks a browser URL bar or search query string against blocked domains
     * and keywords (used by the Accessibility Service).
     */
    fun isBlockedUrlOrQuery(rawText: String): Boolean =
        classifyUrlOrQuery(rawText) != BlockReason.NONE

    fun classifyUrlOrQuery(rawText: String): BlockReason {
        if (!enabled) return BlockReason.NONE
        val text = rawText.trim().lowercase()
        if (text.isEmpty()) return BlockReason.NONE

        val host = BlockStore.normalizeDomain(text)
        if (host != null) {
            val hostReason = classifyHost(host)
            if (hostReason != BlockReason.NONE) return hostReason
        }

        for (stem in adultStems) {
            if (stem.isNotEmpty() && text.contains(stem)) return BlockReason.ADULT
        }
        for (keyword in keywords) {
            if (keyword.isNotEmpty() && text.contains(keyword)) return BlockReason.KEYWORD
        }
        if (text.contains('.') || text.contains('/')) {
            val tokens = text.split(' ', '/', '?', '&', '=', '#', ':')
            for (token in tokens) {
                val cleaned = token.removePrefix("www.")
                if (cleaned.contains('.')) {
                    val tokenReason = classifyHost(cleaned)
                    if (tokenReason != BlockReason.NONE) return tokenReason
                }
            }
        }
        return BlockReason.NONE
    }

    private fun classifyHost(host: String): BlockReason {
        if (matchesDomainSet(host, adultDomains)) return BlockReason.ADULT
        if (matchesDomainSet(host, socialDomains)) return BlockReason.SOCIAL
        if (matchesDomainSet(host, gamblingDomains)) return BlockReason.GAMBLING
        if (matchesDomainSet(host, gamingDomains)) return BlockReason.GAMING
        if (isBlocked(host)) return BlockReason.CUSTOM_SITE
        return BlockReason.NONE
    }

    companion object {
        val NONE = FilterRules(enabled = false, domains = emptySet(), keywords = emptySet())

        val DOH_BOOTSTRAP_DOMAINS = setOf(
            "dns.google",
            "dns.google.com",
            "cloudflare-dns.com",
            "mozilla.cloudflare-dns.com",
            "dns.quad9.net",
            "doh.opendns.com",
            "dns.adguard.com",
            "dns.adguard-dns.com",
            "dns.nextdns.io",
        )

        /**
         * Short unmistakable adult brand/content stems (< 6 chars) that aren't
         * covered by the automatic 6+ char stem extraction from adult_domains.txt.
         */
        private val SHORT_ADULT_STEMS = setOf(
            "porn",
            "xnxx",
            "nsfw",
            "erome",
            "javhd",
            "txxx",
            "vjav",
            "cam4",
            "milf",
        )

        /**
         * Normal English words (6+ chars) that happen to appear as standalone
         * adult domain names, so we only block their exact domain, not substrings.
         */
        private val AMBIGUOUS_STEMS = setOf(
            "babes",
            "blacked",
            "deeper",
            "mofos",
            "tushy",
            "vixen",
            "hegre",
            "hitomi",
            "lovense",
        )

        private fun adultStems(domains: Set<String>): Set<String> = buildSet {
            addAll(SHORT_ADULT_STEMS)
            for (domain in domains) {
                val label = domain.substringBefore('.')
                if (label.length >= 6 && label !in AMBIGUOUS_STEMS) {
                    add(label)
                }
            }
        }

        private val AGGRESSIVE_AD_LABELS = setOf(
            "ad", "ads", "adserver", "adservice", "adsystem", "adnxs", "adtech",
            "pop", "pops", "popup", "popunder", "popads",
            "clk", "click", "clicks", "trk", "track", "tracker", "telemetry",
            "redir", "redirect", "redirects", "banner", "banners", "promo",
        )

        private val AGGRESSIVE_AD_PREFIXES = listOf(
            "ads.", "adserver.", "adservice.", "pop.", "popup.", "popunder.",
            "click.", "clk.", "trk.", "redir.", "redirect.", "banners.",
        )

        val POPUP_REDIRECT_DOMAINS = setOf(
            "popads.net", "popcash.net", "propellerads.com", "adsterra.com",
            "exoclick.com", "juicyads.com", "trafficjunky.net", "hilltopads.net",
            "clickadu.com", "monetag.com", "onclickalgo.com", "onclickads.net",
            "realsrv.com", "tsyndicate.com", "acscdn.com", "alwingulla.com",
            "admaven.com", "adcash.com", "galaksion.com", "evadav.com",
            "richpush.co", "pushnami.com", "zeroredirect.com", "clksite.com",
            "go2cloud.org", "voluumtrk.com", "binom.org", "shorte.st",
            "adf.ly", "ouo.io", "linkvertise.com", "shrinkme.io",
            "mgid.com", "taboola.com", "outbrain.com", "revcontent.com",
            "adskeeper.co.uk", "adtelligent.com", "a-ads.com", "trafficstars.com",
            "ero-advertising.com", "plugrush.com", "pushub.net", "notifpush.com",
            "betteradsystem.com", "highperformanceformat.com", "topcreativeformat.com",
            "profitablegatecpm.com", "effectivegatecpm.com", "pemsrv.com",
            "magsrv.com", "twinrdsrv.com", "synergisticad.com", "reklamstore.com",
            "dolohen.com", "whourq.com", "ouphouch.com", "auredo.com",
        )

        fun forState(
            context: Context,
            state: BlockState,
            enabled: Boolean,
            includeDohDomains: Boolean = false,
            includeAdDomains: Boolean = false,
        ): FilterRules {
            val adultDomains = if (state.adultBlockEnabled) AdultDomains.get(context) else emptySet()
            val adultStemsSet = if (state.adultBlockEnabled) adultStems(adultDomains) else emptySet()
            val socialSet = if (state.blockSocial) AppCategories.SOCIAL_DOMAINS else emptySet()
            val gamblingSet = if (state.blockGambling) AppCategories.GAMBLING_DOMAINS else emptySet()
            val gamingSet = if (state.blockGaming) AppCategories.GAMING_DOMAINS else emptySet()
            val trackerDomains = if (includeAdDomains && state.adBlockEnabled && state.blockStrictTrackers) {
                TrackerDomains.get(context)
            } else emptySet()
            val adDomains = if (includeAdDomains && state.adBlockEnabled) {
                buildSet {
                    addAll(AdDomains.get(context))
                    if (state.blockPopupsRedirects) addAll(POPUP_REDIRECT_DOMAINS)
                    removeAll(trackerDomains)
                }
            } else emptySet()
            val domains = buildSet {
                addAll(state.customDomains)
                addAll(adultDomains)
                addAll(socialSet)
                addAll(gamblingSet)
                addAll(gamingSet)
                if (includeDohDomains && enabled) addAll(DOH_BOOTSTRAP_DOMAINS)
            }
            val keywords = buildSet {
                addAll(state.keywords)
                addAll(adultStemsSet)
            }
            return FilterRules(
                enabled = enabled,
                domains = domains,
                adDomains = adDomains,
                trackerDomains = trackerDomains,
                keywords = keywords,
                adultDomains = adultDomains,
                adultStems = adultStemsSet,
                socialDomains = socialSet,
                gamingDomains = gamingSet,
                gamblingDomains = gamblingSet,
                aggressiveAdHosts = includeAdDomains && state.adBlockEnabled && state.blockAggressiveAdHosts,
            )
        }
    }
}
