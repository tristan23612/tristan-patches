package app.reseam.dcinside.floatingButton.banList

import app.reseam.runtime.TextValue
import app.reseam.runtime.ToggleValue

/** Runtime settings supplied by the BanList patch's app-entry hook. */
internal object BanListSettings {
    private const val BUNDLE = "tristan-patches"

    @Volatile private var enableBanListIdentifierSearch: ToggleValue? = null
    @Volatile private var enableBanListIngest: ToggleValue? = null
    @Volatile private var banListApiUrl: TextValue? = null
    @Volatile private var banListApiKey: TextValue? = null
    @Volatile private var galleriesJson: TextValue? = null
    @Volatile private var dcinsideUserId: TextValue? = null
    @Volatile private var dcinsidePassword: TextValue? = null

    val banListIdentifierSearchEnabled: Boolean
        get() = enableBanListIdentifierSearch?.value == true

    val banListIngestEnabled: Boolean
        get() = enableBanListIngest?.value == true

    val hasAnyEnabledAction: Boolean
        get() = banListIdentifierSearchEnabled || banListIngestEnabled

    var banListApiUrlValue: String
        get() = banListApiUrl?.value.orEmpty()
        set(value) { banListApiUrl?.value = value }

    var banListApiKeyValue: String
        get() = banListApiKey?.value.orEmpty()
        set(value) { banListApiKey?.value = value }

    var galleriesJsonValue: String
        get() = galleriesJson?.value.orEmpty()
        set(value) { galleriesJson?.value = value }

    var dcinsideUserIdValue: String
        get() = dcinsideUserId?.value.orEmpty()
        set(value) { dcinsideUserId?.value = value }

    var dcinsidePasswordValue: String
        get() = dcinsidePassword?.value.orEmpty()
        set(value) { dcinsidePassword?.value = value }

    fun enableBanListIdentifierSearch(key: String, defaultValue: Boolean) {
        enableBanListIdentifierSearch = ToggleValue(BUNDLE, key, defaultValue)
    }
    fun enableBanListIngest(key: String, defaultValue: Boolean) {
        enableBanListIngest = ToggleValue(BUNDLE, key, defaultValue)
    }
    fun banListApiUrl(key: String, defaultValue: String) {
        banListApiUrl = TextValue(BUNDLE, key, defaultValue)
    }
    fun banListApiKey(key: String, defaultValue: String) {
        banListApiKey = TextValue(BUNDLE, key, defaultValue)
    }
    fun galleriesJson(key: String, defaultValue: String) {
        galleriesJson = TextValue(BUNDLE, key, defaultValue)
    }
    fun dcinsideUserId(key: String, defaultValue: String) {
        dcinsideUserId = TextValue(BUNDLE, key, defaultValue)
    }
    fun dcinsidePassword(key: String, defaultValue: String) {
        dcinsidePassword = TextValue(BUNDLE, key, defaultValue)
    }
}
