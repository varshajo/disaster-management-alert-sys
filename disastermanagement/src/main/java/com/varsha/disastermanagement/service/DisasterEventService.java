package com.varsha.disastermanagement.service;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.repository.DisasterEventRepository;
import com.varsha.disastermanagement.enums.DisasterType;
import com.varsha.disastermanagement.SeverityLevel;
import com.varsha.disastermanagement.Status;
import com.varsha.disastermanagement.service.AuditService;
import com.varsha.disastermanagement.security.SecurityValidationService;
import com.varsha.disastermanagement.controller.DisasterEventSseController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DisasterEventService {

    private static final Logger logger = LoggerFactory.getLogger(DisasterEventService.class);

    @Autowired
    private DisasterEventRepository disasterEventRepository;

    @Autowired
    private EarthquakeApiService earthquakeApiService;

    @Autowired
    private WeatherApiService weatherApiService;

    @Autowired(required = false)
    private AuditService auditService;

    @Autowired
    private SecurityValidationService securityValidationService;

    public List<DisasterEvent> getVerifiedEvents(DisasterType disasterType, SeverityLevel severity, 
                                                 String locationName, LocalDateTime startDate, LocalDateTime endDate) {
        logger.info("Fetching verified events with filters: type={}, severity={}, location={}, start={}, end={}", 
                   disasterType, severity, locationName, startDate, endDate);
        
        return disasterEventRepository.findVerifiedEventsWithFilters(disasterType, severity, locationName, startDate, endDate);
    }

    public List<DisasterEvent> getPendingEvents() {
        logger.info("Fetching pending disaster events");
        return disasterEventRepository.findByStatusOrderByCreatedAtDesc(Status.PENDING);
    }

    public DisasterEvent approveEvent(Long eventId, String approvedBy) {
        logger.info("Approving disaster event {} by {}", eventId, approvedBy);
        
        Optional<DisasterEvent> eventOpt = disasterEventRepository.findById(eventId);
        if (eventOpt.isEmpty()) {
            throw new RuntimeException("Disaster event not found with id: " + eventId);
        }

        DisasterEvent event = eventOpt.get();
        event.setStatus(Status.VERIFIED);
        event.setApprovedBy(approvedBy);
        event.setApprovedAt(LocalDateTime.now());
        event.setAutoApproved(false);

        DisasterEvent savedEvent = disasterEventRepository.save(event);
        logger.info("Disaster event {} approved successfully", eventId);
        
        return savedEvent;
    }

    public DisasterEvent rejectEvent(Long eventId, String rejectedBy) {
        logger.info("Rejecting disaster event {} by {}", eventId, rejectedBy);
        
        Optional<DisasterEvent> eventOpt = disasterEventRepository.findById(eventId);
        if (eventOpt.isEmpty()) {
            throw new RuntimeException("Disaster event not found with id: " + eventId);
        }

        DisasterEvent event = eventOpt.get();
        event.setStatus(Status.REJECTED);
        event.setApprovedBy(rejectedBy);
        event.setApprovedAt(LocalDateTime.now());
        event.setAutoApproved(false);

        DisasterEvent savedEvent = disasterEventRepository.save(event);
        logger.info("Disaster event {} rejected successfully", eventId);
        
        return savedEvent;
    }

    public void deleteEvent(Long eventId) {
        logger.info("Deleting disaster event {}", eventId);
        
        if (!disasterEventRepository.existsById(eventId)) {
            throw new RuntimeException("Disaster event not found with id: " + eventId);
        }

        disasterEventRepository.deleteById(eventId);
        logger.info("Disaster event {} deleted successfully", eventId);
    }

    @CacheEvict(value = "disasterEvents", allEntries = true)
    public DisasterEvent saveEvent(DisasterEvent event) {
        logger.info("Saving disaster event: {}", event.getTitle());
        
        if (!securityValidationService.isValidDisasterEvent(event)) {
            throw new IllegalArgumentException("Invalid disaster event data detected");
        }
        
        if (event.getId() == null) {
            event.setCreatedAt(LocalDateTime.now());
        }
        
        if (event.getStatus() == null) {
            event.setStatus(Status.PENDING);
        }

        DisasterEvent savedEvent = disasterEventRepository.save(event);
        logger.info("Disaster event saved with id: {}", savedEvent.getId());
        
        auditService.logDataModification("CREATE", "DisasterEvent", savedEvent.getId(), 
                                       savedEvent.getCreatedBy() != null ? savedEvent.getCreatedBy() : "SYSTEM");
        
        return savedEvent;
    }

    public void syncExternalApiData() {
        logger.info("Starting external API data sync");
        
        try {
            List<DisasterEvent> earthquakes = earthquakeApiService.getRecentEarthquakes();
            logger.info("Fetched {} earthquakes from USGS API", earthquakes.size());
            auditService.logExternalApiCall("USGS", "SUCCESS", "Fetched " + earthquakes.size() + " earthquakes");
            
            for (DisasterEvent earthquake : earthquakes) {
                if (!isDuplicateEvent(earthquake)) {
                    saveEvent(earthquake);
                    logger.info("Saved new earthquake event: {}", earthquake.getTitle());
                }
            }

            List<DisasterEvent> storms = weatherApiService.getStormAlerts();
            logger.info("Fetched {} storm alerts from OpenWeather API", storms.size());
            auditService.logExternalApiCall("OpenWeather", "SUCCESS", "Fetched " + storms.size() + " storm alerts");
            
            for (DisasterEvent storm : storms) {
                if (!isDuplicateEvent(storm)) {
                    saveEvent(storm);
                    logger.info("Saved new storm event: {}", storm.getTitle());
                }
            }

            List<DisasterEvent> floods = weatherApiService.getFloodAlerts();
            logger.info("Fetched {} flood alerts from OpenWeather API", floods.size());
            auditService.logExternalApiCall("OpenWeather", "SUCCESS", "Fetched " + floods.size() + " flood alerts");
            
            for (DisasterEvent flood : floods) {
                if (!isDuplicateEvent(flood)) {
                    saveEvent(flood);
                    logger.info("Saved new flood event: {}", flood.getTitle());
                }
            }
            
        } catch (Exception e) {
            logger.error("Error during external API sync: {}", e.getMessage(), e);
        }
        
        logger.info("External API data sync completed");
    }

    public void autoVerifyCriticalEvents() {
        logger.info("Starting auto-verification of critical events");
        
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(5);
        List<DisasterEvent> criticalPendingEvents = 
            disasterEventRepository.findCriticalPendingEventsOlderThan(SeverityLevel.CRITICAL, cutoffTime);
        
        logger.info("Found {} critical pending events older than 5 minutes", criticalPendingEvents.size());
        
        for (DisasterEvent event : criticalPendingEvents) {
            event.setStatus(Status.VERIFIED);
            event.setApprovedBy("AUTO_VERIFICATION");
            event.setApprovedAt(LocalDateTime.now());
            event.setAutoApproved(true);
            
            DisasterEvent savedEvent = disasterEventRepository.save(event);
            logger.info("Auto-verified critical event: {}", event.getTitle());
            
            auditService.logAutoVerification(event.getId(), "Critical severity older than 5 minutes");
        }
        
        logger.info("Auto-verification of critical events completed");
    }

    public List<DisasterEvent> searchEvents(String keyword) {
        logger.info("Searching disasters with keyword: {}", keyword);
        return disasterEventRepository.findByLocationNameContainingIgnoreCaseAndStatus(keyword, Status.VERIFIED);
    }

    private boolean isDuplicateEvent(DisasterEvent event) {
        return disasterEventRepository.existsBySourceAndEventTimeAndLatitudeAndLongitude(
            event.getSource(), event.getEventTime(), event.getLatitude(), event.getLongitude());
    }

    public List<DisasterEvent> getAllEvents() {
        return disasterEventRepository.findAll();
    }

    public Optional<DisasterEvent> getEventById(Long eventId) {
        return disasterEventRepository.findById(eventId);
    }
}
