package cl.inacap.hogarseguro

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase

class Registro : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val dbUrl = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registro)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        val database = FirebaseDatabase.getInstance(dbUrl)

        val etRegNombre = findViewById<TextInputEditText>(R.id.etRegNombre)
        val etRegEmail = findViewById<TextInputEditText>(R.id.etRegEmail)
        val etRegPassword = findViewById<TextInputEditText>(R.id.etRegPassword)
        val etRegConfirmPassword = findViewById<TextInputEditText>(R.id.etRegConfirmPassword)
        val btnRegistrar = findViewById<Button>(R.id.btnRegistrar)
        val btnVolverLogin = findViewById<Button>(R.id.btnVolverLogin)
        val pbRegLoading = findViewById<ProgressBar>(R.id.pbRegLoading)

        btnVolverLogin.setOnClickListener {
            finish()
        }

        btnRegistrar.setOnClickListener {
            val nombre = etRegNombre.text.toString().trim()
            val email = etRegEmail.text.toString().trim()
            val password = etRegPassword.text.toString().trim()
            val confirmPassword = etRegConfirmPassword.text.toString().trim()

            if (nombre.isEmpty()) {
                etRegNombre.error = "Ingrese su nombre completo"
                etRegNombre.requestFocus()
                return@setOnClickListener
            }

            if (email.isEmpty()) {
                etRegEmail.error = "Ingrese su correo electrónico"
                etRegEmail.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etRegEmail.error = "Ingrese un correo electrónico válido"
                etRegEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etRegPassword.error = "Ingrese una contraseña"
                etRegPassword.requestFocus()
                return@setOnClickListener
            }

            if (password.length < 6) {
                etRegPassword.error = "La contraseña debe tener al menos 6 caracteres"
                etRegPassword.requestFocus()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                etRegConfirmPassword.error = "Las contraseñas no coinciden"
                etRegConfirmPassword.requestFocus()
                return@setOnClickListener
            }

            pbRegLoading.visibility = View.VISIBLE
            btnRegistrar.isEnabled = false

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        val uid = user?.uid
                        if (user == null || uid.isNullOrBlank()) {
                            pbRegLoading.visibility = View.GONE
                            btnRegistrar.isEnabled = true
                            Toast.makeText(
                                this,
                                "No se pudo obtener el identificador del usuario",
                                Toast.LENGTH_LONG
                            ).show()
                            return@addOnCompleteListener
                        }

                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(nombre)
                            .build()

                        user.updateProfile(profileUpdates)

                        val userMap = hashMapOf<String, Any>(
                            "nombre" to nombre,
                            "email" to email,
                            "uid" to uid,
                            "rol" to "Administrador",
                            "debeCambiarPassword" to false,
                            "fechaRegistro" to System.currentTimeMillis()
                        )

                        database.getReference("HogarSeguro/usuarios")
                            .child(uid)
                            .setValue(userMap)
                            .addOnCompleteListener { dbTask ->
                                if (!dbTask.isSuccessful) {
                                    Toast.makeText(
                                        this,
                                        "Cuenta creada, pero no se guardó perfil en BD: ${dbTask.exception?.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                                val controlRef = database.getReference("HogarSeguro/control")
                                controlRef.child("usuario").setValue(nombre)
                                controlRef.child("mostrarBienvenida").setValue(true)

                                pbRegLoading.visibility = View.GONE
                                btnRegistrar.isEnabled = true

                                Toast.makeText(
                                    this,
                                    "¡Cuenta creada exitosamente! Bienvenido $nombre",
                                    Toast.LENGTH_LONG
                                ).show()

                                val intent = Intent(this, Menu::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            }
                    } else {
                        pbRegLoading.visibility = View.GONE
                        btnRegistrar.isEnabled = true
                        val errorMsg = task.exception?.localizedMessage ?: "Error al registrar la cuenta"
                        Toast.makeText(this, "Fallo de registro: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}