package com.tomatolive.auth;

import com.tomatolive.db.Role;
import com.tomatolive.db.UserEntity;
import com.tomatolive.db.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public record TokenRequest(@NotBlank String name, @NotNull Role role, Integer riderCapacity) {}
    public record TokenResponse(UUID id, Role role, String token) {}

    @PostMapping("/token")
    public TokenResponse mintToken(@Valid @RequestBody TokenRequest req) {
        int cap = (req.riderCapacity() != null && req.riderCapacity() > 0) ? req.riderCapacity() : 2;
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                req.role(),
                req.name(),
                req.name().toLowerCase().replaceAll("\\s+", ".") + "." + System.nanoTime() + "@tomato.local",
                cap
        );
        userRepository.save(user);
        return new TokenResponse(user.getId(), user.getRole(), jwtService.generateToken(user.getId(), user.getRole()));
    }
}