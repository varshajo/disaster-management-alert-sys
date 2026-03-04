package com.varsha.disastermanagement.service;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.enums.DisasterType;
import com.varsha.disastermanagement.SeverityLevel;
import com.varsha.disastermanagement.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EarthquakeApiService {

    private final WebClient webClient;
    
    @Value("${usgs.api.url:https://earthquake.usgs.gov/fdsnws/event/1/query}")
    private String usgsApiUrl;

    public EarthquakeApiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public List<DisasterEvent> getRecentEarthquakes() {
        String url = usgsApiUrl + "?format=geojson&limit=10&minmagnitude=4.0&orderby=time";
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(USGSResponse.class)
                .map(response -> response.getFeatures().stream()
                        .map(this::convertToDisasterEvent)
                        .collect(Collectors.toList()))
                .onErrorResume(e -> {
                    System.err.println("Error fetching earthquake data: " + e.getMessage());
                    return Mono.just(List.of());
                })
                .block();
    }

    private DisasterEvent convertToDisasterEvent(USGSResponse.Feature feature) {
        USGSResponse.Properties props = feature.getProperties();
        USGSResponse.Geometry geometry = feature.getGeometry();
        
        DisasterEvent event = new DisasterEvent();
        event.setTitle(props.getTitle());
        event.setDescription("Magnitude " + props.getMag() + " earthquake at depth " + props.getDepth() + " km");
        event.setDisasterType(DisasterType.EARTHQUAKE);
        event.setSeverity(determineSeverity(props.getMag()));
        event.setLatitude(geometry.getCoordinates()[1]);
        event.setLongitude(geometry.getCoordinates()[0]);
        event.setLocationName(props.getPlace());
        event.setSource("USGS");
        event.setEventTime(LocalDateTime.ofEpochSecond(props.getTime() / 1000, 0, ZoneOffset.UTC));
        event.setStatus(Status.PENDING);
        event.setCreatedBy("EXTERNAL_API");
        
        return event;
    }

    private SeverityLevel determineSeverity(double magnitude) {
        if (magnitude > 6.0) {
            return SeverityLevel.CRITICAL;
        } else if (magnitude > 5.0) {
            return SeverityLevel.HIGH;
        } else {
            return SeverityLevel.MEDIUM;
        }
    }

    public static class USGSResponse {
        private List<Feature> features;

        public List<Feature> getFeatures() { return features; }
        public void setFeatures(List<Feature> features) { this.features = features; }

        public static class Feature {
            private Properties properties;
            private Geometry geometry;

            public Properties getProperties() { return properties; }
            public void setProperties(Properties properties) { this.properties = properties; }
            
            public Geometry getGeometry() { return geometry; }
            public void setGeometry(Geometry geometry) { this.geometry = geometry; }
        }

        public static class Properties {
            private double mag;
            private String place;
            private long time;
            private String title;
            private double depth;

            public double getMag() { return mag; }
            public void setMag(double mag) { this.mag = mag; }
            
            public String getPlace() { return place; }
            public void setPlace(String place) { this.place = place; }
            
            public long getTime() { return time; }
            public void setTime(long time) { this.time = time; }
            
            public String getTitle() { return title; }
            public void setTitle(String title) { this.title = title; }
            
            public double getDepth() { return depth; }
            public void setDepth(double depth) { this.depth = depth; }
        }

        public static class Geometry {
            private double[] coordinates;

            public double[] getCoordinates() { return coordinates; }
            public void setCoordinates(double[] coordinates) { this.coordinates = coordinates; }
        }
    }
}
