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
public class WeatherApiService {

    private final WebClient webClient;
    
    @Value("${openweather.api.url:https://api.openweathermap.org/data/2.5}")
    private String openWeatherApiUrl;
    
    @Value("${openweather.api.key:your_api_key_here}")
    private String apiKey;

    public WeatherApiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public List<DisasterEvent> getStormAlerts() {
        String url = openWeatherApiUrl + "/box/city?bbox=-180,-90,180,90,10&appid=" + apiKey;
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(OpenWeatherResponse.class)
                .map(response -> response.getList().stream()
                        .filter(this::isSevereWeather)
                        .map(this::convertToDisasterEvent)
                        .collect(Collectors.toList()))
                .onErrorResume(e -> {
                    System.err.println("Error fetching weather data: " + e.getMessage());
                    return Mono.just(List.of());
                })
                .block();
    }

    public List<DisasterEvent> getFloodAlerts() {
        String url = openWeatherApiUrl + "/forecast?q=coastal&appid=" + apiKey;
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(OpenWeatherResponse.class)
                .map(response -> response.getList().stream()
                        .filter(this::isPotentialFlood)
                        .map(this::convertToFloodEvent)
                        .collect(Collectors.toList()))
                .onErrorResume(e -> {
                    System.err.println("Error fetching flood data: " + e.getMessage());
                    return Mono.just(List.of());
                })
                .block();
    }

    private boolean isSevereWeather(OpenWeatherResponse.WeatherItem item) {
        return item.getWindSpeed() > 20.0 || 
               item.getMain().getPressure() < 1000 ||
               item.getWeather().stream().anyMatch(w -> 
                   w.getMain().equalsIgnoreCase("Thunderstorm") ||
                   w.getMain().equalsIgnoreCase("Tornado") ||
                   w.getMain().equalsIgnoreCase("Cyclone"));
    }

    private boolean isPotentialFlood(OpenWeatherResponse.WeatherItem item) {
        return item.getMain().getHumidity() > 85 &&
               item.getRain() != null && item.getRain().getThreeHour() > 10.0;
    }

    private DisasterEvent convertToDisasterEvent(OpenWeatherResponse.WeatherItem item) {
        DisasterEvent event = new DisasterEvent();
        event.setTitle("Severe Weather Alert: " + item.getWeather().get(0).getDescription());
        event.setDescription("Wind speed: " + item.getWindSpeed() + " m/s, Pressure: " + item.getMain().getPressure() + " hPa");
        event.setDisasterType(determineDisasterType(item));
        event.setSeverity(determineSeverity(item));
        event.setLatitude(item.getCoord().getLat());
        event.setLongitude(item.getCoord().getLon());
        event.setLocationName(item.getName());
        event.setSource("OpenWeather");
        event.setEventTime(LocalDateTime.ofEpochSecond(item.getDt(), 0, ZoneOffset.UTC));
        event.setStatus(Status.PENDING);
        event.setCreatedBy("EXTERNAL_API");
        
        return event;
    }

    private DisasterEvent convertToFloodEvent(OpenWeatherResponse.WeatherItem item) {
        DisasterEvent event = new DisasterEvent();
        event.setTitle("Flood Risk Alert: " + item.getName());
        event.setDescription("High humidity: " + item.getMain().getHumidity() + "%, Rainfall: " + 
                           (item.getRain() != null ? item.getRain().getThreeHour() : 0) + "mm/3h");
        event.setDisasterType(DisasterType.FLOOD);
        event.setSeverity(SeverityLevel.MEDIUM);
        event.setLatitude(item.getCoord().getLat());
        event.setLongitude(item.getCoord().getLon());
        event.setLocationName(item.getName());
        event.setSource("OpenWeather");
        event.setEventTime(LocalDateTime.ofEpochSecond(item.getDt(), 0, ZoneOffset.UTC));
        event.setStatus(Status.PENDING);
        event.setCreatedBy("EXTERNAL_API");
        
        return event;
    }

    private DisasterType determineDisasterType(OpenWeatherResponse.WeatherItem item) {
        String main = item.getWeather().get(0).getMain();
        if (main.equalsIgnoreCase("Thunderstorm") || main.equalsIgnoreCase("Tornado")) {
            return DisasterType.STORM;
        } else if (main.equalsIgnoreCase("Cyclone")) {
            return DisasterType.CYCLONE;
        } else {
            return DisasterType.STORM;
        }
    }

    private SeverityLevel determineSeverity(OpenWeatherResponse.WeatherItem item) {
        if (item.getWindSpeed() > 30.0 || item.getMain().getPressure() < 980) {
            return SeverityLevel.CRITICAL;
        } else if (item.getWindSpeed() > 20.0 || item.getMain().getPressure() < 1000) {
            return SeverityLevel.HIGH;
        } else {
            return SeverityLevel.MEDIUM;
        }
    }

    public static class OpenWeatherResponse {
        private List<WeatherItem> list;

        public List<WeatherItem> getList() { return list; }
        public void setList(List<WeatherItem> list) { this.list = list; }

        public static class WeatherItem {
            private long dt;
            private Main main;
            private List<Weather> weather;
            private Wind wind;
            private Coord coord;
            private String name;
            private Rain rain;

            public long getDt() { return dt; }
            public void setDt(long dt) { this.dt = dt; }
            
            public Main getMain() { return main; }
            public void setMain(Main main) { this.main = main; }
            
            public List<Weather> getWeather() { return weather; }
            public void setWeather(List<Weather> weather) { this.weather = weather; }
            
            public Wind getWind() { return wind; }
            public void setWind(Wind wind) { this.wind = wind; }
            
            public Coord getCoord() { return coord; }
            public void setCoord(Coord coord) { this.coord = coord; }
            
            public String getName() { return name; }
            public void setName(String name) { this.name = name; }
            
            public Rain getRain() { return rain; }
            public void setRain(Rain rain) { this.rain = rain; }
            
            public double getWindSpeed() { return wind != null ? wind.getSpeed() : 0; }
        }

        public static class Main {
            private double pressure;
            private int humidity;

            public double getPressure() { return pressure; }
            public void setPressure(double pressure) { this.pressure = pressure; }
            
            public int getHumidity() { return humidity; }
            public void setHumidity(int humidity) { this.humidity = humidity; }
        }

        public static class Weather {
            private String main;
            private String description;

            public String getMain() { return main; }
            public void setMain(String main) { this.main = main; }
            
            public String getDescription() { return description; }
            public void setDescription(String description) { this.description = description; }
        }

        public static class Wind {
            private double speed;

            public double getSpeed() { return speed; }
            public void setSpeed(double speed) { this.speed = speed; }
        }

        public static class Coord {
            private double lat;
            private double lon;

            public double getLat() { return lat; }
            public void setLat(double lat) { this.lat = lat; }
            
            public double getLon() { return lon; }
            public void setLon(double lon) { this.lon = lon; }
        }

        public static class Rain {
            private double threeHour;

            public double getThreeHour() { return threeHour; }
            public void setThreeHour(double threeHour) { this.threeHour = threeHour; }
        }
    }
}
