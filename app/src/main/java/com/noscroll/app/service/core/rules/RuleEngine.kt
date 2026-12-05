package com.noscroll.app.service.core.rules

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStreamReader

/**
 * Gelişmiş Kural Motoru (Rule Engine):
 * View ID'leri, anahtar kelimeleri ve veto kalıplarını rules_config.json dosyasından
 * bellek-içi (in-memory) önbelleğe yükler; okuma hatasında statik fallback garantisi verir.
 */
object RuleEngine {

    private const val TAG = "RuleEngine"
    private const val CONFIG_FILE_NAME = "rules_config.json"

    data class YouTubeRules(
        val packageName: String = "com.google.android.youtube",
        val shortsTabIdentifiers: List<String> = listOf("shorts", "kısa video", "kısa videolar"),
        val homeButtonIdentifiers: List<String> = listOf("ana sayfa", "home", "giriş"),
        val backButtonIdentifiers: List<String> = listOf("geri", "back", "navigate up", "yukarı git"),
        val reelContainerPatterns: List<String> = listOf(
            "reel_player", "reel_watch_fragment", "reel_watch_player", "reel_recycler",
            "reel_video_view", "reel_root", "reel_page", "reel_item", "reel_viewer",
            "reel_view", "reel_body", "reel_app_bar", "reel_controls", "reel_meta_data",
            "reel_player_overlay", "reel_player_page_item", "reel_swipe_layout", "reel_pager",
            "shorts_container", "shorts_player", "shorts_reel_recycler", "shorts_surface_view",
            "shorts_video_player", "shorts_overlay", "shorts_player_overlay",
            "shorts_player_view", "shorts_view", "reel_overlay", "reel_channel_title",
            "reel_sound_by_artist", "reel_pivot_button", "reel_like_button",
            "reel_dislike_button", "reel_comment_button", "reel_remix_button", "reel_share_button"
        ),
        val normalWatchViewPatterns: List<String> = listOf(
            "watch_player", "watch_panel", "watch_next_fragment",
            "watch_below_the_player", "movie_player", "watch_swipey_layout",
            "watch_outer_layout", "video_player_screen", "next_gen_watch_layout"
        )
    )

    data class InstagramRules(
        val packageName: String = "com.instagram.android",
        val reelsTabIdentifiers: List<String> = listOf("reels", "makaralar"),
        val homeTabIdentifiers: List<String> = listOf("ana sayfa", "home", "akış", "feed"),
        val containerPatterns: List<String> = listOf(
            "clips_viewer", "clips_video_container", "clips_swipe_refresh_layout",
            "clips_viewer_view_pager", "clips_item_container", "clips_viewer_container"
        ),
        val storyVetoPatterns: List<String> = listOf(
            "reel_viewer", "story_viewer", "story_progress", "stories_viewer",
            "reel_tray", "stories", "story_item", "reel_item",
            "story_reply", "message_composer"
        ),
        val storyTextVetoIdentifiers: List<String> = listOf(
            "mesaj gönder", "send message", "hikayeye yanıt", "reply to story",
            "hikayesi", "'s story", "hikaye paylaş"
        ),
        val metadataIdentifiers: List<String> = listOf(
            "reels'i remixle", "remix this reel", "reels videosu", "reels player"
        ),
        val backButtonIdentifiers: List<String> = listOf("geri", "back", "kapat", "close")
    )

    data class BrowserRules(
        val browserPackages: Set<String> = setOf(
            "com.android.chrome", "com.brave.browser", "com.sec.android.app.sbrowser",
            "org.mozilla.firefox", "com.opera.browser", "com.opera.mini.native",
            "com.mi.globalbrowser", "com.microsoft.emmx", "com.vivaldi.browser"
        ),
        val urlBarPatterns: List<String> = listOf(
            "url_bar", "location_bar", "address_bar", "search_box", "omnibox", "url", "location"
        ),
        val domainKeywords: List<String> = listOf("instagram.com", "youtube.com", "youtu.be"),
        val reelsIndicators: List<String> = listOf(
            "reels videosu", "reels video", "watch reels", "reels • instagram",
            "instagram • reels", "reels izle", "reels player", "instagram reels", "makaralar videosu"
        ),
        val shortsIndicators: List<String> = listOf(
            "shorts - youtube", "shorts • youtube"
        )
    )

    data class TikTokRules(
        val packageNames: Set<String> = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill"
        ),
        val containerPatterns: List<String> = listOf(
            "viewpager", "feed_view_pager", "player_view", "video_view",
            "main_fragment_view_pager", "vertical_view_pager", "scroll_switch_view"
        ),
        val tabIdentifiers: List<String> = listOf(
            "akış", "feed", "for you", "sizin için", "takip edilenler", "following"
        ),
        val closeButtonIdentifiers: List<String> = listOf("kapat", "close", "geri", "back")
    )

    val DEFAULT_YOUTUBE_RULES = YouTubeRules()
    val DEFAULT_INSTAGRAM_RULES = InstagramRules()
    val DEFAULT_BROWSER_RULES = BrowserRules()
    val DEFAULT_TIKTOK_RULES = TikTokRules()

    @Volatile
    private var youTubeRules: YouTubeRules = DEFAULT_YOUTUBE_RULES

    @Volatile
    private var instagramRules: InstagramRules = DEFAULT_INSTAGRAM_RULES

    @Volatile
    private var browserRules: BrowserRules = DEFAULT_BROWSER_RULES

    @Volatile
    private var tikTokRules: TikTokRules = DEFAULT_TIKTOK_RULES

    @Volatile
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            try {
                val jsonString = context.assets.open(CONFIG_FILE_NAME).use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).readText()
                }
                parseFromJson(jsonString)
                isInitialized = true
                Log.i(TAG, "RuleEngine başarıyla yüklendi.")
            } catch (e: Exception) {
                Log.e(TAG, "Kurallar yüklenirken hata oluştu, varsayılan kurallar kullanılacak.", e)
                resetToDefaults()
                isInitialized = true
            }
        }
    }

    /**
     * Saf JSON ayrıştırma metodu (JUnit birim testleri için doğrudan çağrılabilir).
     */
    internal fun parseFromJson(jsonString: String) {
        val rootJson = JSONObject(jsonString)

        if (rootJson.has("youtube")) {
            val yt = rootJson.getJSONObject("youtube")
            val shortsTabs = jsonArrayToList(yt.optJSONArray("shorts_tab_identifiers"))
            val homeButtons = jsonArrayToList(yt.optJSONArray("home_button_identifiers"))
            val backButtons = jsonArrayToList(yt.optJSONArray("back_button_identifiers"))
            val containers = jsonArrayToList(yt.optJSONArray("reel_container_patterns"))
            val normalWatches = jsonArrayToList(yt.optJSONArray("normal_watch_view_patterns"))

            youTubeRules = YouTubeRules(
                packageName = yt.optString("package_name", DEFAULT_YOUTUBE_RULES.packageName),
                shortsTabIdentifiers = shortsTabs.ifEmpty { DEFAULT_YOUTUBE_RULES.shortsTabIdentifiers },
                homeButtonIdentifiers = homeButtons.ifEmpty { DEFAULT_YOUTUBE_RULES.homeButtonIdentifiers },
                backButtonIdentifiers = backButtons.ifEmpty { DEFAULT_YOUTUBE_RULES.backButtonIdentifiers },
                reelContainerPatterns = containers.ifEmpty { DEFAULT_YOUTUBE_RULES.reelContainerPatterns },
                normalWatchViewPatterns = normalWatches.ifEmpty { DEFAULT_YOUTUBE_RULES.normalWatchViewPatterns },
            )
        }

        if (rootJson.has("instagram")) {
            val ig = rootJson.getJSONObject("instagram")
            val reelsTabs = jsonArrayToList(ig.optJSONArray("reels_tab_identifiers"))
            val homeTabs = jsonArrayToList(ig.optJSONArray("home_tab_identifiers"))
            val containers = jsonArrayToList(ig.optJSONArray("container_patterns"))
            val storyVeto = jsonArrayToList(ig.optJSONArray("story_veto_patterns"))
            val storyTextVeto = jsonArrayToList(ig.optJSONArray("story_text_veto_identifiers"))
            val metadata = jsonArrayToList(ig.optJSONArray("metadata_identifiers"))
            val backButtons = jsonArrayToList(ig.optJSONArray("back_button_identifiers"))

            instagramRules = InstagramRules(
                packageName = ig.optString("package_name", DEFAULT_INSTAGRAM_RULES.packageName),
                reelsTabIdentifiers = reelsTabs.ifEmpty { DEFAULT_INSTAGRAM_RULES.reelsTabIdentifiers },
                homeTabIdentifiers = homeTabs.ifEmpty { DEFAULT_INSTAGRAM_RULES.homeTabIdentifiers },
                containerPatterns = containers.ifEmpty { DEFAULT_INSTAGRAM_RULES.containerPatterns },
                storyVetoPatterns = storyVeto.ifEmpty { DEFAULT_INSTAGRAM_RULES.storyVetoPatterns },
                storyTextVetoIdentifiers = storyTextVeto.ifEmpty { DEFAULT_INSTAGRAM_RULES.storyTextVetoIdentifiers },
                metadataIdentifiers = metadata.ifEmpty { DEFAULT_INSTAGRAM_RULES.metadataIdentifiers },
                backButtonIdentifiers = backButtons.ifEmpty { DEFAULT_INSTAGRAM_RULES.backButtonIdentifiers },
            )
        }

        if (rootJson.has("browser")) {
            val br = rootJson.getJSONObject("browser")
            val browserPkgs = jsonArrayToList(br.optJSONArray("browser_packages")).toSet()
            val urlBars = jsonArrayToList(br.optJSONArray("url_bar_patterns"))
            val domains = jsonArrayToList(br.optJSONArray("domain_keywords"))
            val reelsInd = jsonArrayToList(br.optJSONArray("reels_indicators"))
            val shortsInd = jsonArrayToList(br.optJSONArray("shorts_indicators"))

            browserRules = BrowserRules(
                browserPackages = browserPkgs.ifEmpty { DEFAULT_BROWSER_RULES.browserPackages },
                urlBarPatterns = urlBars.ifEmpty { DEFAULT_BROWSER_RULES.urlBarPatterns },
                domainKeywords = domains.ifEmpty { DEFAULT_BROWSER_RULES.domainKeywords },
                reelsIndicators = reelsInd.ifEmpty { DEFAULT_BROWSER_RULES.reelsIndicators },
                shortsIndicators = shortsInd.ifEmpty { DEFAULT_BROWSER_RULES.shortsIndicators },
            )
        }

        if (rootJson.has("tiktok")) {
            val tt = rootJson.getJSONObject("tiktok")
            val ttPkgs = jsonArrayToList(tt.optJSONArray("package_names")).toSet()
            val containers = jsonArrayToList(tt.optJSONArray("container_patterns"))
            val tabs = jsonArrayToList(tt.optJSONArray("tab_identifiers"))
            val closeButtons = jsonArrayToList(tt.optJSONArray("close_button_identifiers"))

            tikTokRules = TikTokRules(
                packageNames = ttPkgs.ifEmpty { DEFAULT_TIKTOK_RULES.packageNames },
                containerPatterns = containers.ifEmpty { DEFAULT_TIKTOK_RULES.containerPatterns },
                tabIdentifiers = tabs.ifEmpty { DEFAULT_TIKTOK_RULES.tabIdentifiers },
                closeButtonIdentifiers = closeButtons.ifEmpty { DEFAULT_TIKTOK_RULES.closeButtonIdentifiers },
            )
        }
    }

    internal fun resetToDefaults() {
        youTubeRules = DEFAULT_YOUTUBE_RULES
        instagramRules = DEFAULT_INSTAGRAM_RULES
        browserRules = DEFAULT_BROWSER_RULES
        tikTokRules = DEFAULT_TIKTOK_RULES
        isInitialized = false
    }

    private fun jsonArrayToList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = ArrayList<String>(array.length())
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }

    fun getYouTubeRules(): YouTubeRules =
        youTubeRules.takeIf { it.reelContainerPatterns.isNotEmpty() } ?: DEFAULT_YOUTUBE_RULES

    fun getInstagramRules(): InstagramRules =
        instagramRules.takeIf { it.containerPatterns.isNotEmpty() } ?: DEFAULT_INSTAGRAM_RULES

    fun getBrowserRules(): BrowserRules =
        browserRules.takeIf { it.browserPackages.isNotEmpty() } ?: DEFAULT_BROWSER_RULES

    fun getTikTokRules(): TikTokRules =
        tikTokRules.takeIf { it.packageNames.isNotEmpty() } ?: DEFAULT_TIKTOK_RULES
}
