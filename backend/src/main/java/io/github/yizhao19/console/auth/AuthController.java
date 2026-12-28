package io.github.yizhao19.console.auth;

import io.github.yizhao19.console.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 登录与当前用户：演示账号 admin/admin123（ADMIN）、guest/guest123（USER）。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Map<String, List<String>> USERS = Map.of(
            "admin", List.of("ADMIN"),
            "guest", List.of("USER"));
    private static final Map<String, String> PASSWORDS = Map.of(
            "admin", "admin123", "guest", "guest123");

    private final JwtService jwtService;

    public AuthController(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        if (!PASSWORDS.getOrDefault(request.username(), "").equals(request.password())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        List<String> roles = USERS.get(request.username());
        return ApiResponse.ok(Map.of(
                "token", jwtService.issue(request.username(), roles),
                "username", request.username(), "roles", roles));
    }
}
