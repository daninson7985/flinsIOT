package com.example.myappeva

import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HistorialAcceso : AppCompatActivity() {

    private lateinit var adapter: EventoAccesoAdapter
    private val listaEventos = mutableListOf<EventoAcceso>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_historial_acceso)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverHistorial).setOnClickListener {
            finish()
        }

        val rvHistorial = findViewById<RecyclerView>(R.id.rvHistorialAcceso)
        rvHistorial.layoutManager = LinearLayoutManager(this)

        adapter = EventoAccesoAdapter(
            listaEventos = listaEventos,
            onPermitir = { evento ->
                procesarAcceso(evento, true)
            },
            onDenegar = { evento ->
                procesarAcceso(evento, false)
            }
        )
        rvHistorial.adapter = adapter

        findViewById<Button>(R.id.btnPermitirGlobal).setOnClickListener {
            ejecutarControlBarrera("ABIERTA", "Acceso Permitido Manualmente")
        }

        findViewById<Button>(R.id.btnDenegarGlobal).setOnClickListener {
            ejecutarControlBarrera("CERRADA", "Acceso Denegado Manualmente")
        }

        cargarHistorial()
    }

    private fun cargarHistorial() {
        val now = obtenerFechaHoraActual()
        if (listaEventos.isEmpty()) {
            listaEventos.addAll(
                listOf(
                    EventoAcceso(1, "0A:1B:2C:3D", "Diluc Ragnvindr", now, "PERMITIDO", "Lectura Tarjeta RFID Principal"),
                    EventoAcceso(2, "9F:8E:7D:6C", "Jean Gunnhildr", now, "PERMITIDO", "Lectura Llavero RFID Operador"),
                    EventoAcceso(3, "12:34:56:78", "Visitante Desconocido", now, "PENDIENTE", "Solicitud de Acceso Externa"),
                    EventoAcceso(4, "FF:EE:DD:CC", "Acceso No Autorizado", now, "DENEGADO", "UID RFID Desconocido")
                )
            )
        }
        adapter.updateData(listaEventos)
    }

    private fun procesarAcceso(evento: EventoAcceso, permitir: Boolean) {
        val accionBarrera = if (permitir) "ABIERTA" else "CERRADA"
        val nuevoEstado = if (permitir) "PERMITIDO" else "DENEGADO"

        evento.estado = nuevoEstado

        val url = "http://34.193.103.118/control_barrera.php?accion=$accionBarrera&temp=24.5&hum=60"
        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { }, { }
        )
        queue.add(request)

        adapter.updateData(listaEventos)

        SweetAlertDialog(this, if (permitir) SweetAlertDialog.SUCCESS_TYPE else SweetAlertDialog.ERROR_TYPE)
            .setTitleText(if (permitir) "Acceso Permitido" else "Acceso Denegado")
            .setContentText("El acceso para ${evento.usuarioNombre} fue registrado como $nuevoEstado.")
            .show()
    }

    private fun ejecutarControlBarrera(accion: String, mensaje: String) {
        val url = "http://34.193.103.118/control_barrera.php?accion=$accion&temp=24.5&hum=60"
        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            {
                val esPermitido = (accion == "ABIERTA")
                val nuevoEvento = EventoAcceso(
                    id = listaEventos.size + 1,
                    uidRfid = "MANUAL-APP",
                    usuarioNombre = UserSession(this).getUserName(),
                    fechaHora = obtenerFechaHoraActual(),
                    estado = if (esPermitido) "PERMITIDO" else "DENEGADO",
                    detalle = mensaje
                )
                listaEventos.add(0, nuevoEvento)
                adapter.updateData(listaEventos)

                SweetAlertDialog(this, if (esPermitido) SweetAlertDialog.SUCCESS_TYPE else SweetAlertDialog.ERROR_TYPE)
                    .setTitleText(if (esPermitido) "Acceso Permitido" else "Acceso Denegado")
                    .setContentText("Comando enviado a AWS: Barrera $accion")
                    .show()
            },
            {
                SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                    .setTitleText("Error de Conexión")
                    .setContentText("No se pudo enviar el comando a AWS")
                    .show()
            }
        )
        queue.add(request)
    }

    private fun obtenerFechaHoraActual(): String {
        val c = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd MMMM yyyy, hh:mm:ss a", Locale("es", "ES"))
        return sdf.format(c.time)
    }
}
