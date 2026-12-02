package com.example.dedis.util

import com.example.dedis.data.AppState

object AppStrings {
    private val isId: Boolean
        get() = AppState.appLanguage == "ID"

    // Roles & Header
    val spaceParent: String get() = if (isId) "RUANG ORANG TUA" else "PARENT DASHBOARD"

    // Navigasi Bawah
    val navHome: String get() = if (isId) "Beranda" else "Home"
    val navSchedule: String get() = if (isId) "Jadwal" else "Schedule"
    val navAskAi: String get() = if (isId) "Tanya AI" else "Ask AI"
    val navEducation: String get() = if (isId) "Edukasi" else "Education"
    val navMessages: String get() = if (isId) "Pesan" else "Messages"
    val navProfile: String get() = if (isId) "Profil" else "Profile"

    // Beranda
    val greetingPrefix: String get() = if (isId) "Halo" else "Hello"
    val posyanduSubtitle: String get() = if (isId) "Posyandu Anggrek 4, Dusun Bontocinde" else "Anggrek 4 Posyandu, Bontocinde"
    val weightLabel: String get() = if (isId) "Berat Badan" else "Weight"
    val heightLabel: String get() = if (isId) "Tinggi Badan" else "Height"
    val viewChartBtn: String get() = if (isId) "Lihat grafik" else "View Growth Chart"
    val nextScheduleTitle: String get() = if (isId) "Jadwal Penimbangan Berikutnya" else "Next Posyandu Weighing Session"
    val nextScheduleDate: String get() = if (isId) "Setiap Tanggal 7 • 10.00 WITA - Selesai" else "Every 7th of the Month • 10:00 AM WITA - Finish"
    val posyanduLocation: String get() = if (isId) "Balai Posyandu Anggrek 4, Dusun Bontocinde" else "Anggrek 4 Hall, Bontocinde Village"
    val qrChildBtn: String get() = if (isId) "QR Balita Anda" else "Child's QR Code"

    // Tanya AI
    val aiTitle: String get() = if (isId) "Konsultasi Gizi & Stunting" else "Nutrition & Stunting Consultation"
    val aiSubtitle: String get() = if (isId) "Didukung Google Gemini & Pakar Gizi Posyandu" else "Powered by Google Gemini & Posyandu Experts"
    val aiModeOnline: String get() = if (isId) "Mode Online (Gemini AI)" else "Online Mode (Gemini AI)"
    val aiModeOffline: String get() = if (isId) "Mode Offline (Pakar Gizi Lokal)" else "Offline Mode (Local Expert)"
    val aiInputPlaceholder: String get() = if (isId) "Tanyakan seputar gizi, stunting, atau MPASI..." else "Ask about nutrition, stunting, or baby food..."
    val aiChip1: String get() = if (isId) "Menu MPASI Cegah Stunting" else "Stunting Prevention Meal Plan"
    val aiChip2: String get() = if (isId) "Cek Berat & Tinggi Ideal" else "Check Ideal Weight & Height"
    val aiChip3: String get() = if (isId) "Tips Balita GTM Susah Makan" else "Picky Eater / GTM Solutions"
    val aiChip4: String get() = if (isId) "Perbedaan Stunting vs Kurus" else "Stunting vs Underweight"

    // Pesan
    val msgTabKader: String get() = if (isId) "Kader Posyandu" else "Posyandu Cadre"
    val msgTabBidan: String get() = if (isId) "Bidan Desa" else "Village Midwife"
    val msgOnlineStatus: String get() = if (isId) "Online • Respons Cepat" else "Online • Fast Response"
    val msgOfflineStatus: String get() = if (isId) "Offline • Disimpan di HP" else "Offline • Saved on Device"
    val msgPlaceholder: String get() = if (isId) "Tulis pesan konsultasi..." else "Type consultation message..."
    val msgWaFallback: String get() = if (isId) "Kirim Salinan via WhatsApp" else "Send Copy via WhatsApp"

    // Jadwal
    val scheduleTitle: String get() = if (isId) "Jadwal" else "Schedule"
    val scheduleSubtitle: String get() = if (isId) "Jadwal pelayanan posyandu dan imunisasi" else "Posyandu and immunization schedule"
    val nextPosyanduLabel: String get() = if (isId) "Posyandu berikutnya" else "Upcoming Posyandu"
    val remindMeTitle: String get() = if (isId) "Ingatkan saya" else "Remind me"
    val remindMeSubtitle: String get() = if (isId) "Notifikasi pengingat sebelum jadwal" else "Reminder notification before schedule"

    // Edukasi
    val edukasiTitle: String get() = if (isId) "Edukasi Gizi" else "Nutrition Education"
    val edukasiSubtitle: String get() = if (isId) "Panduan praktis pencegahan stunting dan MPASI" else "Practical guide to stunting prevention & infant feeding"
    val searchEducationHint: String get() = if (isId) "Cari materi atau topik edukasi..." else "Search education topics or articles..."

    // Profil
    val profilTitle: String get() = if (isId) "Profil Akun" else "Account Profile"
    val profilSubtitle: String get() = if (isId) "Kelola data pribadi dan pengaturan keluarga" else "Manage personal data & family settings"
    val editProfileMenu: String get() = if (isId) "Ubah Profil" else "Edit Profile"
    val editPasswordMenu: String get() = if (isId) "Ubah Kata Sandi" else "Change Password"
    val notificationMenu: String get() = if (isId) "Notifikasi" else "Notifications"
    val aboutMenu: String get() = if (isId) "Tentang DEDIS" else "About DEDIS"
    val appearanceSection: String get() = if (isId) "Pengaturan Tampilan & Bahasa" else "Display & Language Settings"
    val themeSettingTitle: String get() = if (isId) "Mode Gelap / Terang" else "Dark / Light Mode"
    val themeSettingDarkDesc: String get() = if (isId) "Mode Gelap (Malam) aktif" else "Dark Mode (Night) active"
    val themeSettingLightDesc: String get() = if (isId) "Mode Terang (Siang) aktif" else "Light Mode (Day) active"
    val langSettingTitle: String get() = if (isId) "Bahasa Aplikasi" else "App Language"
    val langSettingDesc: String get() = if (isId) "Pilih bahasa sistem" else "Choose system language"
    val logoutBtn: String get() = if (isId) "Keluar dari Akun" else "Sign Out of Account"
    val logoutConfirmTitle: String get() = if (isId) "Keluar dari akun?" else "Sign out of account?"
    val logoutConfirmMsg: String get() = if (isId) "Anda harus masuk kembali untuk menggunakan aplikasi." else "You will need to sign in again to use the app."

    // Mode Gelap & Bahasa
    val darkModeOn: String get() = if (isId) "Mode Gelap Aktif" else "Dark Mode Active"
    val lightModeOn: String get() = if (isId) "Mode Terang Aktif" else "Light Mode Active"
    val languageLabel: String get() = if (isId) "Bahasa" else "Language"
}
