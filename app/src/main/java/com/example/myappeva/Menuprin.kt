package com.example.myappeva

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog

class Menuprin : AppCompatActivity() {

    private lateinit var userSession: UserSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_menuprin)
        
        userSession = UserSession(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val tvRoleBadge = findViewById<TextView>(R.id.tvRoleBadge)
        val btnGestion = findViewById<Button>(R.id.btnGestionUsuarios)
        val btnGestionRfid = findViewById<Button>(R.id.btnGestionRfid)
        val btnHistorialAcceso = findViewById<Button>(R.id.btnHistorialAcceso)
        val btnSensores = findViewById<Button>(R.id.btnVerSensores)
        val btnDesarrollador = findViewById<Button>(R.id.btnDatosDesarrollador)
        val btnVolver = findViewById<ImageButton>(R.id.btnVolverMenu)

        // Mostrar badge de Rol y Usuario
        val roleText = if (userSession.isAdmin()) "ROL: ADMINISTRADOR" else "ROL: OPERADOR"
        tvRoleBadge.text = "${userSession.getUserName()} | $roleText"

        btnVolver.setOnClickListener {
            userSession.clearSession()
            finish()
        }

        btnGestion.setOnClickListener {
            if (userSession.isAdmin()) {
                val intent = Intent(this, Gestiondeusuario::class.java)
                startActivity(intent)
            } else {
                SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
                    .setTitleText("Acceso Restringido")
                    .setContentText("El CRUD de usuarios está disponible únicamente para el rol Administrador.")
                    .show()
            }
        }

        btnGestionRfid.setOnClickListener {
            val intent = Intent(this, GestionRfid::class.java)
            startActivity(intent)
        }

        btnHistorialAcceso.setOnClickListener {
            val intent = Intent(this, HistorialAcceso::class.java)
            startActivity(intent)
        }

        btnSensores.setOnClickListener {
            val intent = Intent(this, Datossensores::class.java)
            startActivity(intent)
        }

        btnDesarrollador.setOnClickListener {
            val intent = Intent(this, Datosdeldesaroyador::class.java)
            startActivity(intent)
        }
    }
}
