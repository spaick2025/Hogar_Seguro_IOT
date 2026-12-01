package cl.inacap.hogarseguro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.database.FirebaseDatabase

class Perfil : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val dbUrl = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"
    private val prefsName = "hogar_seguro_prefs"
    private val keyModoOscuro = "modo_oscuro"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_perfil)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        val database = FirebaseDatabase.getInstance(dbUrl)
        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)

        val btnBackPerfil = findViewById<ImageButton>(R.id.btnBackPerfil)
        val tvUserName = findViewById<TextView>(R.id.tvUserName)
        val tvUserRole = findViewById<TextView>(R.id.tvUserRole)
        val tvUserEmail = findViewById<TextView>(R.id.tvUserEmail)
        val tvUserUid = findViewById<TextView>(R.id.tvUserUid)
        val swModoOscuro = findViewById<SwitchMaterial>(R.id.swModoOscuro)
        val btnSignOutPerfil = findViewById<Button>(R.id.btnSignOutPerfil)

        val etCurrentPassword = findViewById<TextInputEditText>(R.id.etCurrentPassword)
        val etNewPassword = findViewById<TextInputEditText>(R.id.etNewPassword)
        val etConfirmNewPassword = findViewById<TextInputEditText>(R.id.etConfirmNewPassword)
        val btnCambiarPassword = findViewById<Button>(R.id.btnCambiarPassword)
        val btnResetPasswordEmail = findViewById<Button>(R.id.btnResetPasswordEmail)
        val pbPasswordLoading = findViewById<ProgressBar>(R.id.pbPasswordLoading)
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        val modoOscuroLocal = prefs.getBoolean(keyModoOscuro, false)
        swModoOscuro.isChecked = modoOscuroLocal

        swModoOscuro.setOnCheckedChangeListener { _, isChecked ->
            val actual = prefs.getBoolean(keyModoOscuro, false)
            if (actual == isChecked) return@setOnCheckedChangeListener

            prefs.edit { putBoolean(keyModoOscuro, isChecked) }

            val uidActivo = auth.currentUser?.uid
            if (!uidActivo.isNullOrBlank()) {
                database.getReference("HogarSeguro/usuarios")
                    .child(uidActivo)
                    .updateChildren(mapOf("modoOscuro" to isChecked))
            }

            Toast.makeText(
                this,
                if (isChecked) "Modo oscuro activado" else "Modo claro activado",
                Toast.LENGTH_SHORT
            ).show()

            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        bottomNavigation.selectedItemId = R.id.nav_perfil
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
                R.id.nav_control -> {
                    val intent = Intent(this, Formulario::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_perfil -> true
                else -> false
            }
        }

        if (currentUser != null) {
            val userEmail = currentUser.email ?: "Sin correo registrado"
            val userUid = currentUser.uid

            tvUserEmail.text = userEmail
            tvUserUid.text = userUid
            tvUserName.text = currentUser.displayName?.takeIf { it.isNotBlank() }
                ?: userEmail.substringBefore("@")
            tvUserRole.text = "Administrador Registrado"

            database.getReference("HogarSeguro/usuarios")
                .child(userUid)
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot.exists()) {
                        val nombreDb = snapshot.child("nombre").getValue(String::class.java)
                        val rolDb = snapshot.child("rol").getValue(String::class.java)
                        val debeCambiar = snapshot.child("debeCambiarPassword").getValue(Boolean::class.java) ?: false
                        val modoOscuroDb = snapshot.child("modoOscuro").getValue(Boolean::class.java)

                        if (!nombreDb.isNullOrBlank()) {
                            tvUserName.text = nombreDb
                        }
                        if (!rolDb.isNullOrBlank()) {
                            tvUserRole.text = rolDb
                        }
                        if (modoOscuroDb != null && modoOscuroDb != swModoOscuro.isChecked) {
                            prefs.edit { putBoolean(keyModoOscuro, modoOscuroDb) }
                            swModoOscuro.isChecked = modoOscuroDb
                            AppCompatDelegate.setDefaultNightMode(
                                if (modoOscuroDb) AppCompatDelegate.MODE_NIGHT_YES
                                else AppCompatDelegate.MODE_NIGHT_NO
                            )
                        }
                        if (debeCambiar) {
                            Toast.makeText(
                                this,
                                "Debes actualizar tu contraseña inicial.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
        } else {
            tvUserName.text = "Usuario Invitado / Demo"
            tvUserRole.text = "Modo Visualización"
            tvUserEmail.text = "invitado@hogarseguro.cl"
            tvUserUid.text = "SESION-INVITADO-LOCAL"
        }

        btnBackPerfil.setOnClickListener {
            finish()
        }

        btnCambiarPassword.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                Toast.makeText(
                    this,
                    "En modo invitado no es posible cambiar contraseña. Por favor, crea una cuenta.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            val passActual = etCurrentPassword.text.toString().trim()
            val nuevaPass = etNewPassword.text.toString().trim()
            val confirmPass = etConfirmNewPassword.text.toString().trim()

            if (nuevaPass.isEmpty()) {
                etNewPassword.error = "Ingrese la nueva contraseña"
                etNewPassword.requestFocus()
                return@setOnClickListener
            }

            if (nuevaPass.length < 6) {
                etNewPassword.error = "La nueva contraseña debe tener al menos 6 caracteres"
                etNewPassword.requestFocus()
                return@setOnClickListener
            }

            if (nuevaPass != confirmPass) {
                etConfirmNewPassword.error = "Las contraseñas no coinciden"
                etConfirmNewPassword.requestFocus()
                return@setOnClickListener
            }

            pbPasswordLoading.visibility = View.VISIBLE
            btnCambiarPassword.isEnabled = false

            fun ejecutarActualizacion() {
                user.updatePassword(nuevaPass).addOnCompleteListener { updateTask ->
                    pbPasswordLoading.visibility = View.GONE
                    btnCambiarPassword.isEnabled = true
                    if (updateTask.isSuccessful) {
                        database.getReference("HogarSeguro/usuarios")
                            .child(user.uid)
                            .child("debeCambiarPassword")
                            .setValue(false)

                        Toast.makeText(
                            this,
                            "¡Contraseña actualizada exitosamente!",
                            Toast.LENGTH_LONG
                        ).show()
                        etCurrentPassword.text?.clear()
                        etNewPassword.text?.clear()
                        etConfirmNewPassword.text?.clear()
                    } else {
                        val ex = updateTask.exception
                        if (ex is FirebaseAuthRecentLoginRequiredException) {
                            Toast.makeText(
                                this,
                                "Por seguridad, debe ingresar su contraseña actual para reautenticarse.",
                                Toast.LENGTH_LONG
                            ).show()
                            etCurrentPassword.requestFocus()
                        } else {
                            Toast.makeText(
                                this,
                                "Error al actualizar contraseña: ${ex?.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }

            val email = user.email
            if (passActual.isNotEmpty() && !email.isNullOrEmpty()) {
                val credential = EmailAuthProvider.getCredential(email, passActual)
                user.reauthenticate(credential).addOnCompleteListener { reauthTask ->
                    if (reauthTask.isSuccessful) {
                        ejecutarActualizacion()
                    } else {
                        pbPasswordLoading.visibility = View.GONE
                        btnCambiarPassword.isEnabled = true
                        etCurrentPassword.error = "La contraseña actual es incorrecta"
                        etCurrentPassword.requestFocus()
                    }
                }
            } else {
                ejecutarActualizacion()
            }
        }

        btnResetPasswordEmail.setOnClickListener {
            val user = auth.currentUser
            val email = user?.email
            if (email.isNullOrEmpty()) {
                Toast.makeText(this, "No hay un correo registrado para enviar el enlace.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Se ha enviado un enlace para restablecer contraseña a $email", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Error al enviar correo: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnSignOutPerfil.setOnClickListener {
            val controlRef = database.getReference("HogarSeguro/control")
            controlRef.child("usuario").setValue("")
            controlRef.child("mostrarBienvenida").setValue(false)

            auth.signOut()
            Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, Principal::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}