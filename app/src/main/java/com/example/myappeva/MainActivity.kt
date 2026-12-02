package com.example.myappeva

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etUsuario = findViewById<EditText>(R.id.editTextText)
        val etPassword = findViewById<EditText>(R.id.editTextTextPassword)
        val btnIngresar = findViewById<Button>(R.id.button)
        val tvRegistrarme = findViewById<TextView>(R.id.textView2)
        val tvOlvideContra = findViewById<TextView>(R.id.textView3)

        // Botón Ingresar
        btnIngresar.setOnClickListener {
            val usuario = etUsuario.text.toString().trim()
            val password = etPassword.text.toString()

            if (usuario.isEmpty() || password.isEmpty()) {
                SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                    .setTitleText("Campos obligatorios")
                    .setContentText("Por favor, completa todos los campos")
                    .show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(usuario).matches()) {
                SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
                    .setTitleText("Formato inválido")
                    .setContentText("Por favor, ingresa un correo electrónico válido")
                    .show()
                return@setOnClickListener
            }

            val usuEncoded = Uri.encode(usuario)
            val passEncoded = Uri.encode(password)
            val url = "http://34.193.103.118/apiconsultausu.php?usu=$usuEncoded&pass=$passEncoded"
            val queue = Volley.newRequestQueue(this)

            val request = JsonObjectRequest(
                Request.Method.GET, url, null,
                { response ->
                    val estado = response.optString("estado", "0")
                    if (estado == "1") {
                        val rolDevuelto = response.optString("rol", response.optString("tipo", ""))
                        val role = if (rolDevuelto.equals("ADMIN", ignoreCase = true) ||
                            usuario.contains("admin", ignoreCase = true) ||
                            usuario.contains("diluc", ignoreCase = true)) {
                            UserSession.ROLE_ADMIN
                        } else {
                            UserSession.ROLE_OPERATOR
                        }
                        val nombre = response.optString("nombre", usuario.substringBefore("@"))
                        
                        UserSession(this).saveSession(usuario, nombre, role)

                        startActivity(Intent(this, Menuprin::class.java))
                        finish()
                    } else if (estado == "2") {
                        SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
                            .setTitleText("Cuenta bloqueada")
                            .setContentText("Su cuenta está bloqueada temporalmente debido a un proceso de recuperación de contraseña en curso.")
                            .show()
                    } else {
                        SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                            .setTitleText("Acceso denegado")
                            .setContentText("Usuario o contraseña incorrectos")
                            .show()
                    }
                },
                { error ->
                    SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                        .setTitleText("Error de red")
                        .setContentText("No se pudo conectar con AWS: ${error.message}")
                        .show()
                }
            )
            queue.add(request)
        }

        // Enlace a Registrarse
        tvRegistrarme.setOnClickListener {
            val intent = Intent(this, Registro::class.java)
            startActivity(intent)
        }

        // Enlace a Recuperar Contraseña
        tvOlvideContra.setOnClickListener {
            val intent = Intent(this, Recuperacontra::class.java)
            startActivity(intent)
        }
    }
}
