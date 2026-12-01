#include <WiFi.h>
#include <Wire.h>
#include <DHT.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <time.h>
#include <Firebase_ESP_Client.h>
#include "esp_system.h"

// ==========================================
// HOGAR SEGURO IoT - UMBRALES DINÁMICOS
// ESP32 DEVKIT 38 PINES
// ==========================================

// -------- WIFI --------
#define WIFI_SSID       "Xiaomi 15T"
#define WIFI_PASSWORD   "Carlos13"

// -------- FIREBASE --------
#define API_KEY         "AIzaSyDxLoOLMzKiGkzQb8rpYOUTRv1HpXR9vx0"
#define DATABASE_URL    "https://arduinoclass-ad91e-default-rtdb.firebaseio.com"
#define DATABASE_SECRET "mgZkrvptuoayyqMa4ncSMQV7f7Bv2VTgZXyseeYY"

#define PATH_CONTROL            "/HogarSeguro/control"
#define PATH_SENSORES           "/HogarSeguro/sensores"
#define PATH_LIM_ALTA           "/HogarSeguro/control/temperatura/limiteAlta"
#define PATH_LIM_BAJA           "/HogarSeguro/control/temperatura/limiteBaja"
#define PATH_MOSTRAR_BIENVENIDA "/HogarSeguro/control/mostrarBienvenida"

// -------- PINES --------
#define DHT_PIN       33
#define DHT_TYPE      DHT11

#define PIR_PIN       27
#define IR_PIN        26
#define LDR_PIN       34
#define BUZZER_PIN    25
#define LED_PIN       13

#define OLED_SDA      32
#define OLED_SCL      14

#define SCREEN_WIDTH  128
#define SCREEN_HEIGHT 64
#define OLED_RESET    -1

// -------- OBJETOS --------
DHT dht(DHT_PIN, DHT_TYPE);

Adafruit_SSD1306 display(
  SCREEN_WIDTH,
  SCREEN_HEIGHT,
  &Wire,
  OLED_RESET
);

FirebaseData fbdo;
FirebaseAuth auth;
FirebaseConfig config;

// ==========================================
// ESTADOS GENERALES Y UMBRALES
// ==========================================

bool sistemaActivo = false;
bool firebaseIniciado = false;
bool configuracionCargada = false;
bool horaSincronizada = false;

bool sensorDHTActivo = true;
bool sensorPIRActivo = true;
bool sensorIRActivo = true;
bool sensorLDRActivo = true;

bool buzzerActivo = true;
bool ledActivo = true;
bool buzzerSonando = false;

bool estadoPIR = false;
bool estadoIR = false;
bool estadoLDR = false;
bool movimientoAnterior = false;

float temperatura = 0.0;
float humedad = 0.0;

float tempMaxConfig = 23.0;
float tempMinConfig = 19.0;

bool alertaTemperaturaAlta = false;
bool alertaTemperaturaBaja = false;

bool mostrarAlertaOLED = false;
String mensajeAlerta = "";

bool mostrarActualizacionTempOLED = false;
unsigned long inicioActualizacionTempOLED = 0;
const unsigned long DURACION_ACTUALIZACION_TEMP_MS = 3500;

String usuarioActualOLED = "";
bool mostrarBienvenidaOLED = false;
unsigned long inicioBienvenidaOLED = 0;
const unsigned long DURACION_BIENVENIDA_MS = 4000;

unsigned long inicioAlertaOLED = 0;
unsigned long tiempoDHT = 0;
unsigned long tiempoFirebase = 0;
unsigned long tiempoWiFi = 0;
unsigned long tiempoPantalla = 0;
unsigned long buzzerHasta = 0;

const unsigned long INTERVALO_DHT = 2000;
const unsigned long INTERVALO_FIREBASE = 5000;
const unsigned long INTERVALO_WIFI = 15000;

// ==========================================
// BUZZER Y PANTALLA OLED
// ==========================================

void apagarBuzzerSeguro() {
  if (buzzerSonando || buzzerHasta != 0) {
    noTone(BUZZER_PIN);
    buzzerSonando = false;
    buzzerHasta = 0;
  }
}

void activarBuzzer(unsigned long duracion) {
  if (!buzzerActivo || !sistemaActivo) return;
  tone(BUZZER_PIN, 2000);
  buzzerSonando = true;
  buzzerHasta = millis() + duracion;
}

void controlarBuzzer() {
  if (!sistemaActivo || !buzzerActivo) {
    apagarBuzzerSeguro();
    return;
  }

  if (buzzerSonando && buzzerHasta != 0 && millis() >= buzzerHasta) {
    apagarBuzzerSeguro();
  }
}

void mostrarMensaje(const char* mensaje) {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);
  display.setTextSize(1);
  display.setCursor(0, 15);
  display.println(mensaje);
  display.display();
}

void mostrarBienvenidaEnOLED(const String &nombre) {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);

  display.setTextSize(1);
  display.setCursor(0, 2);
  display.println("HOGAR SEGURO IoT");
  display.drawLine(0, 11, 128, 11, SSD1306_WHITE);

  display.setCursor(0, 18);
  display.println("Bienvenido");

  if (nombre.length() <= 9) {
    display.setTextSize(2);
    display.setCursor(0, 34);
  } else {
    display.setTextSize(1);
    display.setCursor(0, 36);
  }
  display.println(nombre);

  display.display();
}

void mostrarLimitesActualizadosEnOLED() {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);

  display.setTextSize(1);
  display.setCursor(0, 2);
  display.println("HOGAR SEGURO IoT");
  display.drawLine(0, 11, 128, 11, SSD1306_WHITE);

  display.setCursor(0, 18);
  display.println("Limites de temp");
  display.setCursor(0, 28);
  display.println("actualizados");

  display.setCursor(0, 46);
  display.print("Max: ");
  display.print(tempMaxConfig, 1);
  display.print("C  Min: ");
  display.print(tempMinConfig, 1);
  display.print("C");

  display.display();
}

void mostrarAlertaTemperatura(const char* mensaje, bool alta) {
  mensajeAlerta = mensaje;
  mostrarAlertaOLED = true;
  inicioAlertaOLED = millis();

  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);
  display.setTextSize(1);

  display.setCursor(0, 2);
  display.println("HOGAR SEGURO IoT");
  display.drawLine(0, 11, 128, 11, SSD1306_WHITE);

  display.setCursor(0, 22);
  display.println(mensaje);

  display.setCursor(0, 38);
  display.print("Actual: ");
  display.print(temperatura, 1);
  display.print("C");

  display.setCursor(0, 50);
  if (alta) {
    display.print("Max Limite: ");
    display.print(tempMaxConfig, 0);
    display.print("C");
  } else {
    display.print("Min Limite: ");
    display.print(tempMinConfig, 0);
    display.print("C");
  }

  if (alta) {
    display.drawCircle(110, 50, 5, SSD1306_WHITE);
    display.fillCircle(110, 50, 2, SSD1306_WHITE);
    display.drawRect(108, 20, 4, 25, SSD1306_WHITE);
    display.fillRect(109, 25, 2, 20, SSD1306_WHITE);
  } else {
    display.drawLine(110, 20, 110, 45, SSD1306_WHITE);
    display.drawLine(98, 26, 122, 39, SSD1306_WHITE);
    display.drawLine(98, 39, 122, 26, SSD1306_WHITE);
    display.drawPixel(110, 32, SSD1306_WHITE);
  }

  display.display();
}

void mostrarPantalla() {
  if (mostrarBienvenidaOLED) {
    if (millis() - inicioBienvenidaOLED < DURACION_BIENVENIDA_MS) {
      mostrarBienvenidaEnOLED(usuarioActualOLED);
      return;
    } else {
      mostrarBienvenidaOLED = false;
    }
  }

  if (mostrarActualizacionTempOLED) {
    if (millis() - inicioActualizacionTempOLED < DURACION_ACTUALIZACION_TEMP_MS) {
      mostrarLimitesActualizadosEnOLED();
      return;
    } else {
      mostrarActualizacionTempOLED = false;
    }
  }

  if (mostrarAlertaOLED && (millis() - inicioAlertaOLED < 3000)) {
    return;
  }

  mostrarAlertaOLED = false;
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);
  display.setTextSize(1);

  display.setCursor(0, 0);
  display.println("HOGAR SEGURO IoT");
  display.drawLine(0, 11, 128, 11, SSD1306_WHITE);

  if (!sistemaActivo) {
    display.setCursor(10, 25);
    display.println("SISTEMA DESACTIVADO");
    display.setCursor(10, 42);
    display.println("Esperando Firebase...");
    display.display();
    return;
  }

  display.setCursor(0, 14);
  display.print("Temp: ");
  if (sensorDHTActivo) {
    display.print(temperatura, 1);
    display.print("C Max:");
    display.print(tempMaxConfig, 0);
  } else {
    display.print("OFF");
  }

  display.setCursor(0, 26);
  display.print("Min:");
  display.print(tempMinConfig, 0);
  display.print(" Hum: ");
  if (sensorDHTActivo) {
    display.print(humedad, 0);
    display.print("%");
  } else {
    display.print("OFF");
  }

  display.setCursor(0, 38);
  display.print("PIR: ");
  if (sensorPIRActivo) {
    display.print(estadoPIR ? "MOV" : "Norm");
  } else {
    display.print("OFF");
  }

  display.setCursor(0, 50);
  display.print("IR:");
  display.print(sensorIRActivo ? (estadoIR ? "OBJ" : "Lib") : "OFF");
  display.print(" LDR:");
  display.print(sensorLDRActivo ? (estadoLDR ? "Osc" : "Luz") : "OFF");

  display.display();
}

// ==========================================
// CONEXIÓN WIFI Y FIREBASE
// ==========================================

void sincronizarHoraNTP() {
  if (horaSincronizada || WiFi.status() != WL_CONNECTED) return;
  configTime(-3 * 3600, 0, "pool.ntp.org", "time.nist.gov");
  struct tm timeinfo;
  if (getLocalTime(&timeinfo, 2000)) {
    horaSincronizada = true;
    Serial.println("Hora NTP sincronizada");
  }
}

void iniciarFirebase() {
  if (firebaseIniciado) return;

  config.api_key = API_KEY;
  config.database_url = DATABASE_URL;
  config.signer.tokens.legacy_token = DATABASE_SECRET;
  config.timeout.serverResponse = 10000;

  fbdo.setBSSLBufferSize(2048, 512);
  Firebase.reconnectWiFi(true);
  Firebase.begin(&config, &auth);

  firebaseIniciado = true;
  Serial.println("Firebase iniciado");
}

void iniciarWiFi() {
  WiFi.mode(WIFI_STA);
  WiFi.setSleep(false);
  WiFi.setAutoReconnect(true);
  Serial.println("Iniciando conexion WiFi...");
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  tiempoWiFi = millis();
}

void controlarWiFi() {
  if (WiFi.status() == WL_CONNECTED) {
    sincronizarHoraNTP();
    if (!firebaseIniciado) {
      iniciarFirebase();
    }
    return;
  }

  if (millis() - tiempoWiFi >= INTERVALO_WIFI) {
    tiempoWiFi = millis();
    Serial.println("WiFi desconectado. Reintentando...");
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  }
}

bool leerNumeroFirebase(const char* ruta, float &destino) {
  if (!Firebase.RTDB.getDouble(&fbdo, ruta)) {
    Serial.print("Error leyendo ");
    Serial.print(ruta);
    Serial.print(": ");
    Serial.println(fbdo.errorReason());
    return false;
  }

  String tipo = fbdo.dataType();
  if (tipo == "int" || tipo == "integer") {
    destino = (float)fbdo.intData();
    return true;
  }
  if (tipo == "float" || tipo == "double") {
    destino = (float)fbdo.doubleData();
    return true;
  }
  return false;
}

void consultarFirebase() {
  if (!firebaseIniciado || WiFi.status() != WL_CONNECTED || !Firebase.ready()) {
    return;
  }

  Serial.print("Free Heap antes de leer: ");
  Serial.println(ESP.getFreeHeap());

  bool habiaConfigPrevia = configuracionCargada;
  bool limitesCambiaron = false;

  if (Firebase.RTDB.getJSON(&fbdo, PATH_CONTROL)) {
    if (fbdo.dataType() == "json") {
      FirebaseJson json;
      json.setJsonData(fbdo.jsonString());
      FirebaseJsonData data;

      if (json.get(data, "encendido") && data.type == "boolean") {
        bool nuevoEstado = data.boolValue;
        if (nuevoEstado != sistemaActivo) {
          sistemaActivo = nuevoEstado;
          if (!sistemaActivo) {
            digitalWrite(LED_PIN, LOW);
            apagarBuzzerSeguro();
            estadoPIR = false;
            estadoIR = false;
            estadoLDR = false;
            movimientoAnterior = false;
          }
        }
      }

      if (json.get(data, "sensores/dht11") && data.type == "boolean") sensorDHTActivo = data.boolValue;
      if (json.get(data, "sensores/pir")   && data.type == "boolean") sensorPIRActivo = data.boolValue;
      if (json.get(data, "sensores/ir")    && data.type == "boolean") sensorIRActivo  = data.boolValue;
      if (json.get(data, "sensores/ldr")   && data.type == "boolean") sensorLDRActivo = data.boolValue;

      if (json.get(data, "alertas/buzzer") && data.type == "boolean") buzzerActivo = data.boolValue;
      if (json.get(data, "alertas/led")    && data.type == "boolean") ledActivo    = data.boolValue;

      String nombreRecibido = "";
      if (json.get(data, "usuario") && data.type == "string") {
        nombreRecibido = data.stringValue;
        nombreRecibido.trim();
      }

      if (json.get(data, "mostrarBienvenida") && data.type == "boolean" && data.boolValue) {
        if (nombreRecibido.length() > 0) {
          usuarioActualOLED = nombreRecibido;
          mostrarBienvenidaOLED = true;
          inicioBienvenidaOLED = millis();
          mostrarBienvenidaEnOLED(usuarioActualOLED);

          Serial.print("Mostrando bienvenida en OLED para: ");
          Serial.println(usuarioActualOLED);

          if (!Firebase.RTDB.setBool(&fbdo, PATH_MOSTRAR_BIENVENIDA, false)) {
            Serial.print("Error al resetear mostrarBienvenida: ");
            Serial.println(fbdo.errorReason());
          }
        }
      }

      configuracionCargada = true;
    }
  } else {
    Serial.print("Error lectura control: ");
    Serial.println(fbdo.errorReason());
  }

  float nuevoMax = tempMaxConfig;
  if (leerNumeroFirebase(PATH_LIM_ALTA, nuevoMax) && nuevoMax != tempMaxConfig) {
    tempMaxConfig = nuevoMax;
    limitesCambiaron = true;
    Serial.print("-> Limite Alto Actualizado: ");
    Serial.println(tempMaxConfig, 1);
  }

  float nuevoMin = tempMinConfig;
  if (leerNumeroFirebase(PATH_LIM_BAJA, nuevoMin) && nuevoMin != tempMinConfig) {
    tempMinConfig = nuevoMin;
    limitesCambiaron = true;
    Serial.print("-> Limite Bajo Actualizado: ");
    Serial.println(tempMinConfig, 1);
  }

  if (habiaConfigPrevia && limitesCambiaron) {
    mostrarActualizacionTempOLED = true;
    inicioActualizacionTempOLED = millis();
    mostrarLimitesActualizadosEnOLED();
  }
}

// ==========================================
// EVALUACIÓN Y LECTURA DE SENSORES
// ==========================================

void revisarTemperatura() {
  if (!sensorDHTActivo) {
    alertaTemperaturaAlta = false;
    alertaTemperaturaBaja = false;
    return;
  }

  if (temperatura > tempMaxConfig && !alertaTemperaturaAlta) {
    alertaTemperaturaAlta = true;
    alertaTemperaturaBaja = false;
    mostrarAlertaTemperatura("TEMP. ALTA!", true);
    activarBuzzer(300);
  }
  if (temperatura <= (tempMaxConfig - 1.0)) {
    alertaTemperaturaAlta = false;
  }

  if (temperatura < tempMinConfig && !alertaTemperaturaBaja) {
    alertaTemperaturaBaja = true;
    alertaTemperaturaAlta = false;
    mostrarAlertaTemperatura("TEMP. BAJA!", false);
    activarBuzzer(300);
  }
  if (temperatura >= (tempMinConfig + 1.0)) {
    alertaTemperaturaBaja = false;
  }
}

void leerSensoresRapidos() {
  if (!sistemaActivo || !configuracionCargada) return;

  estadoPIR = sensorPIRActivo ? (digitalRead(PIR_PIN) == HIGH) : false;
  estadoIR  = sensorIRActivo  ? (digitalRead(IR_PIN) == LOW)   : false;
  estadoLDR = sensorLDRActivo ? (digitalRead(LDR_PIN) == LOW)  : false;

  bool deteccionSeguridad = estadoPIR || estadoIR;
  digitalWrite(LED_PIN, (ledActivo && deteccionSeguridad) ? HIGH : LOW);

  if (deteccionSeguridad && !movimientoAnterior) {
    activarBuzzer(150);
  }
  movimientoAnterior = deteccionSeguridad;
}

void leerDHT11() {
  if (!sistemaActivo || !configuracionCargada || !sensorDHTActivo) return;

  float nuevaTemp = dht.readTemperature();
  float nuevaHum = dht.readHumidity();

  if (!isnan(nuevaTemp) && !isnan(nuevaHum)) {
    temperatura = nuevaTemp;
    humedad = nuevaHum;
    revisarTemperatura();
  }
}

void enviarDatosFirebase() {
  if (!firebaseIniciado || WiFi.status() != WL_CONNECTED || !Firebase.ready() || !sistemaActivo || !configuracionCargada) {
    return;
  }

  FirebaseJson datos;
  if (sensorDHTActivo) {
    datos.set("temperatura", temperatura);
    datos.set("humedad", humedad);
  }
  datos.set("movimiento", estadoPIR);
  datos.set("obstaculo", estadoIR);
  datos.set("oscuridad", estadoLDR);

  if (!Firebase.RTDB.updateNode(&fbdo, PATH_SENSORES, &datos)) {
    Serial.print("Error escritura sensores: ");
    Serial.println(fbdo.errorReason());
  }
}

// ==========================================
// SETUP Y LOOP
// ==========================================

void setup() {
  Serial.begin(115200);
  delay(500);

  Serial.print("Motivo de reinicio: ");
  Serial.println(esp_reset_reason());

  pinMode(PIR_PIN, INPUT);
  pinMode(IR_PIN, INPUT);
  pinMode(LDR_PIN, INPUT);
  pinMode(BUZZER_PIN, OUTPUT);
  pinMode(LED_PIN, OUTPUT);

  digitalWrite(LED_PIN, LOW);
  apagarBuzzerSeguro();

  Wire.begin(OLED_SDA, OLED_SCL);
  if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) {
    Serial.println(F("Error al iniciar SSD1306"));
    for (;;);
  }

  display.clearDisplay();
  mostrarMensaje("Iniciando...");

  dht.begin();
  iniciarWiFi();
}

void loop() {
  controlarWiFi();
  controlarBuzzer();

  unsigned long currentMillis = millis();

  leerSensoresRapidos();

  if (currentMillis - tiempoDHT >= INTERVALO_DHT) {
    tiempoDHT = currentMillis;
    leerDHT11();
  }

  if (currentMillis - tiempoFirebase >= INTERVALO_FIREBASE) {
    tiempoFirebase = currentMillis;
    consultarFirebase();
    enviarDatosFirebase();
  }

  if (currentMillis - tiempoPantalla >= 500) {
    tiempoPantalla = currentMillis;
    mostrarPantalla();
  }
}