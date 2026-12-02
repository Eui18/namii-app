package com.namii.app.features.auth.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.auth.data.datasources.local.TokenPreferencesDataSource
import com.namii.app.features.auth.data.datasources.remote.AuthApiService
import com.namii.app.features.auth.data.datasources.remote.LoginRequestDto
import com.namii.app.features.auth.data.datasources.remote.RegisterRequestDto
import com.namii.app.features.auth.data.mapper.toDomain
import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.repositories.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

class AuthRepositoryImpl @Inject constructor(
    private val apiService: AuthApiService,
    private val localDataSource: TokenPreferencesDataSource,
    private val errorParser: ApiErrorParser
) : AuthRepository {

    override val sessionFlow: StateFlow<AuthSession?> = localDataSource.sessionFlow
    override val sessionExpiredFlow: Flow<Unit> = localDataSource.sessionExpiredFlow

    override suspend fun loginClient(email: String, password: String): Result<AuthSession> {
        return authenticate { apiService.loginClient(LoginRequestDto(email.normalized(), password)) }
    }

    override suspend fun registerClient(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Result<AuthSession> {
        return authenticate {
            apiService.registerClient(
                RegisterRequestDto(name.trim(), email.normalized(), password, confirmPassword)
            )
        }
    }

    override suspend fun loginSeller(email: String, password: String): Result<AuthSession> {
        return authenticate { apiService.loginSeller(LoginRequestDto(email.normalized(), password)) }
    }

    override suspend fun registerSeller(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Result<AuthSession> {
        return authenticate {
            apiService.registerSeller(
                RegisterRequestDto(name.trim(), email.normalized(), password, confirmPassword)
            )
        }
    }

    override fun logout() {
        localDataSource.clearSession()
    }

    private suspend fun authenticate(
        call: suspend () -> com.namii.app.features.auth.data.datasources.remote.AuthResponseDto
    ): Result<AuthSession> {
        return try {
            val session = call().toDomain()
            localDataSource.saveSession(session)
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    private fun String.normalized(): String = trim().lowercase()
}