package com.namii.app.features.seller.products.data.datasources.remote

import com.namii.app.features.client.establishments.data.datasources.remote.ProductDto
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

@Serializable
data class SellerProductAvailabilityRequestDto(
    val isAvailable: Boolean
)

interface SellerProductsApiService {
    @GET("products/my-products")
    suspend fun getMyProducts(): List<ProductDto>

    @GET("products/{productId}")
    suspend fun getProductById(@Path("productId") productId: Int): ProductDto

    @Multipart
    @POST("products")
    suspend fun createProduct(
        @Part("name") name: RequestBody,
        @Part("category") category: RequestBody,
        @Part("description") description: RequestBody?,
        @Part("price") price: RequestBody,
        @Part("isAvailable") isAvailable: RequestBody,
        @Part photo: MultipartBody.Part
    ): ProductDto

    @Multipart
    @PUT("products/{productId}")
    suspend fun updateProduct(
        @Path("productId") productId: Int,
        @Part("name") name: RequestBody,
        @Part("category") category: RequestBody,
        @Part("description") description: RequestBody?,
        @Part("price") price: RequestBody,
        @Part("isAvailable") isAvailable: RequestBody,
        @Part photo: MultipartBody.Part?
    ): ProductDto

    @PATCH("products/{productId}/availability")
    suspend fun toggleAvailability(
        @Path("productId") productId: Int,
        @Body body: SellerProductAvailabilityRequestDto
    ): ProductDto

    @DELETE("products/{productId}")
    suspend fun deleteProduct(@Path("productId") productId: Int)
}