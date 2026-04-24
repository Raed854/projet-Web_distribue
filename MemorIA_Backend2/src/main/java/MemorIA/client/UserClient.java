package MemorIA.client;

import MemorIA.dto.UserSummaryDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class UserClient {

    private static final Logger log = LoggerFactory.getLogger(UserClient.class);

    private final UserFeignClient feign;

    public UserClient(UserFeignClient feign) {
        this.feign = feign;
    }

    public Optional<UserSummaryDTO> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(feign.findById(id));
        } catch (Exception e) {
            log.warn("UserClient.findById({}) failed: {}", id, e.getMessage());
            return Optional.empty();
        }
    }
}
