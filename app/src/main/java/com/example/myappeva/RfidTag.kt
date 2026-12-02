package com.example.myappeva

data class RfidTag(
    val id: Int = 0,
    val uid: String,
    val nombre: String,
    val tipo: String = "Tarjeta", // "Tarjeta" o "Llavero"
    var activo: Boolean = true,
    val fechaRegistro: String = ""
)
