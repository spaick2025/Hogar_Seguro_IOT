package cl.inacap.hogarseguro

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Menu : AppCompatActivity() {

    private val dbUrl = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"
    private val database by lazy { FirebaseDatabase.getInstance(dbUrl) }
    private val encendidoRef: DatabaseReference by lazy {
        database.getReference("HogarSeguro/control/encendido")
    }

    private lateinit var tvMasterStatus: TextView
    private lateinit var swMasterPower: SwitchMaterial
    private lateinit var bottomNavigation: BottomNavigationView
    private var isUpdatingFromDb = false
    private var encendidoListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_menu)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        tvMasterStatus = findViewById(R.id.tvMasterStatus)
        swMasterPower = findViewById(R.id.swMasterPower)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        val cardPerfil = findViewById<MaterialCardView>(R.id.cardPerfil)
        val cardSensores = findViewById<MaterialCardView>(R.id.cardSensores)
        val cardFormulario = findViewById<MaterialCardView>(R.id.cardFormulario)
        val btnCerrarSesion = findViewById<Button>(R.id.btnCerrarSesion)

        bottomNavigation.selectedItemId = R.id.nav_inicio
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> true
                R.id.nav_sensores -> {
                    val intent = Intent(this, Listado::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_control -> {
                    val intent = Intent(this, Formulario::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_perfil -> {
                    val intent = Intent(this, Perfil::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }

        encendidoListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val encendido = snapshot.getValue(Boolean::class.java) ?: false
                isUpdatingFromDb = true
                swMasterPower.isChecked = encendido
                actualizarUiEstado(encendido)
                isUpdatingFromDb = false
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Menu, "Error al leer Firebase: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }
        encendidoRef.addValueEventListener(encendidoListener!!)

        swMasterPower.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingFromDb) {
                encendidoRef.setValue(isChecked)
                actualizarUiEstado(isChecked)
            }
        }

        cardPerfil.setOnClickListener {
            val intent = Intent(this, Perfil::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        cardSensores.setOnClickListener {
            val intent = Intent(this, Listado::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        cardFormulario.setOnClickListener {
            val intent = Intent(this, Formulario::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        btnCerrarSesion.setOnClickListener {
            val controlRef = database.getReference("HogarSeguro/control")
            controlRef.child("usuario").setValue("")
            controlRef.child("mostrarBienvenida").setValue(false)

            FirebaseAuth.getInstance().signOut()
            Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, Principal::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::bottomNavigation.isInitialized) {
            bottomNavigation.selectedItemId = R.id.nav_inicio
        }
    }

    override fun onDestroy() {
        encendidoListener?.let { encendidoRef.removeEventListener(it) }
        super.onDestroy()
    }

    private fun actualizarUiEstado(activo: Boolean) {
        if (activo) {
            tvMasterStatus.text = "SISTEMA ACTIVO (ONLINE)"
            tvMasterStatus.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            tvMasterStatus.text = "SISTEMA DESACTIVADO (OFF)"
            tvMasterStatus.setTextColor(Color.parseColor("#C62828"))
        }
    }
}