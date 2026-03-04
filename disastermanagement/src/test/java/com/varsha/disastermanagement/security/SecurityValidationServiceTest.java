package com.varsha.disastermanagement.security;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.enums.DisasterType;
import com.varsha.disastermanagement.SeverityLevel;
import com.varsha.disastermanagement.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SecurityValidationServiceTest {

    private SecurityValidationService securityValidationService;
    private DisasterEvent testEvent;

    @BeforeEach
    void setUp() {
        securityValidationService = new SecurityValidationService();
        testEvent = new DisasterEvent();
        testEvent.setTitle("Valid Earthquake");
        testEvent.setDescription("A valid earthquake description");
        testEvent.setDisasterType(DisasterType.EARTHQUAKE);
        testEvent.setSeverity(SeverityLevel.HIGH);
        testEvent.setLatitude(40.7128);
        testEvent.setLongitude(-74.0060);
        testEvent.setLocationName("New York");
        testEvent.setSource("USGS");
        testEvent.setEventTime(java.time.LocalDateTime.now());
        testEvent.setStatus(Status.PENDING);
        testEvent.setCreatedBy("TEST_USER");
    }

    @Test
    void testValidDisasterEvent() {
        assertTrue(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testInvalidTitle() {
        testEvent.setTitle("<script>alert('xss')</script>");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setTitle("");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setTitle(null);
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setTitle("A".repeat(201)); // Too long
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testInvalidDescription() {
        testEvent.setDescription("This description contains javascript:alert('xss')");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setDescription("This description contains drop table users");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setDescription("A".repeat(1001)); // Too long
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testInvalidLocationName() {
        testEvent.setLocationName("<script>alert('xss')</script>");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLocationName("");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLocationName(null);
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLocationName("A".repeat(101)); // Too long
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testInvalidCoordinates() {
        testEvent.setLatitude(91.0); // Invalid latitude
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLatitude(-91.0); // Invalid latitude
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLatitude(40.7128);
        testEvent.setLongitude(181.0); // Invalid longitude
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setLongitude(-181.0); // Invalid longitude
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testValidCoordinates() {
        assertTrue(securityValidationService.isValidCoordinates(40.7128, -74.0060));
        assertTrue(securityValidationService.isValidCoordinates(90.0, 180.0));
        assertTrue(securityValidationService.isValidCoordinates(-90.0, -180.0));
        assertTrue(securityValidationService.isValidCoordinates(0.0, 0.0));
        assertTrue(securityValidationService.isValidCoordinates(null, null)); // Optional coordinates
    }

    @Test
    void testInvalidSource() {
        testEvent.setSource("<script>alert('xss')</script>");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setSource("");
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setSource(null);
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));

        testEvent.setSource("A".repeat(51)); // Too long
        assertFalse(securityValidationService.isValidDisasterEvent(testEvent));
    }

    @Test
    void testContainsMaliciousContent() {
        assertTrue(securityValidationService.containsMaliciousContent("<script>alert('xss')</script>"));
        assertTrue(securityValidationService.containsMaliciousContent("javascript:alert('xss')"));
        assertTrue(securityValidationService.containsMaliciousContent("vbscript:msgbox('xss')"));
        assertTrue(securityValidationService.containsMaliciousContent("onclick=alert('xss')"));
        assertTrue(securityValidationService.containsMaliciousContent("eval(malicious_code)"));
        assertTrue(securityValidationService.containsMaliciousContent("drop table users"));
        assertTrue(securityValidationService.containsMaliciousContent("delete from users"));
        assertTrue(securityValidationService.containsMaliciousContent("union select * from users"));
        assertTrue(securityValidationService.containsMaliciousContent("exec xp_cmdshell"));
        assertFalse(securityValidationService.containsMaliciousContent("This is safe content"));
        assertFalse(securityValidationService.containsMaliciousContent(null));
    }

    @Test
    void testSanitizeInput() {
        assertEquals("alert", securityValidationService.sanitizeInput("<script>alert</script>"));
        assertEquals("alert", securityValidationService.sanitizeInput("javascript:alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("vbscript:alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onclick=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onerror=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onload=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onfocus=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onblur=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onchange=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("onsubmit=alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("eval(alert)"));
        assertEquals("alert", securityValidationService.sanitizeInput("expression(alert)"));
        assertEquals("alert", securityValidationService.sanitizeInput("url(alert)"));
        assertEquals("alert", securityValidationService.sanitizeInput("import alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("@import alert"));
        assertEquals("alert", securityValidationService.sanitizeInput("alert"));
        assertNull(securityValidationService.sanitizeInput(null));
        assertEquals("", securityValidationService.sanitizeInput(""));
        assertEquals("alert", securityValidationService.sanitizeInput("  alert  "));
    }

    @Test
    void testIsValidApiRateLimit() {
        assertTrue(securityValidationService.isValidApiRateLimit("USGS", 10, 100));
        assertTrue(securityValidationService.isValidApiRateLimit("OpenWeather", 100, 100));
        assertFalse(securityValidationService.isValidApiRateLimit("USGS", 101, 100));
    }

    @Test
    void testIsValidExternalApiResponse() {
        assertTrue(securityValidationService.isValidExternalApiResponse("USGS", 
            "{\"features\":[{\"properties\":{}}]}"));
        assertTrue(securityValidationService.isValidExternalApiResponse("OpenWeather", 
            "{\"list\":[{\"weather\":[]}]}"));
        assertFalse(securityValidationService.isValidExternalApiResponse("USGS", 
            "{\"data\":[]}"));
        assertFalse(securityValidationService.isValidExternalApiResponse("OpenWeather", 
            "{\"data\":[]}"));
        assertFalse(securityValidationService.isValidExternalApiResponse("USGS", null));
        assertTrue(securityValidationService.isValidExternalApiResponse("UnknownAPI", 
            "{\"data\":[]}"));
    }
}
