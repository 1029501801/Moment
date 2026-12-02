package com.moment.web;

import com.moment.user.AppUser;
import com.moment.user.UserService;
import com.moment.security.LoginRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthController(
            AuthenticationManager authenticationManager,
            UserService userService,
            LoginRateLimiter loginRateLimiter
    ) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @GetMapping("/csrf")
    Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/login")
    Map<String, Object> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        String source = httpRequest.getRemoteAddr();
        if (loginRateLimiter.isBlocked(source)) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "LOGIN_RATE_LIMITED",
                    "登录尝试过多，请稍后再试"
            );
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.email().trim().toLowerCase(),
                            request.password()
                    )
            );
        } catch (org.springframework.security.core.AuthenticationException exception) {
            loginRateLimiter.recordFailure(source);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码不正确");
        }
        loginRateLimiter.clear(source);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        httpRequest.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                SecurityContextHolder.getContext()
        );
        AppUser user = userService.requireOwner(authentication);
        return Map.of("email", user.getEmail(), "timezone", user.getTimezone());
    }

    @GetMapping("/me")
    Map<String, Object> me(Authentication authentication) {
        AppUser user = userService.requireOwner(authentication);
        return Map.of("email", user.getEmail(), "timezone", user.getTimezone());
    }

    public record LoginRequest(
            @Email @NotBlank @Size(max = 100) String email,
            @NotBlank @Size(min = 8, max = 200) String password
    ) {
    }
}
