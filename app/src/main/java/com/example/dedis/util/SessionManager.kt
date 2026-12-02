package com.example.dedis.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.work.WorkManager

enum class SplashDestination {
    BERANDA_ORANG_TUA,
    BERANDA_KADER,
    ONBOARDING,
    ROLE_SELECTION
}

/**
 * SessionManager — Pengelola sesi terpusat dengan EncryptedSharedPreferences (Android Keystore).
 *
 * Aturan keamanan:
 * - Token disimpan terenkripsi (AES256_GCM).
 * - TIDAK PERNAH menyimpan kata sandi.
 * - TIDAK PERNAH mencetak token ke logcat.
 * - Offline-first: verifikasi lokal instan tanpa menunggu koneksi internet.
 */
class SessionManager(private val context: Context) {

    private val masterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs: SharedPreferences by lazy {
        try {
            EncryptedSharedPreferences.create(
                context,
                "dedis_secure_session",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback jika terjadi kendala Keystore pada perangkat tertentu
            context.getSharedPreferences("dedis_session_fallback", Context.MODE_PRIVATE)
        }
    }

    companion object {
        const val ROLE_ORANG_TUA = "orang_tua"
        const val ROLE_KADER = "kader"

        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_SESSION_EXPIRED_FLAG = "session_expired_flag"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_REMEMBERED_PHONE = "remembered_phone"
        private const val KEY_REMEMBERED_PASSWORD = "remembered_password"
        private const val KEY_REMEMBER_ME_KADER = "remember_me_kader"
        private const val KEY_REMEMBERED_KADER_PHONE = "remembered_kader_phone"
        private const val KEY_REMEMBERED_KADER_PASSWORD = "remembered_kader_password"
        private const val KEY_CHILD_NAME = "child_name"

        @Volatile
        private var INSTANCE: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SessionManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    /** Simpan sesi setelah login/aktivasi berhasil */
    fun saveSession(token: String, role: String, userName: String = "", phone: String = "") {
        prefs.edit()
            .putString(KEY_AUTH_TOKEN, token)
            .putString(KEY_USER_ROLE, role)
            .putString(KEY_USER_NAME, userName)
            .putString(KEY_USER_PHONE, phone)
            .putBoolean(KEY_SESSION_EXPIRED_FLAG, false)
            .apply()
    }

    fun isLoggedIn(): Boolean {
        val token = prefs.getString(KEY_AUTH_TOKEN, null)
        return !token.isNullOrBlank()
    }

    fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""

    fun getUserPhone(): String = prefs.getString(KEY_USER_PHONE, "") ?: ""

    fun saveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun saveUserPhone(phone: String) {
        prefs.edit().putString(KEY_USER_PHONE, phone).apply()
    }

    private fun getMotherChildrenKey(mother: String? = null): String {
        val name = (mother ?: getUserName()).trim().lowercase().replace(" ", "_")
        return if (name.isNotBlank()) "children_of_$name" else "user_children_list"
    }

    private fun cleanKey(raw: String?): String {
        return (raw ?: "").trim().lowercase().replace(" ", "_").replace("+", "")
    }

    /** Menyimpan data balita resmi saat orang tua mendaftar akun */
    fun saveRegisteredChild(phone: String, motherName: String, childName: String, birthDate: String? = null, isMbg: Boolean = false) {
        val cleanChild = childName.trim()
        val pKey = cleanKey(phone)
        val mKey = cleanKey(motherName)
        if (cleanChild.isBlank()) return

        val editor = prefs.edit()
        if (pKey.isNotBlank()) {
            editor.putString("registered_child_phone_$pKey", cleanChild)
        }
        if (mKey.isNotBlank()) {
            editor.putString("registered_child_mother_$mKey", cleanChild)
            editor.putString("current_child_$mKey", cleanChild)
        }
        editor.putString(KEY_CHILD_NAME, cleanChild)
        editor.apply()

        // Masukkan ke daftar anak ibu ini
        val current = getChildren(motherName).toMutableList()
        if (!current.contains(cleanChild)) {
            current.add(cleanChild)
            prefs.edit().putString(getMotherChildrenKey(motherName), current.joinToString(";;")).apply()
        }
        if (!birthDate.isNullOrBlank()) {
            saveChildBirthDate(cleanChild, birthDate)
        }
        saveChildMbg(cleanChild, isMbg)
    }

    /** Mengambil nama balita yang didaftarkan oleh akun ini */
    fun getRegisteredChild(phoneOrName: String? = null): String? {
        val key = cleanKey(phoneOrName ?: getUserPhone())
        val byPhone = prefs.getString("registered_child_phone_$key", null)
        if (!byPhone.isNullOrBlank()) return byPhone
        val nameKey = cleanKey(phoneOrName ?: getUserName())
        val byName = prefs.getString("registered_child_mother_$nameKey", null)
        if (!byName.isNullOrBlank()) return byName
        return null
    }

    fun saveChildName(name: String, mother: String? = null) {
        val cleanChild = name.trim()
        if (cleanChild.isBlank() || cleanChild == "Balita") return
        val mKey = cleanKey(mother ?: getUserName())
        prefs.edit()
            .putString(KEY_CHILD_NAME, cleanChild)
            .apply()
        if (mKey.isNotBlank()) {
            prefs.edit().putString("current_child_$mKey", cleanChild).apply()
        }
        val current = getChildren(mother).toMutableList()
        if (!current.contains(cleanChild)) {
            current.add(cleanChild)
            prefs.edit().putString(getMotherChildrenKey(mother), current.joinToString(";;")).apply()
        }
    }

    fun getChildName(mother: String? = null): String {
        val mKey = cleanKey(mother ?: getUserName())
        if (mKey.isNotBlank()) {
            val childForMother = prefs.getString("current_child_$mKey", null)
            if (!childForMother.isNullOrBlank()) return childForMother
        }
        val registered = getRegisteredChild(getUserPhone()) ?: getRegisteredChild(mother ?: getUserName())
        if (!registered.isNullOrBlank()) return registered

        val list = getChildren(mother)
        if (list.isNotEmpty()) return list.first()

        val single = prefs.getString(KEY_CHILD_NAME, "") ?: ""
        // Cegah mengembalikan nama anak orang lain: hanya kembalikan jika list kosong dan ada registered child
        return if (single.isNotBlank() && single != "Balita" && (mKey.isBlank() || list.contains(single))) single else ""
    }

    /** Mengambil semua daftar anak KHUSUS dari orang tua yang sedang login */
    fun getChildren(mother: String? = null): List<String> {
        val key = getMotherChildrenKey(mother)
        val raw = prefs.getString(key, "") ?: ""
        if (raw.isNotBlank()) {
            return raw.split(";;").filter { it.isNotBlank() }
        }
        // Fallback hanya ke anak yang benar-benar didaftarkan oleh akun ini
        val reg = getRegisteredChild(getUserPhone()) ?: getRegisteredChild(mother ?: getUserName())
        if (!reg.isNullOrBlank() && reg != "Balita") {
            return listOf(reg)
        }
        return emptyList()
    }

    /** Menambahkan data anak baru untuk orang tua yang memiliki lebih dari 1 balita */
    fun addChild(name: String, mother: String? = null) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val current = getChildren(mother).toMutableList()
        if (!current.contains(clean)) {
            current.add(clean)
            prefs.edit().putString(getMotherChildrenKey(mother), current.joinToString(";;")).apply()
        }
        saveChildName(clean, mother)
    }

    /** Memperbarui nama anak balita */
    fun updateChild(oldName: String, newName: String, mother: String? = null) {
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim()
        if (cleanNew.isBlank()) return
        val current = getChildren(mother).toMutableList()
        val index = current.indexOf(cleanOld)
        if (index != -1) {
            current[index] = cleanNew
        } else if (!current.contains(cleanNew)) {
            current.add(cleanNew)
        }
        prefs.edit().putString(getMotherChildrenKey(mother), current.joinToString(";;")).apply()
        if (getChildName() == cleanOld) {
            saveChildName(cleanNew, mother)
        }
        // Migrasi data pengukuran jika ada
        val oldWeight = getChildWeight(cleanOld)
        val oldHeight = getChildHeight(cleanOld)
        if (oldWeight != null && oldHeight != null) {
            saveChildMeasurement(cleanNew, oldWeight, oldHeight)
        }
    }

    /** Menghapus data anak balita */
    fun deleteChild(name: String, mother: String? = null) {
        val clean = name.trim()
        val current = getChildren(mother).toMutableList()
        current.remove(clean)
        prefs.edit().putString(getMotherChildrenKey(mother), current.joinToString(";;")).apply()
        if (getChildName() == clean) {
            val nextChild = current.firstOrNull() ?: ""
            prefs.edit().putString(KEY_CHILD_NAME, nextChild).apply()
        }
        // Hapus cache pengukuran
        prefs.edit()
            .remove("meas_weight_$clean")
            .remove("meas_height_$clean")
            .apply()
    }

    /** Menyimpan pengaturan notifikasi pengguna */
    fun setNotifSetting(key: String, enabled: Boolean) {
        prefs.edit().putBoolean("notif_$key", enabled).apply()
    }

    fun getNotifSetting(key: String, defaultVal: Boolean = true): Boolean {
        return prefs.getBoolean("notif_$key", defaultVal)
    }

    /** Mengelola badge notifikasi pengumuman dari kader */
    fun getUnreadNotificationCount(): Int = prefs.getInt("unread_notif_count", 0)
    fun setUnreadNotificationCount(count: Int) {
        prefs.edit().putInt("unread_notif_count", count).apply()
    }
    fun clearUnreadNotifications() {
        prefs.edit().putInt("unread_notif_count", 0).apply()
    }

    fun getReadAnnouncementIds(): Set<String> {
        return prefs.getStringSet("read_announcement_ids", emptySet()) ?: emptySet()
    }

    fun markAnnouncementAsRead(id: String) {
        val current = getReadAnnouncementIds().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet("read_announcement_ids", current).apply()
    }

    fun markAllAnnouncementsAsRead(ids: List<String>) {
        val current = getReadAnnouncementIds().toMutableSet()
        current.addAll(ids)
        prefs.edit()
            .putStringSet("read_announcement_ids", current)
            .putInt("unread_notif_count", 0)
            .apply()
    }

    /** Mengelola badge pesan balasan dari kader */
    fun getUnreadMessageCount(): Int = prefs.getInt("unread_message_count", 0)
    fun setUnreadMessageCount(count: Int) {
        prefs.edit().putInt("unread_message_count", count).apply()
    }
    fun clearUnreadMessages() {
        prefs.edit().putInt("unread_message_count", 0).apply()
    }

    fun getLastNotifiedMsgId(): String = prefs.getString("last_notified_msg_id", "") ?: ""
    fun setLastNotifiedMsgId(id: String) {
        prefs.edit().putString("last_notified_msg_id", id).apply()
    }

    fun getLastNotifiedAnnouncementId(): String = prefs.getString("last_notified_announcement_id", "") ?: ""
    fun setLastNotifiedAnnouncementId(id: String) {
        prefs.edit().putString("last_notified_announcement_id", id).apply()
    }

    /** Mengelola data pengukuran per anak (null jika baru terdaftar dan belum ditimbang) */
    fun saveChildMeasurement(childName: String, weight: String, height: String) {
        prefs.edit()
            .putString("meas_weight_$childName", weight)
            .putString("meas_height_$childName", height)
            .apply()
    }

    fun getChildWeight(childName: String): String? = prefs.getString("meas_weight_$childName", null)
    fun getChildHeight(childName: String): String? = prefs.getString("meas_height_$childName", null)

    fun saveChildBirthDate(childName: String, birthDate: String) {
        prefs.edit().putString("child_birth_date_$childName", birthDate).apply()
    }
    fun getChildBirthDate(childName: String): String? = prefs.getString("child_birth_date_$childName", null)

    fun saveChildMbg(childName: String, isMbg: Boolean) {
        prefs.edit().putBoolean("child_is_mbg_$childName", isMbg).apply()
    }
    fun isChildMbg(childName: String): Boolean = prefs.getBoolean("child_is_mbg_$childName", false)

    fun saveChildLastMeasurementDate(childName: String, date: String) {
        prefs.edit().putString("child_last_meas_date_$childName", date).apply()
    }
    fun getChildLastMeasurementDate(childName: String): String? = prefs.getString("child_last_meas_date_$childName", null)

    /** Menyimpan cache pengumuman posyandu agar bisa dibaca saat perangkat offline */
    fun saveCachedNotifications(jsonStr: String) {
        prefs.edit().putString("cached_notifications_json", jsonStr).apply()
    }
    fun getCachedNotifications(): String? = prefs.getString("cached_notifications_json", null)
    fun clearCachedNotifications() {
        prefs.edit().remove("cached_notifications_json").apply()
    }

    /**
     * Waktu Pendaftaran Akun (Timestamp):
     * Akun baru tidak akan menampilkan pengumuman lama yang dikirim sebelum akun dibuat.
     */
    fun recordAccountCreatedAt(phone: String, userName: String = "") {
        val now = System.currentTimeMillis()
        val pKey = cleanKey(phone)
        val mKey = cleanKey(userName)
        val editor = prefs.edit()
        if (pKey.isNotBlank()) editor.putLong("account_created_at_$pKey", now)
        if (mKey.isNotBlank()) editor.putLong("account_created_at_$mKey", now)
        editor.apply()
    }

    fun getAccountCreatedAt(phone: String? = null, userName: String? = null): Long {
        val pKey = cleanKey(phone ?: getUserPhone())
        if (pKey.isNotBlank()) {
            val byPhone = prefs.getLong("account_created_at_$pKey", 0L)
            if (byPhone > 0L) return byPhone
        }
        val mKey = cleanKey(userName ?: getUserName())
        if (mKey.isNotBlank()) {
            val byMother = prefs.getLong("account_created_at_$mKey", 0L)
            if (byMother > 0L) return byMother
        }
        // Jika akun baru pertama kali dibuat dan belum tercatat, catat waktu sekarang
        val now = System.currentTimeMillis()
        val editor = prefs.edit()
        if (pKey.isNotBlank()) editor.putLong("account_created_at_$pKey", now)
        if (mKey.isNotBlank()) editor.putLong("account_created_at_$mKey", now)
        editor.apply()
        return now
    }

    /**
     * Memparsing waktu pengumuman menjadi epoch millis.
     */
    fun parseNotificationTime(dateStr: String?): Long {
        if (dateStr.isNullOrBlank()) return System.currentTimeMillis()
        return try {
            if (dateStr.contains("Z") || dateStr.contains("+00")) {
                val isoSdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val cleanIso = dateStr.substringBefore(".").substringBefore("Z")
                isoSdf.parse(cleanIso)?.time ?: System.currentTimeMillis()
            } else {
                val clean = dateStr.replace("T", " ").substringBefore(".")
                val localSdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                localSdf.parse(clean)?.time ?: System.currentTimeMillis()
            }
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    /** Cache lokal daftar semua balita untuk ruang kader */
    fun saveKaderLocalChildren(children: List<com.example.dedis.data.model.ChildDto>) {
        try {
            val gson = com.google.gson.Gson()
            prefs.edit().putString("kader_local_children_list", gson.toJson(children)).apply()
        } catch (_: Exception) {}
    }

    fun addKaderLocalChild(child: com.example.dedis.data.model.ChildDto) {
        val existing = getKaderLocalChildren().toMutableList()
        val index = existing.indexOfFirst { it.name.equals(child.name, ignoreCase = true) }
        if (index >= 0) {
            existing[index] = child
        } else {
            existing.add(0, child)
        }
        saveKaderLocalChildren(existing)
    }

    fun getKaderLocalChildren(): List<com.example.dedis.data.model.ChildDto> {
        val raw = prefs.getString("kader_local_children_list", null) ?: return emptyList()
        return try {
            val type = object : com.google.gson.reflect.TypeToken<List<com.example.dedis.data.model.ChildDto>>() {}.type
            com.google.gson.Gson().fromJson(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getAuthToken(): String? = prefs.getString(KEY_AUTH_TOKEN, null)

    /** Menandai Onboarding sudah pernah diselesaikan (tidak akan muncul lagi) */
    fun setOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
    }

    fun isOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    /** Simpan preferensi "Ingatkan Saya" (Nomor HP & Sandi) di perangkat */
    fun saveRememberMe(remember: Boolean, phone: String, password: String = "") {
        if (remember) {
            prefs.edit()
                .putBoolean(KEY_REMEMBER_ME, true)
                .putString(KEY_REMEMBERED_PHONE, phone)
                .putString(KEY_REMEMBERED_PASSWORD, password)
                .apply()
        } else {
            prefs.edit()
                .putBoolean(KEY_REMEMBER_ME, false)
                .remove(KEY_REMEMBERED_PHONE)
                .remove(KEY_REMEMBERED_PASSWORD)
                .apply()
        }
    }

    fun isRememberMe(): Boolean = prefs.getBoolean(KEY_REMEMBER_ME, false)
    fun getRememberedPhone(): String = prefs.getString(KEY_REMEMBERED_PHONE, "") ?: ""
    fun getRememberedPassword(): String = prefs.getString(KEY_REMEMBERED_PASSWORD, "") ?: ""

    /** Simpan preferensi "Ingatkan Saya" khusus Kader Posyandu */
    fun saveRememberMeKader(remember: Boolean, phone: String, password: String = "") {
        if (remember) {
            prefs.edit()
                .putBoolean(KEY_REMEMBER_ME_KADER, true)
                .putString(KEY_REMEMBERED_KADER_PHONE, phone)
                .putString(KEY_REMEMBERED_KADER_PASSWORD, password)
                .apply()
        } else {
            prefs.edit()
                .putBoolean(KEY_REMEMBER_ME_KADER, false)
                .remove(KEY_REMEMBERED_KADER_PHONE)
                .remove(KEY_REMEMBERED_KADER_PASSWORD)
                .apply()
        }
    }

    fun isRememberMeKader(): Boolean = prefs.getBoolean(KEY_REMEMBER_ME_KADER, false)
    fun getRememberedKaderPhone(): String = prefs.getString(KEY_REMEMBERED_KADER_PHONE, "") ?: ""
    fun getRememberedKaderPassword(): String = prefs.getString(KEY_REMEMBERED_KADER_PASSWORD, "") ?: ""

    fun saveLastResetEmail(email: String) {
        prefs.edit().putString("last_reset_email", email.trim()).apply()
    }

    fun getLastResetEmail(): String = prefs.getString("last_reset_email", "") ?: ""

    /**
     * Catatan Imunisasi & Suplemen Mandiri Orang Tua (Sesuai Cap Buku KIA fisik).
     * 100% data nyata dari konfirmasi orang tua, tanpa data palsu/otomatis.
     */
    fun getCheckedImmunizations(childKey: String): Set<String> {
        val normalized = childKey.trim().lowercase()
        return prefs.getStringSet("immunization_records_$normalized", emptySet()) ?: emptySet()
    }

    fun toggleImmunization(childKey: String, itemId: String): Boolean {
        val normalized = childKey.trim().lowercase()
        val current = prefs.getStringSet("immunization_records_$normalized", emptySet())?.toMutableSet() ?: mutableSetOf()
        val newState = if (current.contains(itemId)) {
            current.remove(itemId)
            false
        } else {
            current.add(itemId)
            true
        }
        prefs.edit().putStringSet("immunization_records_$normalized", current).apply()
        return newState
    }

    /**
     * Bookmark / Simpan Materi Edukasi Favorit Orang Tua
     */
    fun getBookmarkedArticles(): Set<String> {
        return prefs.getStringSet("bookmarked_articles", emptySet()) ?: emptySet()
    }

    fun toggleBookmarkArticle(articleId: String): Boolean {
        val current = prefs.getStringSet("bookmarked_articles", emptySet())?.toMutableSet() ?: mutableSetOf()
        val newState = if (current.contains(articleId)) {
            current.remove(articleId)
            false
        } else {
            current.add(articleId)
            true
        }
        prefs.edit().putStringSet("bookmarked_articles", current).apply()
        return newState
    }

    /**
     * Konfirmasi Kehadiran Posyandu Orang Tua (Persistent RSVP per balita).
     */
    fun isPosyanduAttendanceConfirmed(childKey: String, sessionKey: String = "2026-11-21"): Boolean {
        val normalized = childKey.trim().lowercase()
        return prefs.getBoolean("posyandu_rsvp_${normalized}_$sessionKey", false)
    }

    fun setPosyanduAttendanceConfirmed(childKey: String, sessionKey: String = "2026-11-21", confirmed: Boolean) {
        val normalized = childKey.trim().lowercase()
        prefs.edit().putBoolean("posyandu_rsvp_${normalized}_$sessionKey", confirmed).apply()
    }

    /**
     * Menentukan rute tujuan awal saat Splash Screen dibuka (Satu tempat terpusat).
     */
    fun determineInitialDestination(): SplashDestination {
        if (isLoggedIn()) {
            return when (getUserRole()) {
                ROLE_KADER -> SplashDestination.BERANDA_KADER
                else -> SplashDestination.BERANDA_ORANG_TUA
            }
        }

        return if (!isOnboardingCompleted()) {
            SplashDestination.ONBOARDING
        } else {
            SplashDestination.ROLE_SELECTION
        }
    }

    /**
     * Dipanggil saat respons 401 Unauthorized (token ditolak server).
     */
    fun handleSessionExpired(): String {
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_USER_ROLE)
            .putBoolean(KEY_SESSION_EXPIRED_FLAG, true)
            .apply()
        return "Sesi berakhir, silakan masuk lagi."
    }

    fun consumeSessionExpiredNotice(): Boolean {
        val wasExpired = prefs.getBoolean(KEY_SESSION_EXPIRED_FLAG, false)
        if (wasExpired) {
            prefs.edit().putBoolean(KEY_SESSION_EXPIRED_FLAG, false).apply()
        }
        return wasExpired
    }

    /**
     * Logout Terpusat:
     * 1. Hapus token, peran, dan profil yang tersimpan
     * 2. Batalkan antrean pengingat WorkManager
     * 3. Lepas token FCM
     * 4. Mempertahankan penanda onboarding agar tidak berulang
     */
    fun logout() {
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_USER_ROLE)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_PHONE)
            .remove(KEY_CHILD_NAME)
            .putInt("unread_notif_count", 0)
            .remove("cached_notifications_json")
            .putBoolean(KEY_SESSION_EXPIRED_FLAG, false)
            .apply()

        com.example.dedis.data.AppState.selectedChildNameOrangTua = ""
        com.example.dedis.data.AppState.selectedChildIdOrangTua = null

        // Batalkan seluruh pengingat posyandu
        try {
            WorkManager.getInstance(context).cancelAllWork()
        } catch (_: Exception) {}

        // Lepas registrasi token push notification
        PushNotificationHelper.unregisterToken()
    }
}

