# Smart Traffic Management System

A real-time, dual-system traffic simulation and mobile telemetry platform built with **Java 17 (Maven, Javalin, JavaFX)** and **Flutter (Dart)**. The system simulates city traffic dynamics, adaptive traffic signals, emergency vehicle priority, and dynamic congestion-aware rerouting — streaming live telemetry over REST and WebSockets to both a desktop visualizer and a cross-platform Flutter client.

---

## Key Highlights

- **Real-Time Telemetry Streaming:** Javalin REST API + WebSocket server (`/ws/live`) pushing live vehicle positions, signal phases, and road conditions every `200 ms` with automatic client reconnection.
- **Physics & Anti-Collision Simulation:** Kinematics engine supporting cars, buses, and priority emergency ambulances with car-following spacing (`MIN_CAR_GAP = 16.0`), queueing at red lights, and full vehicle lifecycle management.
- **Dynamic Routing & Adaptive Signals:** Weighted Dijkstra shortest-path routing (`NORMAL`, `CONGESTED`, `CLOSED`), real-time diversion metadata on congested roads, multi-phase intersection signal plans (`Green` / `Yellow` / `All-Red`), and emergency green-wave preemption.
- **Multi-Client Architecture:** Synchronized JavaFX 2D desktop control HUD (`60 FPS` `AnimationTimer`) and Flutter client (Android & Web) with interactive Canvas maps, trip dispatching, fleet filtering, and reroute alerts.
- **Cloud-Ready Deployment:** Multi-stage Docker build for the headless Java backend (Render / Cloud Run) and environment-driven Flutter Web builds (`--dart-define=API_URL=...`) for Vercel.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Core Simulation** | Java 17, Maven (multi-module), JUnit 5.10.2 |
| **Backend API** | Javalin 6.3.0, Jackson 2.17.2, REST + WebSockets (`:7070`), SLF4J |
| **Desktop Visualizer** | JavaFX 21.0.2 (`Canvas`, `AnimationTimer`) |
| **Mobile & Web Client** | Flutter (>= 3.10), Dart (>= 3.0), `http`, `web_socket_channel`, Material 3 |
| **Deployment** | Docker (multi-stage Temurin 17), Render (Backend), Vercel (Flutter Web) |

---

## System Architecture

```text
[Srinikh: Kinematics, Vehicles & Queues]   [Sharvill: Dijkstra, Signals & Analytics]
                   ▲                                         ▲
                   │               (traffic-core)            │
                   └────────────────────┬────────────────────┘
                                        │
                        [Akhil: JavaFX Desktop Visualizer]
                                        │
                   [Karthik: Javalin REST + WebSocket API]
                                        ▲
                            (HTTP :7070 / WS /ws/live)
                                        ▼
                      [Harsha: Flutter Mobile & Web App]
```

### Collaboration Bridges

1. **Harsha ↔ Karthik:** Harsha consumes typed vehicle, road, and signal streams for mobile widgets; Karthik maintains `live_traffic_repository.dart`, `JsonMapper.java`, and REST/WebSocket synchronization.
2. **Karthik ↔ Srinikh, Sharvill & Akhil:** Karthik pulls simulation snapshots from `SimulationEngine` and exposes them over HTTP/WebSocket; Srinikh and Sharvill supply vehicle, congestion, routing, and signal state data.
3. **Srinikh & Sharvill ↔ Akhil:** Akhil renders the live output of `VehicleManager`, `CongestionTracker`, and `TrafficSignalController` on the JavaFX Canvas.

---

## REST & WebSocket API

Base URL: `http://localhost:7070` (configurable via `PORT` environment variable)

| Protocol | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/status` | Server health check |
| `GET` | `/api/map` | Full city map (intersections, roads, landmarks, signals) |
| `GET` | `/api/signals` | Live signal states across all intersections |
| `GET` | `/api/vehicles` | Active vehicle list and telemetry |
| `POST` | `/api/route` | Dijkstra / congestion-aware route calculation |
| `POST` | `/api/spawn` | Spawn vehicle (user trips synced with desktop HUD) |
| `POST` | `/api/control` | Pause, resume, reset, or adjust simulation speed |
| `POST` | `/api/congestion` | Trigger congestion and road-closure scenarios |
| `WS` | `/ws/live` | Live simulation telemetry stream (`200 ms` interval) |

---

## Team Allocation & Repository Ownership

All tracked project files are explicitly owned by one of five members across two tracks.

| Member | Track | Role | Core Scope |
| :--- | :--- | :--- | :--- |
| **Harsha** | App & Backend | Mobile UI/UX & Flutter App Engineer | Screens, custom canvas map, widgets, themes, Android/Web config, screenshots |
| **Karthik** | App & Backend | API Server, Data Integration & DevOps Engineer | Javalin REST/WS API, Flutter repositories & models, tests, Docker/deployment config |
| **Srinikh** | Traffic Simulation | Simulation Core & Vehicle Dynamics Engineer | Vehicle kinematics, car-following, anti-collision, road network model, congestion queues |
| **Sharvill** | Traffic Simulation | Routing Algorithms & Signal Control Engineer | Dijkstra routing, dynamic rerouting, signal phase plans, emergency priority, analytics |
| **Akhil** | Traffic Simulation | Desktop GUI & Simulation Visualizer Engineer | JavaFX Canvas rendering, HUD controls, build/launcher scripts, preview assets |

### Track 1: App Development & Backend

#### Harsha — Mobile UI/UX & Flutter App Engineer
- **Owned Paths:**
  - `lib/main.dart`, `lib/screens/`, `lib/widgets/`, `lib/theme/`
  - `assets/`, `android/`, `web/`
  - `pubspec.yaml`, `pubspec.lock`, `analysis_options.yaml`
  - `docs/screenshots/`
- **Key Files:** `home_screen.dart`, `journey_screen.dart`, `vehicles_screen.dart`, `vehicle_details_screen.dart`, `virtual_city_map_widget.dart`, `traffic_map_container.dart`, `vehicle_card.dart`, `app_theme.dart`
- **Responsibilities:**
  1. Build and refine the interactive `CustomPainter` city map (`virtual_city_map_widget.dart`) showing live vehicles, road congestion colors, and signal heads.
  2. Maintain the validated Start Journey dispatch flow (`journey_screen.dart`) with vehicle type selection and duplicate trip checks.
  3. Design the Fleet Telemetry screen (`vehicles_screen.dart`) with filter chips, search bar, ETA display, and status badges.
  4. Implement incident and rerouting notification dialogs/toasts and maintain Android & Web app targets.

#### Karthik — API Server, Data Integration & DevOps Engineer
- **Owned Paths:**
  - `traffic_simulation/traffic-api/pom.xml`, `traffic_simulation/traffic-api/src/`
  - `lib/services/`, `lib/models/`, `test/`
  - `traffic_simulation/Dockerfile`, `.gitignore`, `README.md`
- **Key Files:** `TrafficApiServer.java`, `SimulationEngine.java`, `JsonMapper.java`, `live_traffic_repository.dart`, `traffic_repository.dart`, `demo_traffic_repository.dart`, `vehicle.dart`, `road.dart`, `traffic_state.dart`
- **Responsibilities:**
  1. Maintain and extend Javalin REST endpoints and the `200 ms` WebSocket push stream (`/ws/live`).
  2. Manage real-time stream subscriptions, automatic reconnection, and environment-based URL resolution (`API_URL` / `API_HOST` / `API_PORT`) in `live_traffic_repository.dart`.
  3. Keep Java DTOs (`JsonMapper.java`) and Dart models (`lib/models/`) strictly synchronized, covered by `test/repository_test.dart` and `test/widget_test.dart`.
  4. Maintain the multi-stage backend `Dockerfile` for cloud deployment on Render.

### Track 2: Traffic Simulation

#### Srinikh — Simulation Core & Vehicle Dynamics Engineer
- **Owned Paths:**
  - `traffic_simulation/traffic-core/pom.xml`
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/vehicle/`
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/model/`
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/congestion/`
  - `traffic_simulation/traffic-core/src/test/java/com/traffic/core/vehicle/`
  - `traffic_simulation/traffic-core/src/test/java/com/traffic/core/congestion/`
- **Key Files:** `Vehicle.java`, `VehicleManager.java`, `VehicleType.java`, `VehicleStatus.java`, `CityMap.java`, `Road.java`, `Intersection.java`, `CongestionTracker.java`, `ApproachQueue.java`, `VehicleSimulationTest.java`, `CongestionTrackerTest.java`
- **Responsibilities:**
  1. Implement vehicle kinematics (speed limits, acceleration, deceleration, stop-line offset).
  2. Enforce car-following spacing (`MIN_CAR_GAP = 16.0`) and prevent vehicle overlaps/collisions.
  3. Support Cars, Buses, and priority Emergency Ambulances across departure, queueing, traversal, arrival, and cleanup lifecycles.
  4. Track per-approach queue lengths and road congestion metrics (`CongestionTracker`).

#### Sharvill — Routing Algorithms & Signal Control Engineer
- **Owned Paths:**
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/routing/`
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/signal/`
  - `traffic_simulation/traffic-core/src/main/java/com/traffic/core/analytics/`
  - `traffic_simulation/traffic-core/src/test/java/com/traffic/core/routing/`
  - `traffic_simulation/traffic-core/src/test/java/com/traffic/core/signal/`
  - `traffic_simulation/traffic-core/src/test/java/com/traffic/core/analytics/`
- **Key Files:** `RouteFinder.java`, `DynamicRouteOptimizer.java`, `Route.java`, `TrafficSignalController.java`, `SignalPhase.java`, `SignalPlan.java`, `TrafficMovement.java`, `TrafficAnalyticsCollector.java`
- **Responsibilities:**
  1. Optimize weighted Dijkstra shortest-path routing for `NORMAL`, `CONGESTED`, and `CLOSED` road edges.
  2. Implement real-time dynamic rerouting with diversion metadata when active paths become congested.
  3. Manage intersection signal plans (Green, Yellow, All-Red intervals) for junctions `J2`, `J4`, `J5`, `J6`, `J7`, `J8`, and `J9`.
  4. Develop emergency vehicle priority (signal preemption / green wave) and comparative signal-mode analytics (`TrafficAnalyticsCollector`).

#### Akhil — Desktop GUI & Simulation Visualizer Engineer
- **Owned Paths:**
  - `traffic_simulation/traffic-desktop/`
  - `traffic_simulation/pom.xml`
  - `traffic_simulation/run-map.bat`, `traffic_simulation/start-api.bat`, `traffic_simulation/compile.bat`, `run-desktop-simulator.bat`
  - `traffic_simulation/full_app_preview.png`, `traffic_simulation/map_preview.png`
- **Key Files:** `TrafficDesktopApp.java`, `Launcher.java`, `MapCanvasRenderer.java`, `run-map.bat`, `start-api.bat`, `compile.bat`, `run-desktop-simulator.bat`
- **Responsibilities:**
  1. Maintain the JavaFX `AnimationTimer` render loop in `MapCanvasRenderer.java` for smooth `60 FPS` graphics.
  2. Render roads, lane markings, junction boxes, 3-aspect traffic signals, and oriented vehicles.
  3. Build interactive simulator controls: Play/Pause, speed multipliers (`1x`, `2x`, `5x`), vehicle spawning, and scenarios (*Rush Hour*, *Clear All*, *Close Road*).
  4. Maintain reliable cross-machine Windows build and launch scripts.

---

## Excluded Directories (Generated & Local Files)

The following paths are intentionally excluded from version control / team scope:
- `.dart_tool/` — Flutter SDK generated cache
- `build/` and `android/build/` — Flutter & Gradle build outputs
- `traffic_simulation/*/target/` — Maven compiled classes and JARs
- `.git/` — Git metadata
- `finalTrafficManagement/` — Legacy backup folder
- `repomix-output.xml` and `traffic_simulation/**/*_cp.txt` — Machine-generated exports and classpath dumps

---

## Quick Start

### 1. Run Locally
- **Desktop Visualizer + API Server:**
  ```powershell
  .\run-desktop-simulator.bat
  ```
- **Headless Java API Server only (port `7070`):**
  ```powershell
  .\traffic_simulation\start-api.bat
  ```
- **Flutter Client (tests + app):**
  ```powershell
  flutter pub get
  flutter test
  flutter run
  ```
  Override the backend host when testing on a physical device over Wi-Fi/hotspot:
  ```powershell
  flutter run --dart-define=API_HOST=<YOUR_LAPTOP_IP>
  ```
  Or forward port `7070` over USB:
  ```powershell
  adb reverse tcp:7070 tcp:7070
  ```

### 2. Cloud Deployment (Render + Vercel)
- **Java Backend (Render / Cloud Run):**
  - Root directory: `traffic_simulation`
  - Build: `Dockerfile` (multi-stage Maven build packaging `traffic-core` + `traffic-api` without JavaFX)
  - Health check: `/api/status`
- **Flutter Web Frontend (Vercel):**
  ```bash
  flutter build web --release --dart-define=API_URL=https://<your-backend-domain>
  ```
  Publish directory: `build/web`
