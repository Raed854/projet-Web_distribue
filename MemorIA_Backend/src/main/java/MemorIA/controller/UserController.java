package MemorIA.controller;

import MemorIA.dto.UserSummaryDTO;
import MemorIA.entity.User;
import MemorIA.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers(@RequestHeader("X-Admin-Email") String adminEmail) {
        return ResponseEntity.ok(userService.getAllUsersForAdmin(adminEmail));
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id, @RequestHeader("X-Admin-Email") String adminEmail) {
        return userService.getUserByIdForAdmin(id, adminEmail)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/internal/{id}")
    public ResponseEntity<UserSummaryDTO> getUserSummaryById(@PathVariable Long id) {
        return userService.findById(id)
                .map(u -> new UserSummaryDTO(
                        u.getId(),
                        u.getEmail(),
                        u.getNom(),
                        u.getPrenom(),
                        u.getTelephone(),
                        u.getRole(),
                        u.getActif(),
                        u.getProfileCompleted()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/internal/role/{role}")
    public ResponseEntity<List<UserSummaryDTO>> getUsersByRoleInternal(@PathVariable String role) {
        List<UserSummaryDTO> result = new ArrayList<>();
        try {
            String normalized = role == null ? "" : role.toUpperCase();
            List<User> users = userService.findByRoleInternal(normalized);
            log.info("[UserController.getUsersByRoleInternal] role='{}' found {} user(s)", normalized,
                    users == null ? 0 : users.size());
            if (users == null) return ResponseEntity.ok(result);
            for (User u : users) {
                try {
                    result.add(new UserSummaryDTO(
                            u.getId(),
                            u.getEmail(),
                            u.getNom(),
                            u.getPrenom(),
                            u.getTelephone(),
                            u.getRole(),
                            u.getActif(),
                            u.getProfileCompleted()));
                } catch (Exception perRowEx) {
                    log.warn("[UserController.getUsersByRoleInternal] skipping user id={} due to mapping error: {}",
                            u == null ? null : u.getId(), perRowEx.getMessage());
                }
            }
        } catch (Exception ex) {
            log.error("[UserController.getUsersByRoleInternal] failed for role='{}'", role, ex);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/role/{role}")
    public ResponseEntity<List<User>> getUsersByRole(@PathVariable String role, @RequestHeader("X-Admin-Email") String adminEmail) {
        return ResponseEntity.ok(userService.getUsersByRole(role, adminEmail));
    }

    @PostMapping
    public ResponseEntity<User> createUser(@Valid @RequestBody User user) {
        User saved = userService.saveUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @RequestHeader("X-Admin-Email") String adminEmail, @RequestBody User user) {
        User updated = userService.updateUser(id, user, adminEmail);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, @RequestHeader("X-Admin-Email") String adminEmail) {
        userService.deleteUser(id, adminEmail);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<User> confirmUser(@PathVariable Long id, @RequestHeader("X-Admin-Email") String adminEmail) {
        User confirmed = userService.confirmUserByAdmin(id, adminEmail);
        return ResponseEntity.ok(confirmed);
    }
}
