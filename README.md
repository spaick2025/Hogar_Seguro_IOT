# Hogar Seguro IoT

Sistema integral de monitoreo ambiental, seguridad domiciliaria y control remoto compuesto por una aplicación móvil **Android (Kotlin)** y un nodo embebido **ESP32** sincronizados en tiempo real mediante **Firebase Realtime Database** y **Firebase Authentication**.

---

## Características principales

### Aplicación Android (`cl.inacap.hogarseguro`)
* **Autenticación y gestión de usuarios:** Inicio de sesión, registro y cambio/restablecimiento de contraseña mediante **Firebase Authentication**, con perfiles almacenados en `HogarSeguro/usuarios/<UID>`.
* **Monitoreo en tiempo real:** Lectura de temperatura, humedad, detección de movimiento (PIR), sensor infrarrojo (IR) y luminosidad (LDR).
* **Control remoto de umbrales y alertas:** Configuración dinámica de límites de temperatura (`limiteAlta` y `limiteBaja`), activación del sistema y notificación temporal en pantalla OLED al actualizar parámetros.
* **Saludo personalizado:** Envío del nombre del usuario autenticado al nodo IoT para mostrar un mensaje de bienvenida en el display OLED al iniciar sesión.
* **Personalización de interfaz:** Selector de **Modo Oscuro / Modo Claro** en la pantalla de perfil con persistencia local (`SharedPreferences`) y sincronización en Firebase.

### Firmware ESP32 (`hogar_seguro.ino`)
* **Microcontrolador:** ESP32 DevKit (38 pines) conectado vía Wi-Fi a Firebase Realtime Database.
* **Sensores y actuadores:** DHT11 (temperatura/humedad), PIR (movimiento), IR (obstáculo/acceso), LDR (luz), LED indicador y buzzer de alerta.
* **Display OLED SSD1306 (128x64 I2C):** Visualización de estado del sistema, lecturas en tiempo real, iconos dinámicos de alerta térmica, saludo de bienvenida y aviso de actualización de límites.

---

## Arquitectura del proyecto

```text
Hogar-Seguro-IOT/
├── app/
│   └── src/main/
│       ├── java/cl/inacap/hogarseguro/
│       │   ├── HogarSeguroApp.kt   # Inicialización de Firebase, tema guardado y usuario base
│       │   ├── Principal.kt        # Pantalla de inicio de sesión
│       │   ├── Registro.kt         # Registro de nuevos usuarios
│       │   ├── Menu.kt             # Panel principal y resumen del sistema
│       │   ├── Listado.kt          # Visualización de lecturas de sensores
│       │   ├── Formulario.kt       # Ajuste de límites de temperatura y control remoto
│       │   └── Perfil.kt           # Perfil de usuario, cambio de clave y modo oscuro
│       └── res/                    # Layouts XML, temas DayNight, drawables y recursos
├── hogar_seguro.ino                # Código fuente para ESP32 DevKit + OLED SSD1306
├── build.gradle.kts                # Configuración de dependencias Android/Firebase
└── README.md                       # Documentación del proyecto

Tecnologías utilizadas
Lenguajes: Kotlin (Android), C++ / Arduino (ESP32)

Entornos: Android Studio, Arduino IDE

Servicios Cloud: Firebase Authentication, Firebase Realtime Database

UI / Android: Material Components (DayNight), AppCompatDelegate, SharedPreferences, BottomNavigationView

Hardware: ESP32 DevKit 38 pines, OLED SSD1306 I2C, DHT11, PIR, IR, LDR, Buzzer, LED

Instalación y ejecución
Clonar el repositorio:

Bash
git clone [https://github.com/spaick2025/Hogar-Seguro-IOT.git](https://github.com/spaick2025/Hogar-Seguro-IOT.git)
App Android:

Abrir la carpeta del proyecto en Android Studio.

Verificar la configuración de Firebase (google-services.json / credenciales en HogarSeguroApp.kt).

Compilar y ejecutar en un dispositivo físico o emulador Android.

Firmware ESP32:

Abrir hogar_seguro.ino en Arduino IDE.

Configurar las credenciales de red Wi-Fi y la URL/token de Firebase Realtime Database.

Seleccionar la placa ESP32 Dev Module y cargar el programa.

Autor
Carlos Andrés Díaz Pavez — Ingeniería en Informática, INACAP Sede Rancagua (GitHub: @spaick2025)


### Cómo agregarlo en 1 minuto
1. En Android Studio (vista **Project**), haz clic derecho sobre la carpeta raíz del proyecto > **New > File**, nómbralo **`README.md`**, pega el contenido y guarda (si te pregunta si deseas añadirlo a Git, pulsa **Add**).
2. Haz **Git > Commit...** (`Ctrl + K`) con el mensaje `Docs: agregar README.md del proyecto`
