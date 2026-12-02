package com.example.myappeva

data class EventoAcceso(
    val id: Int = 0,
    val uidRfid: String,
    val usuarioNombre: String,
    val fechaHora: String,
    var estado: String, // "PERMITIDO", "DENEGADO", "PENDIENTE"
    val detalle: String = ""
)
