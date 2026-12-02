package com.example.myappeva

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.pedant.SweetAlert.SweetAlertDialog
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.floatingactionbutton.FloatingActionButton

class Listadousuario : AppCompatActivity() {

    private lateinit var adapter: UserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_listadousuario)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageButton>(R.id.btnVolverListado).setOnClickListener {
            finish()
        }

        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddUser)
        fabAdd.setOnClickListener {
            startActivity(Intent(this, Registrousuario::class.java))
        }

        val rvUsuarios = findViewById<RecyclerView>(R.id.rvUsuarios)
        rvUsuarios.layoutManager = LinearLayoutManager(this)

        adapter = UserAdapter(emptyList()) { user ->
            val intent = Intent(this, Modificarusuarios::class.java).apply {
                putExtra("USER_ID", user.id)
                putExtra("USER_NOMBRE", user.nombre)
                putExtra("USER_APELLIDOS", user.apellidos)
                putExtra("USER_EMAIL", user.email)
            }
            startActivity(intent)
        }
        rvUsuarios.adapter = adapter

        val svBuscar = findViewById<SearchView>(R.id.svBuscar)
        svBuscar.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                adapter.filter(newText ?: "")
                return true
            }
        })

        cargarUsuariosDesdeAWS()
    }

    override fun onResume() {
        super.onResume()
        cargarUsuariosDesdeAWS()
    }

    private fun cargarUsuariosDesdeAWS() {
        val url = "http://34.193.103.118/listar_usuarios.php"
        val queue = Volley.newRequestQueue(this)

        val request = JsonArrayRequest(
            Request.Method.GET, url, null,
            { response ->
                val lista = mutableListOf<User>()
                for (i in 0 until response.length()) {
                    val obj = response.getJSONObject(i)
                    val user = User(
                        id = obj.optInt("id", 0),
                        nombre = obj.optString("nombre", ""),
                        apellidos = obj.optString("apellidos", ""),
                        email = obj.optString("email", ""),
                        password = obj.optString("password", "")
                    )
                    lista.add(user)
                }
                adapter.updateData(lista)
            },
            {
                SweetAlertDialog(this, SweetAlertDialog.ERROR_TYPE)
                    .setTitleText("Error de conexión")
                    .setContentText("No se pudo cargar la lista de usuarios desde AWS")
                    .show()
            }
        )

        queue.add(request)
    }
}