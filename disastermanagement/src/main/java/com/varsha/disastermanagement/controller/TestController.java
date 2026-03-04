package com.varsha.disastermanagement.controller;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.repository.DisasterEventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private DisasterEventRepository disasterEventRepository;

    @GetMapping("/hello")
    public String hello() {
        return "Hello from Disaster Management Backend!";
    }

    @GetMapping("/status")
    public String status() {
        return "Backend is running successfully!";
    }

    @GetMapping("/disasters-simple")
    public String disastersSimple() {
        try {
            List<DisasterEvent> events = disasterEventRepository.findByStatusOrderByCreatedAtDesc(com.varsha.disastermanagement.Status.VERIFIED);
            return "Found " + events.size() + " verified disasters";
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    @GetMapping("/disasters-json")
    public Object disastersJson() {
        try {
            List<DisasterEvent> events = disasterEventRepository.findByStatusOrderByCreatedAtDesc(com.varsha.disastermanagement.Status.VERIFIED);
            return events;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
