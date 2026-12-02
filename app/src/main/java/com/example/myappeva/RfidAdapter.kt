package com.example.myappeva

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class RfidAdapter(
    private var listaOriginal: List<RfidTag>,
    private val onToggleActivo: (RfidTag, Boolean) -> Unit,
    private val onEliminar: (RfidTag) -> Unit
) : RecyclerView.Adapter<RfidAdapter.RfidViewHolder>() {

    private var listaFiltrada: List<RfidTag> = listaOriginal

    inner class RfidViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgTipo: ImageView = itemView.findViewById(R.id.imgTipoRfid)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreRfid)
        val tvUid: TextView = itemView.findViewById(R.id.tvUidRfid)
        val tvTipo: TextView = itemView.findViewById(R.id.tvTipoRfid)
        val switchActivo: SwitchMaterial = itemView.findViewById(R.id.switchActivo)
        val btnEliminar: ImageButton = itemView.findViewById(R.id.btnEliminarRfid)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RfidViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rfid, parent, false)
        return RfidViewHolder(view)
    }

    override fun onBindViewHolder(holder: RfidViewHolder, position: Int) {
        val tag = listaFiltrada[position]
        holder.tvNombre.text = tag.nombre
        holder.tvUid.text = "UID: ${tag.uid}"
        holder.tvTipo.text = "Tipo: ${tag.tipo}"
        
        holder.switchActivo.setOnCheckedChangeListener(null)
        holder.switchActivo.isChecked = tag.activo

        holder.switchActivo.setOnCheckedChangeListener { _, isChecked ->
            tag.activo = isChecked
            onToggleActivo(tag, isChecked)
        }

        holder.btnEliminar.setOnClickListener {
            onEliminar(tag)
        }
    }

    override fun getItemCount(): Int = listaFiltrada.size

    fun updateData(nuevaLista: List<RfidTag>) {
        listaOriginal = nuevaLista
        listaFiltrada = nuevaLista
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        val text = query.lowercase(Locale.getDefault()).trim()
        listaFiltrada = if (text.isEmpty()) {
            listaOriginal
        } else {
            listaOriginal.filter {
                it.nombre.lowercase(Locale.getDefault()).contains(text) ||
                it.uid.lowercase(Locale.getDefault()).contains(text)
            }
        }
        notifyDataSetChanged()
    }
}
