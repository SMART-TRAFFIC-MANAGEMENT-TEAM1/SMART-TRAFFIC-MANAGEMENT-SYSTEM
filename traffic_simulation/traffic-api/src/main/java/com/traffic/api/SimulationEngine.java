package com.traffic.api;

import com.traffic.core.analytics.TrafficAnalyticsCollector;
import com.traffic.core.congestion.CongestionTracker;
import com.traffic.core.model.CityMap;
import com.traffic.core.routing.DynamicRouteOptimizer;
import com.traffic.core.routing.RouteFinder;
import com.traffic.core.signal.SignalControlMode;
import com.traffic.core.signal.TrafficSignalController;
import com.traffic.core.vehicle.Vehicle;
import com.traffic.core.vehicle.VehicleManager;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Authoritative shared simulation engine that encapsulates the city road network,
 * traffic signals, routing optimizer, vehicles, congestion tracking, and analytics.
 */
public class SimulationEngine {

    private static SimulationEngine instance;

    private final CityMap cityMap;
    private final TrafficSignalController signalController;
    private final VehicleManager vehicleManager;
    private final RouteFinder routeFinder;
    private final CongestionTracker congestionTracker;
    private final DynamicRouteOptimizer routeOptimizer;
    private final TrafficAnalyticsCollector analyticsCollector;

    private final List<Consumer<Vehicle>> vehicleSpawnListeners = new CopyOnWriteArrayList<>();

    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> simTask;

    private static final long TICK_MS = 100;
    private volatile double timeScale = 1.0;
    private volatile boolean paused = false;
    private volatile boolean clockDrivenByApp = false;

    public SimulationEngine() {
        cityMap = new CityMap();
        signalController = new TrafficSignalController(cityMap, 15.0, 1.5, 1.0);
        routeFinder = new RouteFinder();
        vehicleManager = new VehicleManager(cityMap);
        congestionTracker = new CongestionTracker(cityMap, vehicleManager);

        analyticsCollector = new TrafficAnalyticsCollector();
        vehicleManager.setAnalyticsCollector(analyticsCollector);

        signalController.setCongestionTracker(congestionTracker);
        signalController.setVehicleManager(vehicleManager);
        signalController.setControlMode(SignalControlMode.ADAPTIVE);

        routeOptimizer = new DynamicRouteOptimizer(cityMap, routeFinder);
        vehicleManager.setRouteOptimizer(routeOptimizer);

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sim-engine");
            t.setDaemon(true);
            return t;
        });
    }

    public static synchronized SimulationEngine getInstance() {
        if (instance == null) instance = new SimulationEngine();
        return instance;
    }

    public static synchronized void setInstance(SimulationEngine engine) {
        instance = engine;
    }

    public void addVehicleSpawnListener(Consumer<Vehicle> listener) {
        vehicleSpawnListeners.add(listener);
    }

    public void removeVehicleSpawnListener(Consumer<Vehicle> listener) {
        vehicleSpawnListeners.remove(listener);
    }

    public void notifyVehicleSpawned(Vehicle vehicle) {
        for (Consumer<Vehicle> l : vehicleSpawnListeners) {
            try {
                l.accept(vehicle);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void start() {
        if (simTask != null && !simTask.isDone()) return;
        simTask = scheduler.scheduleAtFixedRate(() -> {
            if (!paused && !clockDrivenByApp) {
                double delta = (TICK_MS / 1000.0) * timeScale;
                step(delta);
            }
        }, 0, TICK_MS, TimeUnit.MILLISECONDS);
        System.out.println("[SimEngine] Simulation started");
    }

    public void step(double deltaSec) {
        if (deltaSec > 0.2) deltaSec = 0.2;
        signalController.step(deltaSec);
        vehicleManager.step(deltaSec, signalController, congestionTracker);
        congestionTracker.step(deltaSec);
        if (analyticsCollector != null) {
            analyticsCollector.step(deltaSec, vehicleManager, congestionTracker, signalController);
        }
    }

    public void stop() { if (simTask != null) simTask.cancel(false); }

    public CityMap getCityMap() { return cityMap; }
    public TrafficSignalController getSignalController() { return signalController; }
    public VehicleManager getVehicleManager() { return vehicleManager; }
    public RouteFinder getRouteFinder() { return routeFinder; }
    public CongestionTracker getCongestionTracker() { return congestionTracker; }
    public DynamicRouteOptimizer getRouteOptimizer() { return routeOptimizer; }
    public TrafficAnalyticsCollector getAnalyticsCollector() { return analyticsCollector; }

    public void setPaused(boolean paused) { this.paused = paused; }
    public boolean isPaused() { return paused; }
    public void setTimeScale(double scale) { this.timeScale = scale; }
    public double getTimeScale() { return timeScale; }

    public void setClockDrivenByApp(boolean clockDrivenByApp) {
        this.clockDrivenByApp = clockDrivenByApp;
    }

    public boolean isClockDrivenByApp() {
        return clockDrivenByApp;
    }

    public void reset() {
        vehicleManager.clearVehicles();
        signalController.reset();
        congestionTracker.reset();
        if (analyticsCollector != null) {
            analyticsCollector.reset();
        }
    }
}