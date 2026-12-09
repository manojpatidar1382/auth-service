package com.example.authservice.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Finds the country of the client making the request, based on its IP address.
 * Uses the free ip-api.com service. For local/private addresses (e.g. when running
 * on localhost) the public IP of this machine is looked up instead, which is the
 * current location of the user in that case.
 */
@Slf4j
@Service
public class GeoLocationService {

    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");
    private static final Pattern IPV6 = Pattern.compile("^[0-9a-fA-F:.]+$");

    private final RestClient restClient;
    private final String lookupUrl;
    private final boolean trustForwardedHeader;

    public GeoLocationService(@Value("${app.geo.lookup-url}") String lookupUrl,
                              @Value("${app.geo.timeout-ms}") int timeoutMs,
                              @Value("${app.geo.trust-forwarded-header}") boolean trustForwardedHeader) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));

        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.lookupUrl = lookupUrl;
        this.trustForwardedHeader = trustForwardedHeader;
    }

    public record Country(String code, String name) {
    }

    /**
     * @return the client's country, or empty if it could not be determined
     */
    public Optional<Country> findCountry(HttpServletRequest request) {
        String clientIp = resolveClientIp(request);
        String ipToLookup = isPublicAddress(clientIp) ? clientIp : "";

        try {
            IpApiResponse response = restClient.get()
                    .uri(lookupUrl, ipToLookup)
                    .retrieve()
                    .body(IpApiResponse.class);

            if (response == null || !"success".equals(response.status()) || !StringUtils.hasText(response.countryCode())) {
                log.warn("Location lookup failed for IP '{}': {}", clientIp, response != null ? response.message() : "empty response");
                return Optional.empty();
            }
            log.debug("IP '{}' resolved to {}", clientIp, response.countryCode());
            return Optional.of(new Country(response.countryCode().toUpperCase(), response.country()));
        } catch (RestClientException e) {
            log.warn("Location service unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }

    String resolveClientIp(HttpServletRequest request) {
        if (trustForwardedHeader) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwardedFor)) {
                String firstIp = forwardedFor.split(",")[0].trim();
                if (isIpLiteral(firstIp)) {
                    return firstIp;
                }
            }
        }
        return request.getRemoteAddr();
    }

    private boolean isPublicAddress(String ip) {
        if (!isIpLiteral(ip)) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            return !(address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || address.isAnyLocalAddress());
        } catch (UnknownHostException e) {
            return false;
        }
    }

    // only plain IP literals are accepted, so getByName never triggers a DNS lookup
    private boolean isIpLiteral(String value) {
        return value != null && (IPV4.matcher(value).matches() || (value.contains(":") && IPV6.matcher(value).matches()));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record IpApiResponse(String status, String message, String country, String countryCode) {
    }
}
