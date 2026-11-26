package com.resb.agencyonline.network

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.resb.agencyonline.model.TblStaff
import androidx.core.content.edit
import com.resb.agencyonline.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Session manager for handling authentication and user data
 * Uses EncryptedSharedPreferences for secure storage with an in-memory cache
 * to prevent main thread ANRs and hangups (APP_SCOUT_HANG).
 */
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "SessionManager"
        private const val PREF_NAME = "ResbPrefs"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER = "user"
        private const val KEY_COMPANY_CODE = "company_code"
        private const val KEY_LAST_SYNC = "last_sync_timestamp"
        private const val KEY_GENERAL_SETTING = "general_setting"
        private const val DECIMAL = "decimal_places"
        private const val KEY_USER_LOGIN = "user_login"
        private const val MAIL_ID="mail_id"
        private const val BLUETOOTH="bluetooth_printer"
        private const val PRINTER_TYPE = "printer_type" // BLUETOOTH, USB, TCP
        private const val KEY_PAPER_WIDTH = "paper_width" // 58 or 80
        private const val KEY_BASE_URL = "base_url"
        private const val DEFAULT_BASE_URL = "http://72.61.172.248:5030/api/"

        private const val KEY_COMPANY_MASTER_CODE = "company_master_code"
        private const val KEY_MAIN_COMPANY_NAME = "main_company_name"

        private const val KEY_INVENETORY_SETTING = "inventory_setting"

        private const val KEY_ACCOUNT_SETTING = "account_setting"
    }

    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private val memoryCache = ConcurrentHashMap<String, Any>()

    /**
     * Initialize the session manager with application context
     * Must be called from Application onCreate or a splash activity
     */
    init {
        try {
            // Create master key for encryption
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            // Create encrypted shared preferences
            prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fall back to regular shared preferences if encryption fails
            prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }

        try {
            for ((key, value) in prefs.all) {
                if (value != null) {
                    memoryCache[key] = value
                }
            }
        } catch (e: Exception) {
            // Fallback if prefs.all throws
        }
    }


    /**
     * Save authentication token
     */
    fun saveAuthToken(token: String) {
        checkInitialization()
        memoryCache[KEY_AUTH_TOKEN] = token
        prefs.edit { putString(KEY_AUTH_TOKEN, token) }
    }

    fun saveUserLogin(userLogin: Boolean) {
        checkInitialization()
        val userLoginValue = if (userLogin) "true" else "false"
        memoryCache[KEY_USER_LOGIN] = userLoginValue
        prefs.edit { putString(KEY_USER_LOGIN, userLoginValue) }
    }

    fun saveBluetoothPrinter(macAddress: BluetoothDevice) {
        checkInitialization()
        memoryCache[BLUETOOTH] = macAddress.address
        prefs.edit { putString(BLUETOOTH, macAddress.address) }
    }

    fun getBluetoothPrinter(): String? {
        checkInitialization()
        return memoryCache[BLUETOOTH] as? String
    }

    fun clearBluetoothPrinter() {
        checkInitialization()
        memoryCache.remove(BLUETOOTH)
        prefs.edit { remove(BLUETOOTH) }
    }

    fun savePrinterType(type: String) {
        checkInitialization()
        memoryCache[PRINTER_TYPE] = type
        prefs.edit { putString(PRINTER_TYPE, type) }
    }

    fun getPrinterType(): String {
        checkInitialization()
        return (memoryCache[PRINTER_TYPE] as? String) ?: "TCP"
    }

    fun savePaperWidth(width: Int) {
        checkInitialization()
        memoryCache[KEY_PAPER_WIDTH] = width
        prefs.edit { putInt(KEY_PAPER_WIDTH, width) }
    }

    fun getPaperWidth(): Int {
        checkInitialization()
        return (memoryCache[KEY_PAPER_WIDTH] as? Int) ?: 80
    }

    fun getUserLogin(): Boolean {
        checkInitialization()
        val userLogin = memoryCache[KEY_USER_LOGIN] as? String ?: "false"
        return userLogin == "true"
    }

    /**
     * Get authentication token
     */
    fun getAuthToken(): String? {
        checkInitialization()
        return memoryCache[KEY_AUTH_TOKEN] as? String
    }

    /**
     * Save user data
     */
    fun saveUser(user: TblStaff) {
        checkInitialization()
        val userJson = gson.toJson(user)
        memoryCache[KEY_USER] = userJson
        prefs.edit() { putString(KEY_USER, userJson) }
    }

    /**
     * Get user data
     */
    fun getUser(): TblStaff? {
        checkInitialization()
        val userJson = memoryCache[KEY_USER] as? String
        return if (userJson != null) {
            try {
                gson.fromJson(userJson, TblStaff::class.java)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    fun saveEmail(mail:String){
        checkInitialization()
        memoryCache[MAIL_ID] = mail
        prefs.edit { putString(MAIL_ID,mail) }
    }

    fun getEmail(): String {
        checkInitialization()
        return (memoryCache[MAIL_ID] as? String) ?: ""
    }

    fun saveDecimalPlaces(decimalPlaces: Long) {
        checkInitialization()
        memoryCache[DECIMAL] = decimalPlaces
        prefs.edit { putLong(DECIMAL, decimalPlaces) }
    }

    fun getDecimalPlaces(): Long {
        checkInitialization()
        return (memoryCache[DECIMAL] as? Long) ?: 2L
    }

    fun saveGeneralSetting(setting: GeneralSettings) {
        checkInitialization()
        val settingJson = gson.toJson(setting)
        memoryCache[KEY_GENERAL_SETTING] = settingJson
        prefs.edit { putString(KEY_GENERAL_SETTING, settingJson) }
    }

    fun getGeneralSetting(): GeneralSettings? {
        checkInitialization()
        val settingJson = memoryCache[KEY_GENERAL_SETTING] as? String
        return if (settingJson != null) {
            try {
                gson.fromJson(settingJson, GeneralSettings::class.java)
            } catch (e: Exception) {
                null
            }
        } else
            null
    }

    fun saveRestaurantProfile(profile: RestaurantProfile) {
        checkInitialization()
        val profileJson = gson.toJson(profile)
        memoryCache["restaurant_profile"] = profileJson
        prefs.edit { putString("restaurant_profile", profileJson) }
    }

    fun getRestaurantProfile(): RestaurantProfile? {
        checkInitialization()
        val profileJson = memoryCache["restaurant_profile"] as? String
        return if (profileJson != null) {
            try {
                gson.fromJson(profileJson, RestaurantProfile::class.java)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    /**
     * Save company code
     */
    fun saveCompanyCode(companyCode: String) {
        checkInitialization()
        memoryCache[KEY_COMPANY_CODE] = companyCode
        prefs.edit { putString(KEY_COMPANY_CODE, companyCode) }
    }

    /**
     * Get company code
     */
    fun getCompanyCode(): String? {
        checkInitialization()
        return memoryCache[KEY_COMPANY_CODE] as? String
    }

    /**
     * Save subscription end date
     */
    fun saveSubscriptionEndDate(endDate: String) {
        checkInitialization()
        memoryCache["subscription_end_date"] = endDate
        prefs.edit { putString("subscription_end_date", endDate) }
    }

    /**
     * Get subscription end date
     */
    fun getSubscriptionEndDate(): String? {
        checkInitialization()
        return memoryCache["subscription_end_date"] as? String
    }

    /**
     * Save last notification date
     */
    fun saveLastNotificationDate(date: String) {
        checkInitialization()
        memoryCache["last_notification_date"] = date
        prefs.edit { putString("last_notification_date", date) }
    }

    /**
     * Get last notification date
     */
    fun getLastNotificationDate(): String? {
        checkInitialization()
        return memoryCache["last_notification_date"] as? String
    }

    /**
     * Save base URL
     */
    fun saveBaseUrl(url: String) {
        checkInitialization()
        memoryCache[KEY_BASE_URL] = url
        prefs.edit { putString(KEY_BASE_URL, url) }
    }

    /**
     * Get base URL
     */
    fun getBaseUrl(): String {
        checkInitialization()
        return (memoryCache[KEY_BASE_URL] as? String) ?: DEFAULT_BASE_URL
    }

    /**
     * Save company master code (for branch switching)
     */
    fun saveCompanyMasterCode(code: String) {
        checkInitialization()
        memoryCache[KEY_COMPANY_MASTER_CODE] = code
        prefs.edit { putString(KEY_COMPANY_MASTER_CODE, code) }
    }

    /**
     * Get company master code
     */
    fun getCompanyMasterCode(): String? {
        checkInitialization()
        return memoryCache[KEY_COMPANY_MASTER_CODE] as? String
    }

    /**
     * Save main company name (for branch switching)
     */
    fun saveMainCompanyName(name: String) {
        checkInitialization()
        memoryCache[KEY_MAIN_COMPANY_NAME] = name
        prefs.edit { putString(KEY_MAIN_COMPANY_NAME, name) }
    }

    /**
     * Get main company name
     */
    fun getMainCompanyName(): String? {
        checkInitialization()
        return memoryCache[KEY_MAIN_COMPANY_NAME] as? String
    }

    /**
     * Clear all session data (for logout)
     */
    fun clearSession() {
        checkInitialization()
        memoryCache.clear()
        prefs.edit { clear() }
    }

    /**
     * Update last sync timestamp
     */
    fun updateLastSyncTimestamp() {
        checkInitialization()
        val time = System.currentTimeMillis()
        memoryCache[KEY_LAST_SYNC] = time
        prefs.edit { putLong(KEY_LAST_SYNC, time) }
    }

    /**
     * Get last sync timestamp
     */
    fun getLastSyncTimestamp(): Long {
        checkInitialization()
        return (memoryCache[KEY_LAST_SYNC] as? Long) ?: 0L
    }

    /**
     * Check if user is logged in
     */
    fun isLoggedIn(): Boolean {
        checkInitialization()
        return getAuthToken() != null && getUser() != null
    }

    /**
     * Check if session manager is initialized
     */
    private fun checkInitialization() {
        if (!::prefs.isInitialized) {
            throw IllegalStateException("SessionManager not initialized. Call init() first.")
        }
    }

    /**
     * Save Inventory Setting
     */

    fun saveInventorySetting(setting: InventorySettings) {
        checkInitialization()
        val settingJson = gson.toJson(setting)
        memoryCache[KEY_INVENETORY_SETTING] = settingJson
        prefs.edit { putString(KEY_INVENETORY_SETTING, settingJson) }
    }

    /**
     * Get Inventory Setting
     */

    fun getInventorySetting(): InventorySettings? {
        checkInitialization()
        val settingJson = memoryCache[KEY_INVENETORY_SETTING] as? String
        return if (settingJson != null) {
            try {
                gson.fromJson(settingJson, InventorySettings::class.java)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
}
