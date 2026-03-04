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
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/disasters")
public class PublicDisasterController {

    private static final Logger logger = LoggerFactory.getLogger(PublicDisasterController.class);

    @Autowired
    private DisasterEventService disasterEventService;

    @GetMapping
    public ResponseEntity<List<DisasterEvent>> getVerifiedDisasters(
            @RequestParam(required = false) DisasterType disasterType,
            @RequestParam(required = false) SeverityLevel severity,
            @RequestParam(required = false) String locationName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        logger.info("Public request for verified disasters with filters: type={}, severity={}, location={}, start={}, end={}", 
                   disasterType, severity, locationName, startDate, endDate);
        
        List<DisasterEvent> events = disasterEventService.getVerifiedEvents(
            disasterType, severity, locationName, startDate, endDate);
        
        return ResponseEntity.ok(events);
    }

    @GetMapping("/search")
    public ResponseEntity<List<DisasterEvent>> searchDisasters(@RequestParam String keyword) {
        logger.info("Public search request for disasters with keyword: {}", keyword);
        
        List<DisasterEvent> events = disasterEventService.searchEvents(keyword);
        
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisasterEvent> getDisasterById(@PathVariable Long id) {
        logger.info("Public request for disaster event with id: {}", id);
        
        return disasterEventService.getEventById(id)
                .filter(event -> event.getStatus().name().equals("VERIFIED"))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/types")
    public ResponseEntity<DisasterType[]> getDisasterTypes() {
        logger.info("Public request for disaster types");
        return ResponseEntity.ok(DisasterType.values());
    }

    @GetMapping("/severities")
    public ResponseEntity<SeverityLevel[]> getSeverityLevels() {
        logger.info("Public request for severity levels");
        return ResponseEntity.ok(SeverityLevel.values());
    }
}
