package com.example.myappeva

import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.floatingactionbutton.FloatingActionButton

class GestionRfid : AppCompatActivity() {

    private lateinit var adapter: RfidAdapter
    private val listaRfid = mutableListOf<RfidTag>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_gestion_rfid)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverRfid).setOnClickListener {
            finish()
        }

        val rvRfid = findViewById<RecyclerView>(R.id.rvRfid)
        rvRfid.layoutManager = LinearLayoutManager(this)

        adapter = RfidAdapter(
            listaOriginal = listaRfid,
            onToggleActivo = { tag, isChecked ->
                cambiarEstadoRfid(tag, isChecked)
            },
            onEliminar = { tag ->
                confirmarEliminarRfid(tag)
            }
        )
        rvRfid.adapter = adapter

        val svBuscar = findViewById<SearchView>(R.id.svBuscarRfid)
        svBuscar.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                adapter.filter(newText ?: "")
                return true
            }
        })

        findViewById<FloatingActionButton>(R.id.fabAddRfid).setOnClickListener {
            mostrarDialogoNuevoRfid()
        }

        cargarDatosRfid()
    }

    private fun cargarDatosRfid() {
        val url = "http://34.193.103.118/rfid.php"
        val queue = Volley.newRequestQueue(this)

        val request = JsonArrayRequest(
            Request.Method.GET, url, null,
            { response ->
                listaRfid.clear()
                for (i in 0 until response.length()) {
                    val obj = response.getJSONObject(i)
                    val tag = RfidTag(
                        id = obj.optInt("id", i + 1),
                        uid = obj.optString("uid", "00:00:00:00"),
                        nombre = obj.optString("nombre", "Dispositivo RFID"),
                        tipo = obj.optString("tipo", "Tarjeta"),
                        activo = obj.optBoolean("activo", true),
                        fechaRegistro = obj.optString("fecha", "")
                    )
                    listaRfid.add(tag)
                }
                adapter.updateData(listaRfid)
            },
            {
                // Cargar datos por defecto en caso de no haber servidor RFID configurado
                if (listaRfid.isEmpty()) {
                    listaRfid.addAll(
                        listOf(
                            RfidTag(1, "0A:1B:2C:3D", "Tarjeta Principal Admin", "Tarjeta", true),
                            RfidTag(2, "9F:8E:7D:6C", "Llavero Operador Puerta", "Llavero", true),
                            RfidTag(3, "12:34:56:78", "Tarjeta Visitante 01", "Tarjeta", false)
                        )
                    )
                }
                adapter.updateData(listaRfid)
            }
        )
        queue.add(request)
    }

    private fun mostrarDialogoNuevoRfid() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Registrar nuevo RFID")

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val etUid = EditText(this).apply {
            hint = "Código UID (ej. A1:B2:C3:D4)"
        }
        val etNombre = EditText(this).apply {
            hint = "Nombre / Asignación"
        }

        val rgTipo = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
        }
        val rbTarjeta = RadioButton(this).apply {
            text = "Tarjeta"
            isChecked = true
        }
        val rbLlavero = RadioButton(this).apply {
            text = "Llavero"
        }
        rgTipo.addView(rbTarjeta)
        rgTipo.addView(rbLlavero)

        layout.addView(etUid)
        layout.addView(etNombre)
        layout.addView(rgTipo)

        builder.setView(layout)

        builder.setPositiveButton("Guardar") { dialog, _ ->
            val uid = etUid.text.toString().trim()
            val nombre = etNombre.text.toString().trim()
            val tipo = if (rbTarjeta.isChecked) "Tarjeta" else "Llavero"

            if (uid.isEmpty() || nombre.isEmpty()) {
                SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                    .setTitleText("Error")
                    .setContentText("UID y Nombre son obligatorios")
                    .show()
                return@setPositiveButton
            }

            guardarNuevoRfid(uid, nombre, tipo)
            dialog.dismiss()
        }

        builder.setNegativeButton("Cancelar") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun guardarNuevoRfid(uid: String, nombre: String, tipo: String) {
        val uidEncoded = Uri.encode(uid)
        val nombreEncoded = Uri.encode(nombre)
        val tipoEncoded = Uri.encode(tipo)
        val url = "http://34.193.103.118/rfid.php?accion=agregar&uid=$uidEncoded&nombre=$nombreEncoded&tipo=$tipoEncoded"

        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            {
                agregarLocalmente(uid, nombre, tipo)
            },
            {
                agregarLocalmente(uid, nombre, tipo)
            }
        )
        queue.add(request)
    }

    private fun agregarLocalmente(uid: String, nombre: String, tipo: String) {
        val nuevoTag = RfidTag(
            id = listaRfid.size + 1,
            uid = uid,
            nombre = nombre,
            tipo = tipo,
            activo = true
        )
        listaRfid.add(0, nuevoTag)
        adapter.updateData(listaRfid)

        SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
            .setTitleText("¡RFID Registrado!")
            .setContentText("El dispositivo $nombre ($uid) ha sido guardado.")
            .show()
    }

    private fun cambiarEstadoRfid(tag: RfidTag, activo: Boolean) {
        val estadoStr = if (activo) "activado" else "desactivado"
        val url = "http://34.193.103.118/rfid.php?accion=estado&uid=${Uri.encode(tag.uid)}&activo=${if (activo) 1 else 0}"

        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { }, { }
        )
        queue.add(request)

        SweetAlertDialog(this, SweetAlertDialog.SUCCESS_TYPE)
            .setTitleText("Estado actualizado")
            .setContentText("RFID ${tag.nombre} fue $estadoStr")
            .show()
    }

    private fun confirmarEliminarRfid(tag: RfidTag) {
        SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
            .setTitleText("¿Eliminar RFID?")
            .setContentText("Se eliminará permanentemente la tarjeta/llavero ${tag.nombre}")
            .setConfirmText("Eliminar")
            .setCancelText("Cancelar")
            .showCancelButton(true)
            .setConfirmClickListener { dialog ->
                val url = "http://34.193.103.118/rfid.php?accion=eliminar&uid=${Uri.encode(tag.uid)}"
                val queue = Volley.newRequestQueue(this)
                val request = JsonObjectRequest(
                    Request.Method.GET, url, null,
                    { }, { }
                )
                queue.add(request)

                listaRfid.remove(tag)
                adapter.updateData(listaRfid)

                dialog.changeAlertType(SweetAlertDialog.SUCCESS_TYPE)
                dialog.setTitleText("Eliminado")
                dialog.setContentText("Dispositivo RFID eliminado correctamente")
                dialog.showCancelButton(false)
                dialog.setConfirmClickListener { it.dismissWithAnimation() }
            }
            .show()
    }
}
