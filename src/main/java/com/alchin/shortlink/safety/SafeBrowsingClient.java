package com.alchin.shortlink.safety;

import com.alchin.shortlink.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Optional Google Safe Browsing (v4 Lookup API) check. Enabled only when SAFE_BROWSING_API_KEY is set.
 * Fails open: if Google is unreachable the link is still created and the failure is logged.
 */
@Component
public class SafeBrowsingClient {
    private static final Logger log = LoggerFactory.getLogger(SafeBrowsingClient.class);
    private static final String ENDPOINT = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key={key}";

    private final String apiKey;
    private final RestClient client;

    public SafeBrowsingClient(AppProperties properties) {
        this.apiKey = properties.safety().safeBrowsingApiKey();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    public boolean isFlagged(String url) {
        if (!isEnabled()) return false;
        Map<String, Object> body = Map.of(
                "client", Map.of("clientId", "shortlink", "clientVersion", "1.0.0"),
                "threatInfo", Map.of(
                        "threatTypes", List.of("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"),
                        "platformTypes", List.of("ANY_PLATFORM"),
                        "threatEntryTypes", List.of("URL"),
                        "threatEntries", List.of(Map.of("url", url))));
        try {
            Map<?, ?> response = client.post().uri(ENDPOINT, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return response != null && response.get("matches") instanceof List<?> matches && !matches.isEmpty();
        } catch (RestClientException e) {
            log.warn("Safe Browsing lookup failed; allowing URL: {}", e.getMessage());
            return false;
        }
    }
}
