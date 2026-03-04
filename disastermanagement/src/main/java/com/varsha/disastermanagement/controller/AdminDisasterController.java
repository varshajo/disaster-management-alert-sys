package com.varsha.disastermanagement.controller;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.service.DisasterEventService;
import com.varsha.disastermanagement.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/admin/disasters")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDisasterController {

    private static final Logger logger = LoggerFactory.getLogger(AdminDisasterController.class);

    @Autowired
    private DisasterEventService disasterEventService;

    @Autowired
    private AuditService auditService;

    @Autowired(required = false)
    private DisasterEventSseController sseController;

    @GetMapping("/pending")
    public ResponseEntity<List<DisasterEvent>> getPendingDisasters() {
        logger.info("Admin requesting pending disaster events");
        List<DisasterEvent> pendingEvents = disasterEventService.getPendingEvents();
        return ResponseEntity.ok(pendingEvents);
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<DisasterEvent> approveDisaster(@PathVariable Long id, Principal principal) {
        logger.info("Admin {} approving disaster event {}", principal.getName(), id);
        try {
            DisasterEvent approvedEvent = disasterEventService.approveEvent(id, principal.getName());
            auditService.logAdminAction("APPROVE_DISASTER", principal.getName(), "Event ID: " + id);
            
            if (sseController != null) {
                sseController.broadcastVerifiedDisaster(approvedEvent);
            }
            
            return ResponseEntity.ok(approvedEvent);
        } catch (Exception e) {
            logger.error("Error approving disaster event {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<DisasterEvent> rejectDisaster(@PathVariable Long id, Principal principal) {
        logger.info("Admin {} rejecting disaster event {}", principal.getName(), id);
        try {
            DisasterEvent rejectedEvent = disasterEventService.rejectEvent(id, principal.getName());
            auditService.logAdminAction("REJECT_DISASTER", principal.getName(), "Event ID: " + id);
            
            if (sseController != null) {
                sseController.broadcastRejectedDisaster(rejectedEvent);
            }
            
            return ResponseEntity.ok(rejectedEvent);
        } catch (Exception e) {
            logger.error("Error rejecting disaster event {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDisaster(@PathVariable Long id, Principal principal) {
        logger.info("Admin {} deleting disaster event {}", principal.getName(), id);
        try {
            disasterEventService.deleteEvent(id);
            auditService.logAdminAction("DELETE_DISASTER", principal.getName(), "Event ID: " + id);
            
            if (sseController != null) {
                sseController.broadcastDeletedDisaster(id);
            }
            
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            logger.error("Error deleting disaster event {}: {}", id, e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/sync")
    public ResponseEntity<String> triggerSync() {
        logger.info("Admin triggered manual external API sync");
        try {
            disasterEventService.syncExternalApiData();
            auditService.logAdminAction("MANUAL_SYNC", "ADMIN", "Manual external API sync triggered");
            return ResponseEntity.ok("External API sync completed successfully");
        } catch (Exception e) {
            logger.error("Error during manual API sync: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Sync failed: " + e.getMessage());
        }
    }

    @PostMapping("/auto-verify")
    public ResponseEntity<String> triggerAutoVerify() {
        logger.info("Admin triggered manual auto-verification");
        try {
            disasterEventService.autoVerifyCriticalEvents();
            auditService.logAdminAction("MANUAL_AUTO_VERIFY", "ADMIN", "Manual auto-verification triggered");
            return ResponseEntity.ok("Auto-verification completed successfully");
        } catch (Exception e) {
            logger.error("Error during manual auto-verification: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Auto-verification failed: " + e.getMessage());
        }
    }
}
