package cl.inacap.hogarseguro

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Listado : AppCompatActivity() {

    private val dbUrl = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"
    private val dbRefSensores by lazy {
        FirebaseDatabase.getInstance(dbUrl).getReference("HogarSeguro/sensores")
    }
    private val dbRefControlTemp by lazy {
        FirebaseDatabase.getInstance(dbUrl).getReference("HogarSeguro/control/temperatura")
    }

    private lateinit var tvTemperatura: TextView
    private lateinit var tvHumedad: TextView
    private lateinit var tvAlertaTempStatus: TextView
    private lateinit var tvPirStatus: TextView
    private lateinit var ivPirIndicator: ImageView
    private lateinit var tvIrStatus: TextView
    private lateinit var ivIrIndicator: ImageView
    private lateinit var tvLdrStatus: TextView
    private lateinit var ivLdrIndicator: ImageView
    private lateinit var tvLastUpdate: TextView
    private lateinit var bottomNavigation: BottomNavigationView

    private var tempMaxConfig = 23.0
    private var tempMinConfig = 19.0
    private var currentTemp = 0.0

    private var tempListener: ValueEventListener? = null
    private var sensoresListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_listado)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val btnBackListado = findViewById<ImageButton>(R.id.btnBackListado)
        tvTemperatura = findViewById(R.id.tvTemperatura)
        tvHumedad = findViewById(R.id.tvHumedad)
        tvAlertaTempStatus = findViewById(R.id.tvAlertaTempStatus)
        tvPirStatus = findViewById(R.id.tvPirStatus)
        ivPirIndicator = findViewById(R.id.ivPirIndicator)
        tvIrStatus = findViewById(R.id.tvIrStatus)
        ivIrIndicator = findViewById(R.id.ivIrIndicator)
        tvLdrStatus = findViewById(R.id.tvLdrStatus)
        ivLdrIndicator = findViewById(R.id.ivLdrIndicator)
        tvLastUpdate = findViewById(R.id.tvLastUpdate)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        bottomNavigation.selectedItemId = R.id.nav_sensores
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    val intent = Intent(this, Menu::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_sensores -> true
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

        btnBackListado.setOnClickListener {
            finish()
        }

        tempListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val alta = snapshot.child("limiteAlta").getValue(Double::class.java)
                    ?: snapshot.child("limiteAlta").getValue(Long::class.java)?.toDouble()
                val baja = snapshot.child("limiteBaja").getValue(Double::class.java)
                    ?: snapshot.child("limiteBaja").getValue(Long::class.java)?.toDouble()

                if (alta != null) tempMaxConfig = alta
                if (baja != null) tempMinConfig = baja

                evaluarTemperatura(currentTemp)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        dbRefControlTemp.addValueEventListener(tempListener!!)

        sensoresListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val tempVal = snapshot.child("temperatura").getValue(Double::class.java)
                    ?: snapshot.child("temperatura").getValue(Long::class.java)?.toDouble() ?: 0.0
                currentTemp = tempVal
                tvTemperatura.text = String.format(Locale.getDefault(), "%.1f °C", tempVal)

                val humVal = snapshot.child("humedad").getValue(Double::class.java)
                    ?: snapshot.child("humedad").getValue(Long::class.java)?.toDouble() ?: 0.0
                tvHumedad.text = String.format(Locale.getDefault(), "%.0f %%", humVal)

                val movVal = snapshot.child("movimiento").getValue(Boolean::class.java) ?: false
                if (movVal) {
                    tvPirStatus.text = "¡MOVIMIENTO DETECTADO!"
                    tvPirStatus.setTextColor(Color.parseColor("#C62828"))
                } else {
                    tvPirStatus.text = "Sin movimiento (Normal)"
                    tvPirStatus.setTextColor(Color.parseColor("#757575"))
                }

                val obsVal = snapshot.child("obstaculo").getValue(Boolean::class.java) ?: false
                if (obsVal) {
                    tvIrStatus.text = "¡OBSTÁCULO DETECTADO!"
                    tvIrStatus.setTextColor(Color.parseColor("#C62828"))
                } else {
                    tvIrStatus.text = "Vía Libre (Sin obstáculo)"
                    tvIrStatus.setTextColor(Color.parseColor("#757575"))
                }

                val oscVal = snapshot.child("oscuridad").getValue(Boolean::class.java) ?: false
                if (oscVal) {
                    tvLdrStatus.text = "Ambiente Oscuro (Noche/Tapa)"
                    tvLdrStatus.setTextColor(Color.parseColor("#1565C0"))
                } else {
                    tvLdrStatus.text = "Ambiente Iluminado (Luz)"
                    tvLdrStatus.setTextColor(Color.parseColor("#757575"))
                }

                evaluarTemperatura(tempVal)

                val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                tvLastUpdate.text = "Última actualización ESP32: ${timeFormat.format(Date())}"
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Listado, "Error al cargar datos: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }
        dbRefSensores.addValueEventListener(sensoresListener!!)
    }

    override fun onResume() {
        super.onResume()
        if (::bottomNavigation.isInitialized) {
            bottomNavigation.selectedItemId = R.id.nav_sensores
        }
    }

    override fun onDestroy() {
        tempListener?.let { dbRefControlTemp.removeEventListener(it) }
        sensoresListener?.let { dbRefSensores.removeEventListener(it) }
        super.onDestroy()
    }

    private fun evaluarTemperatura(temp: Double) {
        when {
            temp > tempMaxConfig -> {
                tvAlertaTempStatus.text = String.format(Locale.getDefault(), "⚠️ ALERTA: Temp. ALTA (%.1f°C > Max: %.0f°C)", temp, tempMaxConfig)
                tvAlertaTempStatus.setTextColor(Color.parseColor("#D32F2F"))
            }
            temp < tempMinConfig -> {
                tvAlertaTempStatus.text = String.format(Locale.getDefault(), "❄️ ALERTA: Temp. BAJA (%.1f°C < Min: %.0f°C)", temp, tempMinConfig)
                tvAlertaTempStatus.setTextColor(Color.parseColor("#0288D1"))
            }
            else -> {
                tvAlertaTempStatus.text = "Temperatura dentro de rango normal"
                tvAlertaTempStatus.setTextColor(Color.parseColor("#2E7D32"))
            }
        }
    }
}