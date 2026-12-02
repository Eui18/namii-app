package com.namii.app.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenProvider: TokenProvider,
    private val sessionInvalidator: SessionInvalidator
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenProvider.getToken()
        val sendsToken = !token.isNullOrBlank() && original.header("Authorization") == null
        val request = if (sendsToken) {
            original.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }

        val response = chain.proceed(request)

        val isAuthRoute = original.url.encodedPath.contains("/auth/")
        if (response.code == 401 && sendsToken && !isAuthRoute) {
            sessionInvalidator.invalidateSession()
        }
        return response
    }
}