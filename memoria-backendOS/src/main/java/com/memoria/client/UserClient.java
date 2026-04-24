package com.memoria.client;

import com.memoria.dto.UserSummaryDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Component
public class UserClient {

    private static final Logger log = LoggerFactory.getLogger(UserClient.class);
    private static final String USERS_BASE = "http://MemorIA-backend/api/users/internal/{id}";

    private final RestTemplate restTemplate;

    public UserClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Optional<UserSummaryDTO> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(restTemplate.getForObject(USERS_BASE, UserSummaryDTO.class, id));
        } catch (RestClientException e) {
            log.warn("UserClient.findById({}) failed: {}", id, e.getMessage());
            return Optional.empty();
        } catch (Exception e) {
            log.warn("UserClient.findById({}) unexpected error: {}", id, e.getMessage());
            return Optional.empty();
        }
    }
}
