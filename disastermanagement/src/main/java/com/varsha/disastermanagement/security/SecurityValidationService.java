package com.varsha.disastermanagement.security;

import com.varsha.disastermanagement.DisasterEvent;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class SecurityValidationService {

    private static final Pattern COORDINATE_PATTERN = Pattern.compile("^-?\\d+\\.?\\d*$");
    private static final Pattern SAFE_STRING_PATTERN = Pattern.compile("^[a-zA-Z0-9\\s\\-\\.,':]+$");

    public boolean isValidDisasterEvent(DisasterEvent event) {
        return isValidTitle(event.getTitle()) &&
               isValidDescription(event.getDescription()) &&
               isValidLocationName(event.getLocationName()) &&
               isValidCoordinates(event.getLatitude(), event.getLongitude()) &&
               isValidSource(event.getSource());
    }

    public boolean isValidTitle(String title) {
        return title != null && 
               title.trim().length() > 0 && 
               title.length() <= 200 &&
               SAFE_STRING_PATTERN.matcher(title).matches();
    }

    public boolean isValidDescription(String description) {
        return description != null && 
               description.length() <= 1000 &&
               !containsMaliciousContent(description);
    }

    public boolean isValidLocationName(String locationName) {
        return locationName != null && 
               locationName.trim().length() > 0 && 
               locationName.length() <= 100 &&
               SAFE_STRING_PATTERN.matcher(locationName).matches();
    }

    public boolean isValidCoordinates(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return true; // Coordinates are optional
        }
        
        return latitude >= -90 && latitude <= 90 &&
               longitude >= -180 && longitude <= 180;
    }

    public boolean isValidSource(String source) {
        return source != null && 
               source.trim().length() > 0 && 
               source.length() <= 50 &&
               SAFE_STRING_PATTERN.matcher(source).matches();
    }

    public boolean containsMaliciousContent(String input) {
        if (input == null) return false;
        
        String lowerInput = input.toLowerCase();
        
        // Check for common XSS patterns
        String[] xssPatterns = {
            "<script", "</script>", "javascript:", "vbscript:", "onload=", "onerror=",
            "onclick=", "onmouseover=", "onfocus=", "onblur=", "onchange=", "onsubmit=",
            "eval(", "expression(", "url(", "import ", "@import"
        };
        
        for (String pattern : xssPatterns) {
            if (lowerInput.contains(pattern)) {
                return true;
            }
        }
        
        // Check for SQL injection patterns
        String[] sqlPatterns = {
            "drop table", "delete from", "insert into", "update set", "union select",
            "exec(", "execute(", "sp_executesql", "xp_cmdshell", "--", "/*", "*/"
        };
        
        for (String pattern : sqlPatterns) {
            if (lowerInput.contains(pattern)) {
                return true;
            }
        }
        
        return false;
    }

    public String sanitizeInput(String input) {
        if (input == null) return null;
        
        return input.replaceAll("<[^>]*>", "") // Remove HTML tags
                   .replaceAll("javascript:", "")
                   .replaceAll("vbscript:", "")
                   .replaceAll("on\\w+\\s*=", "")
                   .trim();
    }

    public boolean isValidApiRateLimit(String apiName, int currentCalls, int maxCalls) {
        return currentCalls <= maxCalls;
    }

    public boolean isValidExternalApiResponse(String apiName, Object response) {
        if (response == null) {
            return false;
        }
        
        // Add specific validation for different APIs
        if ("USGS".equals(apiName)) {
            return validateUSGSResponse(response);
        } else if ("OpenWeather".equals(apiName)) {
            return validateOpenWeatherResponse(response);
        }
        
        return true;
    }

    private boolean validateUSGSResponse(Object response) {
        // Add USGS-specific validation
        return response.toString().contains("features") && 
               response.toString().contains("properties");
    }

    private boolean validateOpenWeatherResponse(Object response) {
        // Add OpenWeather-specific validation
        return response.toString().contains("list") && 
               response.toString().contains("weather");
    }
}
