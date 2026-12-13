package app.cekhargaretail.data.remote

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class OffProductResponse(
    val status: Int? = null,
    @SerializedName("status_verbose") val statusVerbose: String? = null,
    val code: String? = null,
    val product: OffProduct? = null,
)

@Keep
data class OffSearchResponse(
    val count: Int? = null,
    val products: List<OffProduct> = emptyList(),
)

@Keep
data class OffProduct(
    val code: String? = null,
    @SerializedName("product_name") val productName: String? = null,
    @SerializedName("product_name_id") val productNameId: String? = null,
    @SerializedName("generic_name") val genericName: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    val quantity: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("image_front_url") val imageFrontUrl: String? = null,
)
