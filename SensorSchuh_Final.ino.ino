/**
 * ESP32 Firmware für FSR & MPU6050 Sensor-Streaming via BLE & OLED-Anzeige.
 * Version: 4.0 (OTA Update functionality added)
 */
#include <Arduino.h>
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>
#include <Wire.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <WiFi.h>
#include <ArduinoOTA.h>

// --- WIFI & OTA CONFIGURATION ---
const char* ssid = "DEIN_WLAN_NAME";
const char* password = "DEIN_WLAN_PASSWORT";
const char* ota_password = "dein_sicheres_passwort";

// --- PIN DEFINITIONS (Use GPIO numbers for ESP32) ---
#define SENSOR_PIN_BALLEN 34  // ADC1_CH6
#define SENSOR_PIN_FERSE  35  // ADC1_CH7
#define BATT_PIN          32  // ADC1_CH4

// --- DISPLAY CONFIGURATION ---
#define SCREEN_WIDTH 128
#define SCREEN_HEIGHT 32
#define OLED_RESET    -1
Adafruit_SSD1306 display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, OLED_RESET);

// --- SENSOR-KONFIGURATION ---
Adafruit_MPU6050 mpu;
bool mpuAvailable = false;

// --- SENSOR VALUES ---
int rawBallen = 0;
int rawFerse = 0;
int historyBallen[SCREEN_WIDTH] = {0};
int historyFerse[SCREEN_WIDTH] = {0};
int historyIndex = 0;

// --- BLE CONFIGURATION ---
#define SERVICE_UUID        "19B10000-E8F2-537E-4F6C-D104768A1214"
#define BALLEN_CHAR_UUID    "19B10001-E8F2-537E-4F6C-D104768A1214"
#define FERSE_CHAR_UUID     "19B10002-E8F2-537E-4F6C-D104768A1214"
#define ACCEL_CHAR_UUID     "19B10003-E8F2-537E-4F6C-D104768A1214"
#define BATT_CHAR_UUID      "19B10004-E8F2-537E-4F6C-D104768A1214"
BLECharacteristic *pBallenCharacteristic;
BLECharacteristic *pFerseCharacteristic;
BLECharacteristic *pAccelCharacteristic;
BLECharacteristic *pBattCharacteristic;
bool deviceConnected = false;

// --- TIMING ---
unsigned long lastUpdateTime = 0;
const int UPDATE_INTERVAL_MS = 100;

class MyServerCallbacks: public BLEServerCallbacks {
    void onConnect(BLEServer* pServer) {
      deviceConnected = true;
    }
    void onDisconnect(BLEServer* pServer) {
      deviceConnected = false;
      pServer->getAdvertising()->start();
    }
};

void setup_ble() { /* ... unchanged ... */ }
void setup_ota() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(ssid, password);
  display.clearDisplay();
  display.setTextSize(1);
  display.setTextColor(SSD1306_WHITE);
  display.setCursor(0,0);
  display.println("Connecting to WiFi...");
  display.display();
  
  while (WiFi.waitForConnectResult() != WL_CONNECTED) {
    Serial.println("Connection Failed! Rebooting...");
    delay(5000);
    ESP.restart();
  }

  ArduinoOTA.setHostname("StepGuard-Sensor");
  ArduinoOTA.setPassword(ota_password);

  ArduinoOTA
    .onStart([]() {
      display.clearDisplay();
      display.println("OTA Update Start");
      display.display();
    })
    .onEnd([]() {
      display.clearDisplay();
      display.println("OTA Update End");
      display.display();
    })
    .onProgress([](unsigned int progress, unsigned int total) {
      display.clearDisplay();
      display.println("OTA Progress");
      display.drawRect(0, 16, SCREEN_WIDTH, 8, SSD1306_WHITE);
      display.fillRect(0, 16, (progress / (total / SCREEN_WIDTH)), 8, SSD1306_WHITE);
      display.display();
    })
    .onError([](ota_error_t error) {
      Serial.printf("Error[%u]: ", error);
      // ... error handling ...
    });

  ArduinoOTA.begin();
  Serial.println("OTA Ready");
  Serial.print("IP address: ");
  Serial.println(WiFi.localIP());
}

void setup() {
  Serial.begin(115200);
  
  if(!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) { 
    Serial.println(F("SSD1306 allocation failed"));
  }

  setup_ota(); // Connect to WiFi and init OTA
  
  pinMode(SENSOR_PIN_BALLEN, INPUT);
  pinMode(SENSOR_PIN_FERSE, INPUT);
  pinMode(BATT_PIN, INPUT);
  
  if (mpu.begin()) { mpuAvailable = true; /* ... */ } 
  
  setup_ble();
  
  display.clearDisplay();
  display.setTextSize(1);
  display.setTextColor(SSD1306_WHITE);
  display.setCursor(0,0);
  display.println("StepGuard Sensor");
  display.println("BLE Ready");
  display.setCursor(0, 20);
  display.print("IP: ");
  display.println(WiFi.localIP());
  display.display();
}

void loop() {
  ArduinoOTA.handle(); // Handle OTA requests

  if (millis() - lastUpdateTime >= UPDATE_INTERVAL_MS) {
    lastUpdateTime = millis();

    rawBallen = analogRead(SENSOR_PIN_BALLEN);
    rawFerse = analogRead(SENSOR_PIN_FERSE);
    
    if (deviceConnected) {
      send_ble_data();
    }
    
    // Do not update the display during an OTA update
    if (ArduinoOTA.getRunning() == false) {
        update_display();
    }
  }
}

// ... other functions (send_ble_data, update_display, etc.) are unchanged ...