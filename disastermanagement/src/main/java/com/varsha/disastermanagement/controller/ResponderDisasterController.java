package com.varsha.disastermanagement.controller;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.service.DisasterEventService;
import com.varsha.disastermanagement.enums.DisasterType;
import com.varsha.disastermanagement.SeverityLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/responder/disasters")
@PreAuthorize("hasRole('RESPONDER')")
public class ResponderDisasterController {

    private static final Logger logger = LoggerFactory.getLogger(ResponderDisasterController.class);

    @Autowired
    private DisasterEventService disasterEventService;

    @GetMapping("/verified")
    public ResponseEntity<List<DisasterEvent>> getVerifiedDisasters(
            @RequestParam(required = false) DisasterType disasterType,
            @RequestParam(required = false) SeverityLevel severity,
            @RequestParam(required = false) String locationName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        logger.info("Responder request for verified disasters with filters: type={}, severity={}, location={}, start={}, end={}", 
                   disasterType, severity, locationName, startDate, endDate);
        
        List<DisasterEvent> events = disasterEventService.getVerifiedEvents(
            disasterType, severity, locationName, startDate, endDate);
        
        return ResponseEntity.ok(events);
    }

    @GetMapping("/high-priority")
    public ResponseEntity<List<DisasterEvent>> getHighPriorityDisasters() {
        logger.info("Responder request for high priority disasters");
        
        List<DisasterEvent> events = disasterEventService.getVerifiedEvents(
            null, SeverityLevel.HIGH, null, null, null);
        events.addAll(disasterEventService.getVerifiedEvents(
            null, SeverityLevel.CRITICAL, null, null, null));
        
        return ResponseEntity.ok(events);
    }

    @GetMapping("/recent")
    public ResponseEntity<List<DisasterEvent>> getRecentDisasters() {
        logger.info("Responder request for recent disasters");
        
        LocalDateTime twentyFourHoursAgo = LocalDateTime.now().minusHours(24);
        List<DisasterEvent> events = disasterEventService.getVerifiedEvents(
            null, null, null, twentyFourHoursAgo, null);
        
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisasterEvent> getDisasterById(@PathVariable Long id) {
        logger.info("Responder request for disaster event with id: {}", id);
        
        return disasterEventService.getEventById(id)
                .filter(event -> event.getStatus().name().equals("VERIFIED"))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<List<DisasterEvent>> searchDisasters(@RequestParam String keyword) {
        logger.info("Responder search request for disasters with keyword: {}", keyword);
        
        List<DisasterEvent> events = disasterEventService.searchEvents(keyword);
        
        return ResponseEntity.ok(events);
    }
}
