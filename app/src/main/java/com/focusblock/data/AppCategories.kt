package com.focusblock.data

import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * The category overlays from the Block screen. Each one is just a curated
 * package/domain set on top of the user's own blocklist, so blocking stays
 * fully local and predictable.
 */
object AppCategories {

    val SOCIAL_PACKAGES = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.linkedin.android",
        "com.pinterest",
        "com.tumblr",
        "com.discord",
        "org.telegram.messenger",
        "com.google.android.youtube",
        "com.bereal.alive",
        "com.threads",
    )

    val GAMBLING_PACKAGES = setOf(
        "com.bet365.bet365",
        "com.dream11.fantasy.cricket.football.match",
        "com.mpl.ludo",
        "com.gameskraft.rummycircle",
        "com.teenpatti.gold",
        "com.betfair.app",
        "com.onexbet.app",
    )

    val SOCIAL_DOMAINS = setOf(
        "instagram.com",
        "facebook.com",
        "fb.com",
        "x.com",
        "twitter.com",
        "tiktok.com",
        "snapchat.com",
        "reddit.com",
        "linkedin.com",
        "pinterest.com",
        "tumblr.com",
        "threads.net",
        "discord.com",
        "telegram.org",
        "bereal.com",
    )

    val GAMBLING_DOMAINS = setOf(
        "bet365.com",
        "dream11.com",
        "mpl.live",
        "rummycircle.com",
        "1xbet.com",
        "betfair.com",
        "pokerstars.com",
        "888casino.com",
        "stake.com",
        "betway.com",
        "dafabet.com",
        "parimatch.com",
        "betting.com",
        "casino.com",
    )

    val GAMING_DOMAINS = setOf(
        "steampowered.com",
        "epicgames.com",
        "twitch.tv",
        "roblox.com",
        "minecraft.net",
        "ea.com",
        "ubisoft.com",
        "riotgames.com",
        "garena.com",
        "battle.net",
        "playstation.com",
        "xbox.com",
    )

    /**
     * Installed apps that Android itself labels as games (ApplicationInfo
     * .category == CATEGORY_GAME), so the Gaming toggle covers whatever the
     * user actually has instead of a hardcoded list.
     */
    fun installedGamePackages(context: Context): Set<String> = runCatching {
        context.packageManager.getInstalledApplications(0)
            .asSequence()
            .filter { it.category == ApplicationInfo.CATEGORY_GAME }
            .map { it.packageName }
            .toSet()
    }.getOrDefault(emptySet())

    /**
     * Returns all package names currently blocked by the user's custom list
     * plus any active category toggles (social, gambling, gaming).
     */
    fun effectiveBlockedPackages(context: Context, state: BlockState): Set<String> = buildSet {
        addAll(state.blockedApps)
        if (state.blockSocial) addAll(SOCIAL_PACKAGES)
        if (state.blockGambling) addAll(GAMBLING_PACKAGES)
        if (state.blockGaming) addAll(installedGamePackages(context))
    }

    fun classifyPackage(context: Context, state: BlockState, pkg: String): BlockReason {
        if (pkg in state.blockedApps) return BlockReason.APP
        if (state.blockSocial && pkg in SOCIAL_PACKAGES) return BlockReason.SOCIAL
        if (state.blockGambling && pkg in GAMBLING_PACKAGES) return BlockReason.GAMBLING
        if (state.blockGaming && pkg in installedGamePackages(context)) return BlockReason.GAMING
        return BlockReason.APP
    }
}
