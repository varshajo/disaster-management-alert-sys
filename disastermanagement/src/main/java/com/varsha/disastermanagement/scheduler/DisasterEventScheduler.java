package com.varsha.disastermanagement.scheduler;

import com.varsha.disastermanagement.service.DisasterEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DisasterEventScheduler {

    private static final Logger logger = LoggerFactory.getLogger(DisasterEventScheduler.class);

    @Autowired
    private DisasterEventService disasterEventService;

    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void autoVerifyCriticalEvents() {
        logger.info("Running scheduled auto-verification of critical events");
        try {
            disasterEventService.autoVerifyCriticalEvents();
        } catch (Exception e) {
            logger.error("Error during scheduled auto-verification: {}", e.getMessage(), e);
        }
    }

    @Scheduled(fixedRate = 600000) // Every 10 minutes
    public void syncExternalApiData() {
        logger.info("Running scheduled external API data sync");
        try {
            disasterEventService.syncExternalApiData();
        } catch (Exception e) {
            logger.error("Error during scheduled API sync: {}", e.getMessage(), e);
        }
    }
}
