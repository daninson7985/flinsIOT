package com.example.myappeva

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import java.util.Locale

class Recuperacontra : AppCompatActivity() {

    private var countDownTimer: CountDownTimer? = null
    private var currentEmail: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recuperacontra)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverRecu).setOnClickListener {
            finish()
        }

        val layoutEmailSection = findViewById<LinearLayout>(R.id.layoutEmailSection)
        val layoutCodeSection = findViewById<LinearLayout>(R.id.layoutCodeSection)
        val etEmail = findViewById<EditText>(R.id.etEmailRecuperar)
        val btnRecuperar = findViewById<Button>(R.id.btnRecuperar)

        val etCodigo = findViewById<EditText>(R.id.etCodigoRecuperacion)
        val btnVerificar = findViewById<Button>(R.id.btnVerificarCodigo)
        val btnReenviar = findViewById<Button>(R.id.btnReenviarCodigo)
        val tvTimer = findViewById<TextView>(R.id.tvTimer)

        btnRecuperar.setOnClickListener {
            val email = etEmail.text.toString().trim()

            if (email.isEmpty()) {
                showError("Error", "El campo de correo no puede estar vacío")
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Formato inválido", "Por favor, ingresa un correo electrónico válido")
                return@setOnClickListener
            }

            currentEmail = email
            sendRecoveryCodeAndLock(email, layoutEmailSection, layoutCodeSection, tvTimer)
        }

        btnVerificar.setOnClickListener {
            val code = etCodigo.text.toString().trim()
            if (code.length != 6) {
                showError("Código incompleto", "Por favor, ingresa el código de 6 dígitos enviado a tu correo")
                return@setOnClickListener
            }

            val url = "http://34.193.103.118/verificar_codigo.php?correo=$currentEmail&codigo=$code"
            val queue = Volley.newRequestQueue(this)

            val request = JsonObjectRequest(
                Request.Method.GET, url, null,
                { response ->
                    when (response.optString("estado", "3")) {
                        "0" -> {
                            countDownTimer?.cancel()
                            SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                                .setTitleText("¡Código verificado!")
                                .setContentText("Proceda a crear su nueva contraseña.")
                                .setConfirmClickListener { sDialog ->
                                    sDialog.dismissWithAnimation()
                                    val intent = Intent(this, Creacontra::class.java).apply {
                                        putExtra("email", currentEmail)
                                    }
                                    startActivity(intent)
                                    finish()
                                }
                                .show()
                        }
                        "1" -> showError("Código expirado", "El código ha expirado (más de 1 minuto). Solicite uno nuevo.")
                        "2" -> showError("Código incorrecto", "El código ingresado no es válido.")
                        else -> showError("Error", "Usuario no encontrado.")
                    }
                },
                {
                    showError("Error de conexión", "No se pudo verificar el código con AWS.")
                }
            )
            queue.add(request)
        }

        btnReenviar.setOnClickListener {
            sendRecoveryCodeAndLock(currentEmail, layoutEmailSection, layoutCodeSection, tvTimer)
        }
    }

    private fun sendRecoveryCodeAndLock(email: String, emailSection: View, codeSection: View, tvTimer: TextView) {
        val loadingDialog = SweetAlertDialog(this, SweetAlertDialog.PROGRESS_TYPE).apply {
            titleText = "Enviando correo..."
            setCancelable(false)
            show()
        }

        val url = "http://34.193.103.118/enviar.php?correo=$email"
        val queue = Volley.newRequestQueue(this)

        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                loadingDialog.dismissWithAnimation()
                when (response.optString("estado", "0")) {
                    "1" -> {
                        emailSection.visibility = View.GONE
                        codeSection.visibility = View.VISIBLE

                        countDownTimer?.cancel()
                        countDownTimer = object : CountDownTimer(60000, 1000) {
                            override fun onTick(millisUntilFinished: Long) {
                                val seconds = millisUntilFinished / 1000
                                tvTimer.text = String.format(Locale.getDefault(), "Tiempo restante: 00:%02d", seconds)
                            }

                            override fun onFinish() {
                                tvTimer.text = "Tiempo agotado. Solicite un nuevo código."
                                showError("Expirado", "El código de recuperación ha expirado.")
                            }
                        }.start()

                        SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
                            .setTitleText("Código enviado")
                            .setContentText("Revisa la bandeja de entrada de $email (código de 6 dígitos).")
                            .show()
                    }
                    "2" -> showError("Correo no encontrado", "Este correo electrónico no está registrado en el sistema.")
                    else -> showError("Error al enviar", response.optString("error", "No se pudo enviar el correo."))
                }
            },
            {
                loadingDialog.dismissWithAnimation()
                showError("Error de conexión", "No se pudo conectar con el servidor AWS.")
            }
        )
        queue.add(request)
    }

    private fun showError(title: String, message: String) {
        SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}