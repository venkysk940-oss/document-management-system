package com.dms.observer;

/**
 * Interface representing a subscriber in the Observer Pattern.
 * Listens for system audit events and acts upon them.
 */
public interface AuditObserver {
    
    /**
     * Triggered when a new audit event is published.
     */
    void onAuditEvent(AuditEvent event);
}
