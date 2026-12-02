package com.example.myappeva

data class User(
    val id: Int = 0,
    val nombre: String,
    val apellidos: String,
    val email: String,
    val password: String,
    val rol: String = "OPERADOR"
)