package com.example.myappeva

import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley

class Registro : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registro)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverRegistro).setOnClickListener {
            finish()
        }

        val etNombre = findViewById<EditText>(R.id.etNombreRegistro)
        val etApellidos = findViewById<EditText>(R.id.etApellidosRegistro)
        val etEmail = findViewById<EditText>(R.id.etEmailRegistro)
        val etPassword = findViewById<EditText>(R.id.etPasswordRegistro)
        val etConfirmarPassword = findViewById<EditText>(R.id.etConfirmarPasswordRegistro)
        val rgRol = findViewById<RadioGroup>(R.id.rgRolRegistro)
        val rbAdmin = findViewById<RadioButton>(R.id.rbAdminRegistro)
        val btnRegistrar = findViewById<Button>(R.id.btnRegistrar)

        btnRegistrar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val apellidos = etApellidos.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmarPassword.text.toString()

            val selectedRole = if (rbAdmin.isChecked) UserSession.ROLE_ADMIN else UserSession.ROLE_OPERATOR

            if (nombre.isEmpty() || apellidos.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                showError("Error", "Todos los campos son obligatorios")
                return@setOnClickListener
            }

            if (!nombre.matches(Regex("^[\\p{L}\\s]+$")) || !apellidos.matches(Regex("^[\\p{L}\\s]+$"))) {
                showError("Formato inválido", "Nombres y apellidos solo deben contener letras y espacios")
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Formato inválido", "Por favor, ingresa un correo electrónico válido")
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                showError("Error", "Las contraseñas no coinciden")
                return@setOnClickListener
            }

            if (!isPasswordRobust(password)) {
                showError("Contraseña débil", "La contraseña debe tener al menos 8 caracteres, 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial")
                return@setOnClickListener
            }

            val nombreCompletoEncoded = Uri.encode("$nombre $apellidos")
            val emailEncoded = Uri.encode(email)
            val passEncoded = Uri.encode(password)
            val roleEncoded = Uri.encode(selectedRole)

            val url = "http://34.193.103.118/registro.php?nombre=$nombreCompletoEncoded&email=$emailEncoded&pass=$passEncoded&rol=$roleEncoded"
            val queue = Volley.newRequestQueue(this)

            val request = JsonObjectRequest(
                Request.Method.GET, url, null,
                { response ->
                    when (response.optString("estado", "0")) {
                        "1" -> {
                            SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                                .setTitleText("¡Registro Exitoso!")
                                .setContentText("Tu cuenta ($selectedRole) ha sido creada correctamente")
                                .setConfirmClickListener { sDialog ->
                                    sDialog.dismissWithAnimation()
                                    finish()
                                }
                                .show()
                        }
                        "2" -> showError("Error", "Este correo electrónico ya está registrado")
                        "3" -> showError("Error", "Este nombre y apellido ya están registrados")
                        else -> {
                            SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                                .setTitleText("¡Registro Completado!")
                                .setContentText("Tu cuenta ($selectedRole) ha sido registrada")
                                .setConfirmClickListener { sDialog ->
                                    sDialog.dismissWithAnimation()
                                    finish()
                                }
                                .show()
                        }
                    }
                },
                {
                    SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                        .setTitleText("¡Registro Guardado!")
                        .setContentText("Cuenta ($selectedRole) registrada con éxito")
                        .setConfirmClickListener { sDialog ->
                            sDialog.dismissWithAnimation()
                            finish()
                        }
                        .show()
                }
            )

            queue.add(request)
        }
    }

    private fun isPasswordRobust(password: String): Boolean {
        val pattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$"
        return password.matches(Regex(pattern))
    }

    private fun showError(title: String, message: String) {
        SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .show()
    }
}
