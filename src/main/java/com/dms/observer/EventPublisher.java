package com.dms.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * EventPublisher manages the subscription lifecycle of observers and publishes
 * events to them. To prevent database I/O bottlenecks in the user thread, it
 * dispatches notifications asynchronously to a single-threaded background executor.
 * 
 * Implements the Singleton Pattern.
 */
public class EventPublisher {

    private static volatile EventPublisher instance;
    private final List<AuditObserver> observers = new CopyOnWriteArrayList<>();
    
    // Asynchronous processor to handle logging in the background (concurrency requirement)
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Audit-Logging-Executor");
        thread.setDaemon(true); // Daemon threads auto-shutdown when program exits
        return thread;
    });

    // Private constructor (Singleton Pattern)
    private EventPublisher() {}

    /**
     * Gets the thread-safe singleton instance.
     */
    public static EventPublisher getInstance() {
        if (instance == null) {
            synchronized (EventPublisher.class) {
                if (instance == null) {
                    instance = new EventPublisher();
                }
            }
        }
        return instance;
    }

    /**
     * Registers a new observer.
     */
    public void register(AuditObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    /**
     * Unregisters an existing observer.
     */
    public void unregister(AuditObserver observer) {
        observers.remove(observer);
    }

    /**
     * Publishes an event to all registered observers. The delivery is scheduled
     * on a background thread to prevent latency on CLI interactions.
     */
    public void publish(AuditEvent event) {
        if (event == null) return;
        for (AuditObserver observer : observers) {
            executor.submit(() -> {
                try {
                    observer.onAuditEvent(event);
                } catch (Exception e) {
                    System.err.println("[Async Error] Failed to process audit log event: " + e.getMessage());
                }
            });
        }
    }

    /**
     * Clean up the thread pool.
     */
    public void shutdown() {
        executor.shutdown();
    }
}
