package com.epacheco.reports.compose_reformat.model.orders


import androidx.annotation.Keep
import kotlinx.serialization.Serializable


@Keep
@Serializable
data class Order(
    var orderListId: String = "",
    val orderId: String = "",
    val orderName: String = "",
    val orderSize: String = "",
    val orderColor: String = "",
    val orderColorCode: String? = null,
    val orderGender: String = "",
    val orderDescription: String = "",
    val orderSizeNumeric: Boolean = false,
    val orderBuy: Boolean = false,
    var orderSeason: Season? = null,
    val orderClientName: String? = null,
    val orderClientId: String? = null,
    val locationLat: Double? = null,
    val locationLong: Double? = null,
    val address: String? = null,
    val dateMillis: Long = 0L
) {

    @Keep
    constructor() : this(
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        false,
        false,
        null,
        null,
        null,
        locationLat = 0.0,
        locationLong = 0.0,
        address = "",
        dateMillis = 0L
    )

    /** Tallas elegidas; en BD van separadas por comas en order_size. */
    fun getOrderSizes(): List<String> = parseCommaList(orderSize)

    /** Colores elegidos con su código ("" si es personalizado sin código). */
    fun getOrderColors(): List<Pair<String, String>> {
        val names = parseCommaList(orderColor)
        // Sin filtrar vacíos: un código vacío es un color personalizado
        // y su posición debe seguir alineada con el nombre.
        val codes = (orderColorCode ?: "").split(",").map { it.trim() }
        return names.mapIndexed { index, name -> name to (codes.getOrNull(index) ?: "") }
    }

    fun getOrderOptions(): List<String> {
        val orderOptionsList = arrayListOf<String>()
        orderOptionsList.addAll(getOrderSizes())
        orderOptionsList.addAll(getOrderColors().map { it.first })
        if (orderGender.isNotEmpty()) {
            orderOptionsList.add(orderGender)
        }
        return orderOptionsList
    }

    private fun parseCommaList(value: String): List<String> =
        value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}