package com.riccos.vivido.data.repository

import com.riccos.vivido.data.remote.supabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.OtpType
import kotlinx.coroutines.flow.Flow

class AuthRepository {
    private val auth = supabaseClient.auth

    val sessionStatus: Flow<SessionStatus> = auth.sessionStatus
    val currentUser get() = auth.currentUserOrNull()

    suspend fun signUp(email: String, password: String) {
        auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signInWithGoogle() {
        auth.signInWith(Google)
    }

    suspend fun signInWithMagicLink(email: String) {
        auth.signInWith(OTP) {
            this.email = email
        }
    }

    suspend fun signInWithPhone(phone: String) {
        auth.signInWith(OTP) {
            this.phone = phone
        }
    }

    suspend fun verifyOtp(phone: String, token: String) {
        auth.verifyPhoneOtp(
            type = OtpType.Phone.SMS,
            phone = phone,
            token = token
        )
    }

    suspend fun signOut() {
        auth.signOut()
    }
}
