package com.octavianmironescu.tasklane.auth;

import com.octavianmironescu.tasklane.auth.AuthDtos.AuthResponse;
import com.octavianmironescu.tasklane.auth.AuthDtos.LoginRequest;
import com.octavianmironescu.tasklane.auth.AuthDtos.RegisterRequest;
import com.octavianmironescu.tasklane.common.ConflictException;
import com.octavianmironescu.tasklane.common.UnauthorizedException;
import com.octavianmironescu.tasklane.user.User;
import com.octavianmironescu.tasklane.user.UserRepository;
import com.octavianmironescu.tasklane.user.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = users.save(new User(email, request.displayName(),
                passwordEncoder.encode(request.password())));
        return new AuthResponse(jwtService.issue(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(User.normalizeEmail(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Wrong email or password"));
        return new AuthResponse(jwtService.issue(user), UserResponse.from(user));
    }
}
