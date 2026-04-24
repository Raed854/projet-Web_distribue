package MemorIA.client;

import MemorIA.dto.UserSummaryDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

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

    public UserSummaryDTO requireActiveUserForRole(Long userId, String expectedRole) {
        UserSummaryDTO u = findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + userId));
        if (!expectedRole.equalsIgnoreCase(u.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User role does not match requested profile type");
        }
        if (!Boolean.TRUE.equals(u.actif())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is pending admin confirmation");
        }
        return u;
    }
}
