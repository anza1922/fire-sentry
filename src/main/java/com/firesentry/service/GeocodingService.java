package com.firesentry.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class GeocodingService {

    private static final Logger log = LoggerFactory.getLogger(GeocodingService.class);
    private static final String NOMINATIM_URL = "https://nominatim.openstreetmap.org/search?q={0}&format=json&limit=1";
    private final HttpClient client;
    private final ObjectMapper mapper;

    public GeocodingService() {
        this.client = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
    }

    public GeoResult geocode(String location) {
        try {
            String encoded = URLEncoder.encode(location + ", Indonesia", StandardCharsets.UTF_8);
            String url = NOMINATIM_URL.replace("{0}", encoded);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "FireSentry/2.0")
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            JsonNode arr = mapper.readTree(resp.body());
            if (arr.isArray() && arr.size() > 0) {
                JsonNode first = arr.get(0);
                double lat = first.get("lat").asDouble();
                double lng = first.get("lon").asDouble();
                log.info("Geocoding '{}' -> {}, {}", location, lat, lng);
                return new GeoResult(lat, lng, first.get("display_name").asText());
            }
            log.warn("Geocoding tidak menemukan hasil untuk: {}", location);
            return null;
        } catch (Exception e) {
            log.error("Gagal geocoding '{}': {}", location, e.getMessage());
            return null;
        }
    }

    public static class GeoResult {
        public final double latitude;
        public final double longitude;
        public final String displayName;

        public GeoResult(double latitude, double longitude, String displayName) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.displayName = displayName;
        }
    }
}
