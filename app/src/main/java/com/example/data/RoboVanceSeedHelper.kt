package com.example.data

import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/**
 * Admin-triggered starter catalog initializer for Robo Vance workspaces.
 * Seeds only robotics catalog items (curriculum, projects, hardware inventory SKUs, events)
 * and never creates fake user credentials or passwords.
 */
class RoboVanceSeedHelper(private val repo: RoboVanceRepository) {
    suspend fun initializeStarterCatalog(actor: UserProfile): Result<Unit> =
        repo.safeWrite("starter_catalog", OperationType.WRITE) {
            val uid = repo.requireUserId()
            val db = repo.db

            val curriculumRows = listOf(
                Triple(3L, 1L, "Exploring Simple Circuits") to Triple("LEDs, switches, and safe battery circuits", "LED Pack, Coin Cell, Copper Tape", "Build a greeting card circuit"),
                Triple(5L, 1L, "Introduction to Sensors") to Triple("How IR and light sensors detect changes", "LDR Sensor, Buzzer, Jumper Wires", "Smart night-lamp bench test"),
                Triple(6L, 1L, "Arduino UNO Foundations") to Triple("Digital pins, loops, and PWM control", "Arduino UNO, Breadboard, 220Ω Resistors", "Traffic light sequence controller"),
                Triple(8L, 2L, "Ultrasonic Distance Robotics") to Triple("Measuring distance using echo pulses", "HC-SR04, Servo Motor, L298N", "Obstacle scanner prototype"),
                Triple(10L, 1L, "IoT Automation with ESP32") to Triple("Wi-Fi telemetry and relay automation", "ESP32 DevKit, DHT11, Relay Module", "Classroom climate monitor"),
                Triple(12L, 3L, "Autonomous Navigation Lab") to Triple("PID line tracking and sensor fusion", "ESP32, IR Array, BO Motors, Li-Ion Pack", "High-speed line follower robot"),
            )
            curriculumRows.forEach { (meta, details) ->
                db.collection("curriculum").document().set(
                    mapOf(
                        "classLevel" to meta.first,
                        "unitNumber" to meta.second,
                        "unitTitle" to "Unit ${meta.second}: ${meta.third}",
                        "lessonTitle" to meta.third,
                        "description" to details.first,
                        "objectives" to "Understand core hardware safety, wiring accuracy, and iterative testing.",
                        "duration" to "45 min",
                        "coreConcepts" to details.first,
                        "suggestedHardware" to details.second,
                        "practicalActivities" to details.third,
                        "projectName" to details.third,
                        "published" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val projects = listOf(
                mapOf(
                    "name" to "Obstacle Avoiding Robot",
                    "classLevel" to 6L,
                    "difficulty" to ProjectDifficulty.BEGINNER.name,
                    "description" to "Autonomous rover using an HC-SR04 ultrasonic sensor to scan and steer around barriers.",
                    "components" to "Arduino UNO, HC-SR04 Sensor, L298N Driver, 2 BO Motors, Chassis, 7.4V Battery",
                    "circuitDiagram" to "TRIG->D9, ECHO->D10, IN1-4->D4-D7",
                    "wiringInstructions" to "1. Mount BO motors to chassis. 2. Connect L298N OUT1-4 to motors. 3. Wire TRIG to D9 and ECHO to D10. 4. Share GND between battery and Arduino.",
                    "workingPrinciple" to "Emits ultrasonic pulses, measures echo flight time to compute distance, turns right if obstacle < 20 cm.",
                    "programmingCode" to "const int TRIG = 9, ECHO = 10;\nvoid setup() {\n  pinMode(TRIG, OUTPUT);\n  pinMode(ECHO, INPUT);\n}\nvoid loop() {\n  // Read distance & steer motors\n}",
                    "pptUrl" to "",
                    "pdfUrl" to "",
                    "published" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                mapOf(
                    "name" to "Smart Irrigation Monitor",
                    "classLevel" to 8L,
                    "difficulty" to ProjectDifficulty.INTERMEDIATE.name,
                    "description" to "Soil moisture sensing station that automatically waters plants via a mini pump relay.",
                    "components" to "ESP32 DevKit, Soil Moisture Sensor, 5V Relay, Mini Pump, Tubing",
                    "circuitDiagram" to "Sensor A0->GPIO34, Relay IN->GPIO26",
                    "wiringInstructions" to "1. Power sensor from 3.3V. 2. Connect analog output to GPIO34. 3. Wire relay trigger to GPIO26.",
                    "workingPrinciple" to "Compares moisture reading against threshold; triggers pump relay when soil drops dry.",
                    "programmingCode" to "int sensorPin = 34;\nint relayPin = 26;\nvoid loop() {\n  int val = analogRead(sensorPin);\n  digitalWrite(relayPin, val > 2600 ? HIGH : LOW);\n}",
                    "pptUrl" to "",
                    "pdfUrl" to "",
                    "published" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            projects.forEach { db.collection("projects").document().set(it).await() }

            val inventoryCatalog = listOf(
                Triple("Arduino UNO R3", "Microcontroller", 45L),
                Triple("ESP32 DevKit V1", "IoT Board", 30L),
                Triple("HC-SR04 Ultrasonic Sensor", "Sensors", 60L),
                Triple("L298N Motor Driver", "Motor Driver", 35L),
                Triple("BO Gear Motor Set", "Motors", 50L),
                Triple("Jumper Wire Bundle (M-M/M-F)", "Wires", 80L),
                Triple("Li-Ion 7.4V Battery Pack", "Batteries", 25L),
                Triple("Robo Vance Starter Kit", "Robotics Kits", 20L),
            )
            inventoryCatalog.forEach { (name, cat, qty) ->
                db.collection("inventory").document().set(
                    mapOf(
                        "name" to name,
                        "category" to cat,
                        "sku" to "RV-${cat.take(3).uppercase()}-${qty}",
                        "quantity" to qty,
                        "minThreshold" to 10L,
                        "condition" to if (qty <= 10L) "LOW_STOCK" else "GOOD",
                        "schoolId" to "",
                        "catalogItem" to true,
                        "requestedBy" to "",
                        "requestedByName" to "",
                        "requestStatus" to "NONE",
                        "notes" to "Standard company lab stock",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            db.collection("announcements").document().set(
                mapOf(
                    "title" to "Welcome to Robo Vance Workspace",
                    "message" to "Build • Automate • Innovate. Core curriculum units and hardware catalog are now ready for partner schools.",
                    "audience" to "ALL",
                    "schoolId" to "",
                    "authorName" to actor.fullName,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("events").document().set(
                mapOf(
                    "title" to "Quarterly Teacher Robotics Workshop",
                    "eventType" to EventType.TRAINING.name,
                    "date" to "2026-12-28",
                    "timeLabel" to "10:00 AM",
                    "location" to "Robo Vance Training Lab",
                    "description" to "Hands-on ESP32 and Arduino curriculum onboarding for school teachers.",
                    "visibility" to "ALL",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            repo.logActivityInternal(uid, actor.fullName, actor.role, "SEED_CATALOG", "SYSTEM", "Initialized starter robotics catalog")
        }
}
