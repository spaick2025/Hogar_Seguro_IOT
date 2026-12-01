package cl.inacap.hogarseguro

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Formulario : AppCompatActivity() {

    private val dbUrl = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"
    private val dbRefControl by lazy {
        FirebaseDatabase.getInstance(dbUrl).getReference("HogarSeguro/control")
    }

    private lateinit var swFormEncendido: SwitchMaterial
    private lateinit var etTempMax: TextInputEditText
    private lateinit var etTempMin: TextInputEditText
    private lateinit var swSensorDht: SwitchMaterial
    private lateinit var swSensorPir: SwitchMaterial
    private lateinit var swSensorIr: SwitchMaterial
    private lateinit var swSensorLdr: SwitchMaterial
    private lateinit var swAlertaBuzzer: SwitchMaterial
    private lateinit var swAlertaLed: SwitchMaterial
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_formulario)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val btnBackFormulario = findViewById<ImageButton>(R.id.btnBackFormulario)
        val btnGuardarFormulario = findViewById<Button>(R.id.btnGuardarFormulario)

        swFormEncendido = findViewById(R.id.swFormEncendido)
        etTempMax = findViewById(R.id.etTempMax)
        etTempMin = findViewById(R.id.etTempMin)
        swSensorDht = findViewById(R.id.swSensorDht)
        swSensorPir = findViewById(R.id.swSensorPir)
        swSensorIr = findViewById(R.id.swSensorIr)
        swSensorLdr = findViewById(R.id.swSensorLdr)
        swAlertaBuzzer = findViewById(R.id.swAlertaBuzzer)
        swAlertaLed = findViewById(R.id.swAlertaLed)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        bottomNavigation.selectedItemId = R.id.nav_control
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_inicio -> {
                    val intent = Intent(this, Menu::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_sensores -> {
                    val intent = Intent(this, Listado::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_control -> true
                R.id.nav_perfil -> {
                    val intent = Intent(this, Perfil::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }

        btnBackFormulario.setOnClickListener {
            finish()
        }

        dbRefControl.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                swFormEncendido.isChecked = snapshot.child("encendido").getValue(Boolean::class.java) ?: false

                val tempMax = snapshot.child("temperatura/limiteAlta").getValue(Double::class.java)
                    ?: snapshot.child("temperatura/limiteAlta").getValue(Long::class.java)?.toDouble() ?: 23.0
                val tempMin = snapshot.child("temperatura/limiteBaja").getValue(Double::class.java)
                    ?: snapshot.child("temperatura/limiteBaja").getValue(Long::class.java)?.toDouble() ?: 19.0

                etTempMax.setText(tempMax.toString())
                etTempMin.setText(tempMin.toString())

                swSensorDht.isChecked = snapshot.child("sensores/dht11").getValue(Boolean::class.java) ?: true
                swSensorPir.isChecked = snapshot.child("sensores/pir").getValue(Boolean::class.java) ?: true
                swSensorIr.isChecked = snapshot.child("sensores/ir").getValue(Boolean::class.java) ?: true
                swSensorLdr.isChecked = snapshot.child("sensores/ldr").getValue(Boolean::class.java) ?: true

                swAlertaBuzzer.isChecked = snapshot.child("alertas/buzzer").getValue(Boolean::class.java) ?: true
                swAlertaLed.isChecked = snapshot.child("alertas/led").getValue(Boolean::class.java) ?: true
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@Formulario, "Error al cargar configuración: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })

        btnGuardarFormulario.setOnClickListener {
            val maxStr = etTempMax.text.toString().trim().replace(',', '.')
            val minStr = etTempMin.text.toString().trim().replace(',', '.')

            val maxVal = maxStr.toDoubleOrNull()
            val minVal = minStr.toDoubleOrNull()

            if (maxVal == null) {
                etTempMax.error = "Ingrese un límite máximo válido"
                etTempMax.requestFocus()
                return@setOnClickListener
            }

            if (minVal == null) {
                etTempMin.error = "Ingrese un límite mínimo válido"
                etTempMin.requestFocus()
                return@setOnClickListener
            }

            if (minVal >= maxVal) {
                etTempMin.error = "El límite mínimo debe ser menor al máximo"
                etTempMin.requestFocus()
                return@setOnClickListener
            }

            val controlMap = hashMapOf<String, Any>(
                "encendido" to swFormEncendido.isChecked,
                "temperatura/limiteAlta" to maxVal,
                "temperatura/limiteBaja" to minVal,
                "sensores/dht11" to swSensorDht.isChecked,
                "sensores/pir" to swSensorPir.isChecked,
                "sensores/ir" to swSensorIr.isChecked,
                "sensores/ldr" to swSensorLdr.isChecked,
                "alertas/buzzer" to swAlertaBuzzer.isChecked,
                "alertas/led" to swAlertaLed.isChecked
            )

            btnGuardarFormulario.isEnabled = false

            dbRefControl.updateChildren(controlMap).addOnCompleteListener { task ->
                btnGuardarFormulario.isEnabled = true
                if (task.isSuccessful) {
                    Toast.makeText(this, "Parámetros actualizados y enviados a ESP32", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this, "Error al guardar en Firebase: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::bottomNavigation.isInitialized) {
            bottomNavigation.selectedItemId = R.id.nav_control
        }
    }
}