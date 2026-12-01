package cl.inacap.hogarseguro

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase

class HogarSeguroApp : Application() {

    companion object {
        const val DB_URL = "https://arduinoclass-ad91e-default-rtdb.firebaseio.com/"
        const val PREFS_NAME = "hogar_seguro_prefs"
        const val KEY_MODO_OSCURO = "modo_oscuro"

        // Usuario inicial inyectado para pruebas y primer cambio de contraseña
        private const val DEFAULT_USER_NAME = "Carlos Diaz"
        private const val DEFAULT_USER_EMAIL = "admin@hogarseguro.cl"
        private const val DEFAULT_USER_PASSWORD = "Admin2026!"
    }

    override fun onCreate() {
        super.onCreate()
        aplicarTemaGuardado()

        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("1:758362485912:android:9128347519284751928475")
                .setApiKey("AIzaSyDxLoOLMzKiGkzQb8rpYOUTRv1HpXR9vx0")
                .setDatabaseUrl(DB_URL)
                .build()
            FirebaseApp.initializeApp(this, options)
        }

        sembrarUsuarioInicial()
    }

    private fun aplicarTemaGuardado() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val modoOscuro = prefs.getBoolean(KEY_MODO_OSCURO, false)
        AppCompatDelegate.setDefaultNightMode(
            if (modoOscuro) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun sembrarUsuarioInicial() {
        val auth = FirebaseAuth.getInstance()
        val database = FirebaseDatabase.getInstance(DB_URL)

        auth.signInWithEmailAndPassword(DEFAULT_USER_EMAIL, DEFAULT_USER_PASSWORD)
            .addOnCompleteListener { signInTask ->
                if (signInTask.isSuccessful) {
                    val uid = auth.currentUser?.uid
                    if (!uid.isNullOrBlank()) {
                        asegurarPerfilEnBaseDeDatos(
                            database = database,
                            uid = uid,
                            nombre = DEFAULT_USER_NAME,
                            email = DEFAULT_USER_EMAIL,
                            forzarCambioInicial = false
                        )
                    }
                    auth.signOut()
                } else {
                    // Si aún no existe en Firebase Auth, se crea con clave inicial y debeCambiarPassword = true
                    auth.createUserWithEmailAndPassword(DEFAULT_USER_EMAIL, DEFAULT_USER_PASSWORD)
                        .addOnCompleteListener { createTask ->
                            if (createTask.isSuccessful) {
                                val user = auth.currentUser
                                val uid = user?.uid
                                if (user != null && !uid.isNullOrBlank()) {
                                    val profileUpdates = UserProfileChangeRequest.Builder()
                                        .setDisplayName(DEFAULT_USER_NAME)
                                        .build()
                                    user.updateProfile(profileUpdates)

                                    asegurarPerfilEnBaseDeDatos(
                                        database = database,
                                        uid = uid,
                                        nombre = DEFAULT_USER_NAME,
                                        email = DEFAULT_USER_EMAIL,
                                        forzarCambioInicial = true
                                    )
                                }
                                auth.signOut()
                            }
                        }
                }
            }
    }

    private fun asegurarPerfilEnBaseDeDatos(
        database: FirebaseDatabase,
        uid: String,
        nombre: String,
        email: String,
        forzarCambioInicial: Boolean
    ) {
        val userRef = database.getReference("HogarSeguro/usuarios").child(uid)
        userRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                val userMap = hashMapOf<String, Any>(
                    "nombre" to nombre,
                    "email" to email,
                    "uid" to uid,
                    "rol" to "Administrador",
                    "debeCambiarPassword" to forzarCambioInicial,
                    "fechaRegistro" to System.currentTimeMillis()
                )
                userRef.setValue(userMap)
            }
        }
    }
}