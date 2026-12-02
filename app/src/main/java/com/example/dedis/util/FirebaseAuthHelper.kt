package com.example.dedis.util

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

/**
 * Helper Firebase Authentication untuk Register (verifikasi email),
 * Lupa Kata Sandi (link reset email resmi Firebase), dan sinkronisasi sandi baru saat login.
 */
object FirebaseAuthHelper {

    private val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    /**
     * Daftarkan akun email ke Firebase Auth, simpan profil (nama|hp), dan kirim email verifikasi.
     */
    suspend fun registerAndSendVerification(
        email: String,
        password: String,
        fullName: String = "",
        phone: String = ""
    ): Result<String> {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Format alamat email tidak valid."))
        }
        return try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null) {
                if (fullName.isNotBlank()) {
                    try {
                        val profileText = if (phone.isNotBlank()) "$fullName|$phone" else fullName
                        val req = UserProfileChangeRequest.Builder()
                            .setDisplayName(profileText)
                            .build()
                        user.updateProfile(req).await()
                    } catch (_: Exception) {}
                }
                try {
                    user.sendEmailVerification().await()
                } catch (_: Exception) {}
            }
            Result.success("Link verifikasi telah dikirim ke $cleanEmail.")
        } catch (_: FirebaseAuthUserCollisionException) {
            Result.success("Email $cleanEmail sudah terdaftar di Firebase Auth.")
        } catch (_: FirebaseAuthWeakPasswordException) {
            Result.failure(Exception("Kata sandi terlalu lemah menurut standar keamanan Firebase (minimal 6 karakter)."))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Format alamat email tidak valid."))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mendaftar ke Firebase Auth: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}"))
        }
    }

    /**
     * Kirim email atur ulang kata sandi resmi melalui Firebase Authentication.
     */
    suspend fun sendPasswordResetEmail(email: String): Result<String> {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Masukkan alamat email yang valid (contoh: nama@gmail.com)."))
        }
        return try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success("Link atur ulang kata sandi telah dikirim ke $cleanEmail. Setelah ganti sandi di Gmail, silakan masuk menggunakan Email & sandi baru Anda.")
        } catch (_: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("Email $cleanEmail belum terdaftar di Firebase Auth."))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Format alamat email tidak valid."))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mengirim email reset sandi: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}"))
        }
    }

    /**
     * Verifikasi login via Firebase Auth.
     * Jika berhasil (misalnya setelah user mengganti sandi melalui link Gmail Firebase),
     * kembalikan Pair(nama, noHp) dari profil Firebase agar bisa disinkronkan otomatis ke Laravel.
     */
    suspend fun signInWithEmailAndGetProfile(email: String, password: String): Pair<String, String>? {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) return null
        return try {
            val res = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val display = res.user?.displayName ?: ""
            if (display.contains("|")) {
                val parts = display.split("|", limit = 2)
                Pair(parts[0].trim(), parts[1].trim())
            } else {
                Pair(display.trim(), "")
            }
        } catch (_: Exception) {
            null
        }
    }
}
