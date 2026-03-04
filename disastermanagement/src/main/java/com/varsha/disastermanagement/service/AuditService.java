package com.varsha.disastermanagement.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditService {

    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);

    public void logAdminAction(String action, String username, String details) {
        String auditLog = String.format("[%s] ADMIN_ACTION: %s by user %s - %s", 
                                       LocalDateTime.now(), action, username, details);
        logger.info(auditLog);
    }

    public void logApiAccess(String endpoint, String username, String details) {
        String auditLog = String.format("[%s] API_ACCESS: %s by user %s - %s", 
                                       LocalDateTime.now(), endpoint, username, details);
        logger.info(auditLog);
    }

    public void logSecurityEvent(String eventType, String details) {
        String auditLog = String.format("[%s] SECURITY_EVENT: %s - %s", 
                                       LocalDateTime.now(), eventType, details);
        logger.warn(auditLog);
    }

    public void logDataModification(String operation, String entityType, Long entityId, String username) {
        String auditLog = String.format("[%s] DATA_MODIFICATION: %s on %s with ID %s by user %s", 
                                       LocalDateTime.now(), operation, entityType, entityId, username);
        logger.info(auditLog);
    }

    public void logExternalApiCall(String apiName, String status, String details) {
        String auditLog = String.format("[%s] EXTERNAL_API_CALL: %s - Status: %s - %s", 
                                       LocalDateTime.now(), apiName, status, details);
        logger.info(auditLog);
    }

    public void logAutoVerification(Long eventId, String reason) {
        String auditLog = String.format("[%s] AUTO_VERIFICATION: Event %s - Reason: %s", 
                                       LocalDateTime.now(), eventId, reason);
        logger.info(auditLog);
    }

    public void logFailedAuthentication(String username, String reason) {
        String auditLog = String.format("[%s] FAILED_AUTH: User %s - Reason: %s", 
                                       LocalDateTime.now(), username, reason);
        logger.warn(auditLog);
    }

    public void logFailedAuthorization(String username, String requiredRole, String endpoint) {
        String auditLog = String.format("[%s] FAILED_AUTHZ: User %s - Required Role: %s - Endpoint: %s", 
                                       LocalDateTime.now(), username, requiredRole, endpoint);
        logger.warn(auditLog);
    }
}
