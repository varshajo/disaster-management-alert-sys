package com.varsha.disastermanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.repository.DisasterEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/disasters")
public class DisasterEventSseController {

    private static final Logger logger = LoggerFactory.getLogger(DisasterEventSseController.class);

    @Autowired
    private DisasterEventRepository disasterEventRepository;

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    
    @Autowired
    private ObjectMapper objectMapper;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamDisasterEvents() {
        logger.info("New SSE connection established");
        
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        emitters.add(emitter);

        emitter.onCompletion(() -> {
            emitters.remove(emitter);
            logger.info("SSE connection completed");
        });

        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            logger.info("SSE connection timed out");
        });

        try {
            List<DisasterEvent> verifiedEvents = disasterEventRepository.findByStatusOrderByCreatedAtDesc(com.varsha.disastermanagement.Status.VERIFIED);
            emitter.send(SseEmitter.event()
                    .name("initial-data")
                    .data(objectMapper.writeValueAsString(verifiedEvents)));
        } catch (IOException e) {
            logger.error("Error sending initial data: {}", e.getMessage());
            emitter.completeWithError(e);
        }

        return emitter;
    }

    public void broadcastDisasterUpdate(DisasterEvent event, String action) {
        logger.info("Broadcasting disaster update: {} for event {}", action, event.getId());
        
        try {
            String eventData = objectMapper.writeValueAsString(event);
            emitters.removeIf(emitter -> {
                try {
                    emitter.send(SseEmitter.event()
                            .name(action)
                            .data(eventData));
                    return false;
                } catch (IOException e) {
                    logger.error("Error sending SSE event, removing emitter: {}", e.getMessage());
                    emitter.completeWithError(e);
                    return true;
                }
            });
        } catch (Exception e) {
            logger.error("Error broadcasting disaster update: {}", e.getMessage());
        }
    }

    public void broadcastNewDisaster(DisasterEvent event) {
        broadcastDisasterUpdate(event, "new-disaster");
    }

    public void broadcastVerifiedDisaster(DisasterEvent event) {
        broadcastDisasterUpdate(event, "verified-disaster");
    }

    public void broadcastRejectedDisaster(DisasterEvent event) {
        broadcastDisasterUpdate(event, "rejected-disaster");
    }

    public void broadcastDeletedDisaster(Long eventId) {
        logger.info("Broadcasting disaster deletion: {}", eventId);
        
        emitters.removeIf(emitter -> {
            try {
                emitter.send(SseEmitter.event()
                        .name("deleted-disaster")
                        .data(String.valueOf(eventId)));
                return false;
            } catch (IOException e) {
                logger.error("Error sending deletion event, removing emitter: {}", e.getMessage());
                emitter.completeWithError(e);
                return true;
            }
        });
    }
}
