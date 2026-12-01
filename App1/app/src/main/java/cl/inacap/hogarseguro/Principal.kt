package cl.inacap.hogarseguro

import android.content.Intent
import android.os.Bundle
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
import com.google.firebase.database.FirebaseDatabase

class Principal : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_principal)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        // Si ya hay un usuario autenticado, notificar y pasar al Menú
        val usuarioActual = auth.currentUser
        if (usuarioActual != null) {
            notificarEsp32YContinuar(usuarioActual.uid, usuarioActual.displayName, usuarioActual.email)
            return
        }

        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnGoToRegister = findViewById<Button>(R.id.btnGoToRegister)
        val btnQuickAccess = findViewById<Button>(R.id.btnQuickAccess)
        val pbLoading = findViewById<ProgressBar>(R.id.pbLoading)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty()) {
                etEmail.error = "Ingrese su correo electrónico"
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                etPassword.error = "Ingrese su contraseña"
                return@setOnClickListener
            }

            pbLoading.visibility = View.VISIBLE
            btnLogin.isEnabled = false

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        Toast.makeText(this, "Bienvenido a HogarSeguro", Toast.LENGTH_SHORT).show()
                        notificarEsp32YContinuar(user?.uid, user?.displayName, user?.email)
                    } else {
                        pbLoading.visibility = View.GONE
                        btnLogin.isEnabled = true
                        val errorMsg = task.exception?.localizedMessage ?: "Credenciales inválidas"
                        Toast.makeText(this, "Error de autenticación: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                }
        }

        btnGoToRegister.setOnClickListener {
            val intent = Intent(this, Registro::class.java)
            startActivity(intent)
        }

        btnQuickAccess.setOnClickListener {
            Toast.makeText(this, "Acceso invitado concedido", Toast.LENGTH_SHORT).show()
            enviarUsuarioAEsp32("Invitado")
            irAlMenu()
        }
    }

    private fun notificarEsp32YContinuar(uid: String?, displayName: String?, email: String?) {
        val fallbackNombre = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Usuario"

        if (uid.isNullOrBlank()) {
            enviarUsuarioAEsp32(fallbackNombre)
            irAlMenu()
            return
        }

        val dbRef = FirebaseDatabase.getInstance().reference
        dbRef.child("HogarSeguro").child("usuarios").child(uid).child("nombre").get()
            .addOnSuccessListener { snapshot ->
                val nombreDb = snapshot.getValue(String::class.java)?.trim()
                val nombreFinal = if (!nombreDb.isNullOrEmpty()) nombreDb else fallbackNombre
                enviarUsuarioAEsp32(nombreFinal)
                irAlMenu()
            }
            .addOnFailureListener {
                enviarUsuarioAEsp32(fallbackNombre)
                irAlMenu()
            }
    }

    private fun enviarUsuarioAEsp32(nombreUsuario: String) {
        val controlRef = FirebaseDatabase.getInstance()
            .getReference("HogarSeguro")
            .child("control")

        controlRef.child("usuario").setValue(nombreUsuario)
        controlRef.child("mostrarBienvenida").setValue(true)
    }

    private fun irAlMenu() {
        val intent = Intent(this, Menu::class.java)
        startActivity(intent)
        finish()
    }
}