package com.example.myappeva

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class EventoAccesoAdapter(
    private var listaEventos: List<EventoAcceso>,
    private val onPermitir: (EventoAcceso) -> Unit,
    private val onDenegar: (EventoAcceso) -> Unit
) : RecyclerView.Adapter<EventoAccesoAdapter.EventoViewHolder>() {

    inner class EventoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgEstado: ImageView = itemView.findViewById(R.id.imgEstadoEvento)
        val tvUsuario: TextView = itemView.findViewById(R.id.tvUsuarioEvento)
        val tvFechaHora: TextView = itemView.findViewById(R.id.tvFechaHoraEvento)
        val tvDetalle: TextView = itemView.findViewById(R.id.tvDetalleEvento)
        val tvEstadoTag: TextView = itemView.findViewById(R.id.tvEstadoTag)
        val btnPermitir: Button = itemView.findViewById(R.id.btnPermitirItem)
        val btnDenegar: Button = itemView.findViewById(R.id.btnDenegarItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_evento_acceso, parent, false)
        return EventoViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventoViewHolder, position: Int) {
        val evento = listaEventos[position]
        holder.tvUsuario.text = "${evento.usuarioNombre} (${evento.uidRfid})"
        holder.tvFechaHora.text = evento.fechaHora
        holder.tvDetalle.text = if (evento.detalle.isNotEmpty()) evento.detalle else "Intento de acceso RFID"
        holder.tvEstadoTag.text = evento.estado

        when (evento.estado.uppercase()) {
            "PERMITIDO" -> {
                holder.tvEstadoTag.setBackgroundColor(Color.parseColor("#4CAF50"))
                holder.imgEstado.setColorFilter(Color.parseColor("#2E7D32"))
            }
            "DENEGADO" -> {
                holder.tvEstadoTag.setBackgroundColor(Color.parseColor("#E53935"))
                holder.imgEstado.setColorFilter(Color.parseColor("#C62828"))
            }
            else -> { // PENDIENTE
                holder.tvEstadoTag.setBackgroundColor(Color.parseColor("#FB8C00"))
                holder.imgEstado.setColorFilter(Color.parseColor("#EF6C00"))
            }
        }

        holder.btnPermitir.setOnClickListener {
            onPermitir(evento)
        }

        holder.btnDenegar.setOnClickListener {
            onDenegar(evento)
        }
    }

    override fun getItemCount(): Int = listaEventos.size

    fun updateData(nuevaLista: List<EventoAcceso>) {
        listaEventos = nuevaLista
        notifyDataSetChanged()
    }
}
