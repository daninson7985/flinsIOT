package com.example.myappeva

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.DefaultRetryPolicy
import com.android.volley.NoConnectionError
import com.android.volley.ParseError
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.TimeoutError
import com.android.volley.VolleyError
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import org.json.JSONObject
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Historial de accesos del condominio.
 *
 * - Lee los eventos reales desde eventos.php?accion=listar y se refresca cada 3 s
 *   mientras la pantalla está visible.
 * - Los botones Permitir/Denegar envían un comando a comando.php, que la NodeMCU
 *   consulta cada 1,5 s para abrir la barrera (aro verde) o rechazar (aro rojo).
 */
class HistorialAcceso : AppCompatActivity() {

    companion object {
        private const val BASE_URL = "http://34.193.103.118"
        private const val URL_EVENTOS = "$BASE_URL/eventos.php?accion=listar"
        private const val URL_COMANDO = "$BASE_URL/comando.php"

        private const val TAG_VOLLEY = "HistorialAcceso"
        private const val INTERVALO_REFRESCO_MS = 3000L
        private const val ESPERA_TRAS_COMANDO_MS = 2500L
        private const val UID_MANUAL = "MANUAL-APP"
    }

    private lateinit var adapter: EventoAccesoAdapter
    private lateinit var queue: RequestQueue
    private val listaEventos = mutableListOf<EventoAcceso>()

    private val handler = Handler(Looper.getMainLooper())
    private var cargando = false
    private var errorConexionMostrado = false

    private val refrescoPeriodico = object : Runnable {
        override fun run() {
            cargarHistorial()
            handler.postDelayed(this, INTERVALO_REFRESCO_MS)
        }
    }

    private val refrescoTrasComando = Runnable { cargarHistorial() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_historial_acceso)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        queue = Volley.newRequestQueue(this)

        findViewById<ImageButton>(R.id.btnVolverHistorial).setOnClickListener {
            finish()
        }

        val rvHistorial = findViewById<RecyclerView>(R.id.rvHistorialAcceso)
        rvHistorial.layoutManager = LinearLayoutManager(this)

        adapter = EventoAccesoAdapter(
            listaEventos = listaEventos.toList(),
            onPermitir = { evento -> enviarComando("PERMITIR", uidDeEvento(evento)) },
            onDenegar = { evento -> enviarComando("DENEGAR", uidDeEvento(evento)) }
        )
        rvHistorial.adapter = adapter

        findViewById<Button>(R.id.btnPermitirGlobal).setOnClickListener {
            enviarComando("PERMITIR", UID_MANUAL)
        }

        findViewById<Button>(R.id.btnDenegarGlobal).setOnClickListener {
            enviarComando("DENEGAR", UID_MANUAL)
        }
    }

    override fun onResume() {
        super.onResume()
        // Carga inmediata y luego cada 3 s mientras la pantalla esté visible
        handler.removeCallbacks(refrescoPeriodico)
        handler.post(refrescoPeriodico)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(refrescoPeriodico)
        handler.removeCallbacks(refrescoTrasComando)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        queue.cancelAll(TAG_VOLLEY)
    }

    // ---------------------------------------------------------------------
    // Carga de eventos reales desde el servidor
    // ---------------------------------------------------------------------

    private fun cargarHistorial() {
        if (cargando) return // evita acumular peticiones si el servidor responde lento
        cargando = true

        val request = JsonArrayRequest(
            Request.Method.GET, URL_EVENTOS, null,
            { response ->
                cargando = false
                errorConexionMostrado = false
                listaEventos.clear()
                listaEventos.addAll(parsearEventos(response))
                adapter.updateData(listaEventos.toList())
            },
            { error ->
                cargando = false
                error.printStackTrace()
                // Mostrar el aviso una sola vez, no cada 3 s
                if (!errorConexionMostrado && puedeMostrarDialogo()) {
                    errorConexionMostrado = true
                    SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                        .setTitleText("Error de Conexión")
                        .setContentText("No se pudo cargar el historial desde AWS.\n${describirError(error)}\nSe reintentará automáticamente.")
                        .show()
                }
            }
        )
        request.setShouldCache(false)
        request.retryPolicy = DefaultRetryPolicy(5000, 0, 1f)
        request.tag = TAG_VOLLEY
        queue.add(request)
    }

    private fun parsearEventos(response: JSONArray): List<EventoAcceso> {
        val eventos = mutableListOf<EventoAcceso>()
        for (i in 0 until response.length()) {
            val obj = response.optJSONObject(i) ?: continue
            val uid = textoONulo(obj, "uid") ?: UID_MANUAL
            val nombre = textoONulo(obj, "nombre") ?: nombrePorDefecto(uid)
            val tipoEvento = textoONulo(obj, "tipo_evento") ?: ""
            val resultado = (textoONulo(obj, "resultado") ?: "PENDIENTE").uppercase()

            eventos.add(
                EventoAcceso(
                    id = obj.optInt("id", i + 1),
                    uidRfid = uid,
                    usuarioNombre = nombre,
                    fechaHora = formatearFecha(textoONulo(obj, "fecha_hora") ?: ""),
                    estado = resultado,
                    detalle = textoTipoEvento(tipoEvento)
                )
            )
        }
        return eventos
    }

    /** Devuelve el valor como texto, o null si no existe, es JSON null o está vacío. */
    private fun textoONulo(obj: JSONObject, campo: String): String? {
        if (!obj.has(campo) || obj.isNull(campo)) return null
        val valor = obj.optString(campo, "").trim()
        return valor.ifEmpty { null }
    }

    private fun nombrePorDefecto(uid: String): String =
        if (uid == UID_MANUAL) "Control desde la App" else "Tarjeta no registrada"

    private fun textoTipoEvento(tipo: String): String = when (tipo.uppercase()) {
        "ACCESO_VALIDO" -> "Acceso válido con tarjeta RFID"
        "ACCESO_RECHAZADO" -> "Acceso rechazado: tarjeta no autorizada"
        "APERTURA_MANUAL" -> "Apertura manual desde la App"
        "CIERRE_MANUAL" -> "Cierre manual desde la App"
        "" -> "Evento de acceso"
        else -> tipo.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }

    /** Convierte "2026-12-02 14:30:00" (MySQL) a "02 diciembre 2026, 02:30:00 p. m.". */
    private fun formatearFecha(fechaServidor: String): String {
        if (fechaServidor.isEmpty()) return ""
        return try {
            val entrada = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val salida = SimpleDateFormat("dd MMMM yyyy, hh:mm:ss a", Locale.forLanguageTag("es-ES"))
            val fecha = entrada.parse(fechaServidor) ?: return fechaServidor
            salida.format(fecha)
        } catch (_: ParseException) {
            fechaServidor
        }
    }

    // ---------------------------------------------------------------------
    // Comandos Permitir / Denegar hacia la NodeMCU (vía comando.php)
    // ---------------------------------------------------------------------

    private fun uidDeEvento(evento: EventoAcceso): String =
        evento.uidRfid.trim().ifEmpty { UID_MANUAL }

    private fun enviarComando(cmd: String, uid: String) {
        val permitir = cmd == "PERMITIR"
        val url = "$URL_COMANDO?accion=enviar&cmd=$cmd&uid=${Uri.encode(uid)}"

        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                if (!puedeMostrarDialogo()) return@JsonObjectRequest
                if (response.optString("estado") == "1") {
                    val destino = if (uid == UID_MANUAL) "control manual" else "UID $uid"
                    SweetAlertDialog(this, if (permitir) SweetAlertDialog.SUCCESS_TYPE else SweetAlertDialog.ERROR_TYPE)
                        .setTitleText(if (permitir) "Acceso Permitido" else "Acceso Denegado")
                        .setContentText(
                            if (permitir) "Comando enviado ($destino).\nLa barrera se abrirá en unos segundos."
                            else "Comando enviado ($destino).\nEl aro LED se pondrá en rojo."
                        )
                        .show()
                    // La ESP lee el comando cada 1,5 s y registra el evento; refrescamos después
                    handler.removeCallbacks(refrescoTrasComando)
                    handler.postDelayed(refrescoTrasComando, ESPERA_TRAS_COMANDO_MS)
                } else {
                    SweetAlertDialog(this, SweetAlertDialog.WARNING_TYPE)
                        .setTitleText("Comando no registrado")
                        .setContentText("El servidor no confirmó el comando $cmd. Intenta nuevamente.")
                        .show()
                }
            },
            { error ->
                error.printStackTrace()
                if (!puedeMostrarDialogo()) return@JsonObjectRequest
                SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                    .setTitleText("Error de Conexión")
                    .setContentText("No se pudo enviar el comando a AWS")
                    .show()
            }
        )
        request.setShouldCache(false)
        // Sin reintentos: un reintento podría enviar el comando dos veces a la barrera
        request.retryPolicy = DefaultRetryPolicy(5000, 0, 1f)
        request.tag = TAG_VOLLEY
        queue.add(request)

        Toast.makeText(this, "Enviando comando $cmd…", Toast.LENGTH_SHORT).show()
    }

    private fun puedeMostrarDialogo(): Boolean = !isFinishing && !isDestroyed

    /** Explica la causa del fallo para poder diagnosticar el servidor. */
    private fun describirError(error: VolleyError): String {
        val codigo = error.networkResponse?.statusCode
        val cuerpo = error.networkResponse?.data
            ?.let { String(it, Charsets.UTF_8).trim().take(120) }
            .orEmpty()
        return when {
            error is TimeoutError -> "Causa: el servidor no respondió a tiempo."
            error is NoConnectionError -> "Causa: sin conexión a internet o servidor inaccesible."
            codigo == 404 -> "Causa: HTTP 404, eventos.php no existe en el servidor."
            codigo != null -> "Causa: HTTP $codigo. $cuerpo"
            error is ParseError -> "Causa: eventos.php no devolvió una lista JSON válida (revisa errores de PHP o la tabla eventos_acceso)."
            else -> "Causa: ${error.javaClass.simpleName} ${error.message.orEmpty()}"
        }
    }
}
