# StepGuard App - Prototyp-Dokumentation

## Übersicht

Dieses Dokument beschreibt den technischen Aufbau und die implementierten Funktionen des StepGuard Android-Prototyps. Die Entwicklung folgte einer vierteiligen Roadmap, deren Features in diesem Prototyp konzeptionell umgesetzt wurden.

## Anleitung zum Ausführen

1.  Importieren Sie das Projekt in Android Studio.
2.  Stellen Sie sicher, dass alle Gradle-Abhängigkeiten korrekt synchronisiert werden.
3.  Führen Sie das `app`-Modul auf einem physischen Android-Gerät (empfohlen, für Bluetooth-Tests) oder einem Emulator aus.

---

## Implementierte Features (gemäß Roadmap)

### Phase 1: Stabile Kernfunktionalität

*   **Bluetooth-Konnektivität:**
    *   Implementiert via Bluetooth Low Energy (BLE).
    *   Funktionen: Scannen nach Geräten (gefiltert nach Service-UUID), Verbindungsaufbau, Trennen der Verbindung und eine klare Statusanzeige in der UI.

*   **Live-Dashboard:**
    *   Ein Echtzeit-Dashboard wird nach erfolgreicher Verbindung angezeigt.
    *   **Graphen:** Zeigt den Verlauf von Fersen- und Ballendruck sowie Beschleunigung als einfache `Canvas`-basierte Liniendiagramme.
    *   **Balance-Anzeige:** Ein visueller Balken stellt die Druckverteilung zwischen Ferse und Ballen dar.

*   **Konfigurierbarer Alarm:**
    *   Ein Schieberegler erlaubt das Setzen einer Belastungsgrenze.
    *   Bei Überschreitung wird ein multimodaler Alarm ausgelöst (roter Overlay, Vibration, Benachrichtigungston).

*   **In-App Kalibrierungs-Assistent:**
    *   Ein geführter Prozess auf einem separaten Bildschirm leitet den Nutzer an, den Nullpunkt (unbelastet) und die Maximallast zu kalibrieren.

### Phase 2: Analyse & Fortschritt

*   **Trainings-Tagebuch & Verlauf:**
    *   Sessions können gestartet und gestoppt werden. Währenddessen werden alle Sensordaten aufgezeichnet.
    *   Ein "Verlauf"-Bildschirm listet alle vergangenen Sessions auf.

*   **Session-Zusammenfassung & KI-Coach:**
    *   Nach jeder Session (oder bei Klick auf einen Verlaufs-Eintrag) erscheint ein Dialog mit Metriken (Dauer, max. Druck, etc.).
    *   **KI-Coach (Simuliert):** In diesem Dialog kann eine "KI-Analyse" angefordert werden. Diese Funktion simuliert einen API-Call und gibt kontextbezogenes, therapeutisches Feedback als Text aus.

*   **Fortschritts-Visualisierung:**
    *   Der "Fortschritt"-Bildschirm aggregiert Daten aus der Session-Historie und zeigt Graphen für "Alarme pro Tag" und "Maximale Belastung pro Tag".

### Phase 3: Motivation & Integration

*   **Gamification (Ziele & Streaks):**
    *   Im "Ziele"-Bildschirm kann ein Tagesziel für die maximale Anzahl an Alarmen festgelegt werden.
    *   Das Dashboard zeigt den Fortschritt zum Tagesziel.
    *   Ein "Streak"-Zähler auf dem Dashboard zeigt an, an wie vielen aufeinanderfolgenden Tagen das Ziel erreicht wurde.

*   **Intelligente Benachrichtigungen (Prototyp):**
    *   Die App fragt die notwendige Berechtigung an und kann eine Test-Benachrichtigung auslösen. Eine vollautomatische, zeitgesteuerte Planung via `AlarmManager` wurde für den Prototyp zurückgestellt.

*   **Batterie-Warnung:**
    *   Die App liest den Akkustand des BLE-Geräts aus (über den Standard-Service 0x180F) und zeigt ihn in der UI an.
    *   Bei niedrigem Akkustand (< 20%) erscheint eine Warnung auf dem Dashboard.

### Phase 4: "Profi"-Features

*   **Daten-Export (Prototyp):**
    *   Im Verlaufs-Bildschirm kann für jede Session ein CSV-Export angestoßen werden. Der Prototyp generiert den CSV-Inhalt und zeigt ihn in einem Vorschau-Dialog an.

*   **Therapeuten-Modus (Prototyp):**
    *   Ein "Therapeut"-Bildschirm simuliert die Interaktion mit einem Betreuer. Er zeigt beispielhaftes Feedback an und demonstriert die Fern-Anpassung von Zielen. Eine echte Implementierung würde ein Backend-System erfordern.

---

## Code-Architektur

*   **Sprache:** 100% Kotlin.
*   **UI:** 100% Jetpack Compose.
*   **Architektur:** Single-Activity-Ansatz. Der gesamte Zustand der Anwendung wird in einem zentralen `BleViewModel` gehalten, um eine einzige Quelle der Wahrheit (Single Source of Truth) für den Prototyp zu gewährleisten.
*   **State Management:** Der Zustand wird mit `mutableStateOf` und `mutableStateListOf` von Jetpack Compose verwaltet.
*   **Concurrency:** Kotlin Coroutines werden für den Session-Timer (`delay`) und für die Simulation von asynchronen Operationen wie der KI-Analyse verwendet (`viewModelScope`).
*   **Navigation:** Eine einfache, Enum-basierte Navigation steuert die Anzeige der Hauptbildschirme (`Dashboard`, `Verlauf`, etc.) innerhalb einer `Scaffold`-Struktur mit einer `BottomAppBar`.