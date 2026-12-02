package com.example.myappeva

import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley

class Modificarusuarios : AppCompatActivity() {

    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_modificarusuarios)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverModificar).setOnClickListener {
            finish()
        }

        val etNombre = findViewById<EditText>(R.id.etNombreMod)
        val etApellidos = findViewById<EditText>(R.id.etApellidosMod)
        val etEmail = findViewById<EditText>(R.id.etEmailMod)
        val btnGuardar = findViewById<Button>(R.id.btnGuardarMod)
        val btnEliminar = findViewById<Button>(R.id.btnEliminarMod)

        userId = intent.getIntExtra("USER_ID", -1)
        etNombre.setText(intent.getStringExtra("USER_NOMBRE"))
        etApellidos.setText(intent.getStringExtra("USER_APELLIDOS"))
        etEmail.setText(intent.getStringExtra("USER_EMAIL"))

        btnGuardar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val apellidos = etApellidos.text.toString().trim()
            val email = etEmail.text.toString().trim()

            if (nombre.isEmpty() || apellidos.isEmpty() || email.isEmpty()) {
                showError("Error", "Todos los campos son obligatorios")
                return@setOnClickListener
            }

            if (!nombre.matches(Regex("^[\\p{L}\\s]+$")) || !apellidos.matches(Regex("^[\\p{L}\\s]+$"))) {
                showError("Formato inválido", "Nombres y apellidos solo deben contener letras y espacios (se permiten tildes y la letra ñ)")
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Formato inválido", "Por favor, ingresa un correo electrónico válido")
                return@setOnClickListener
            }

            val nombreCompletoEncoded = Uri.encode("$nombre $apellidos")
            val emailEncoded = Uri.encode(email)
            val url = "http://34.193.103.118/modificar_usuario.php?id=$userId&nombre=$nombreCompletoEncoded&email=$emailEncoded"
            val queue = Volley.newRequestQueue(this)

            val request = JsonObjectRequest(
                Request.Method.GET, url, null,
                { response ->
                    when (response.optString("estado", "0")) {
                        "1" -> {
                            SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                                .setTitleText("¡Éxito!")
                                .setContentText("Usuario actualizado correctamente en AWS")
                                .setConfirmClickListener { sDialog ->
                                    sDialog.dismissWithAnimation()
                                    finish()
                                }
                                .show()
                        }
                        "2" -> showError("Error", "Este correo electrónico ya está en uso por otro usuario")
                        "3" -> showError("Error", "Este nombre y apellido ya están registrados")
                        else -> showError("Error", "No se pudo actualizar el usuario")
                    }
                },
                {
                    showError("Error de conexión", "No se pudo conectar con el servidor AWS")
                }
            )
            queue.add(request)
        }

        btnEliminar.setOnClickListener {
            SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
                .setTitleText("¿Estás seguro?")
                .setContentText("Esta acción eliminará al usuario permanentemente")
                .setConfirmText("Sí, eliminar")
                .setCancelText("No, cancelar")
                .showCancelButton(true)
                .setConfirmClickListener { sDialog ->
                    val url = "http://34.193.103.118/eliminar_usuario.php?id=$userId"
                    val queue = Volley.newRequestQueue(this)

                    val request = JsonObjectRequest(
                        Request.Method.GET, url, null,
                        { response ->
                            if (response.optString("estado", "0") == "1") {
                                sDialog.changeAlertType(SweetAlertDialog.SUCCESS_TYPE)
                                sDialog.setTitleText("Eliminado")
                                sDialog.setContentText("El usuario ha sido eliminado de AWS")
                                sDialog.setConfirmText("Aceptar")
                                sDialog.showCancelButton(false)
                                sDialog.setConfirmClickListener {
                                    it.dismissWithAnimation()
                                    finish()
                                }
                            } else {
                                sDialog.dismissWithAnimation()
                                showError("Error", "No se pudo eliminar el usuario")
                            }
                        },
                        {
                            sDialog.dismissWithAnimation()
                            showError("Error de conexión", "No se pudo conectar con el servidor AWS")
                        }
                    )
                    queue.add(request)
                }
                .show()
        }
    }

    private fun showError(title: String, message: String) {
        SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .show()
    }
}