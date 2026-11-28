package com.aone.web;

import com.aone.model.User;
import com.aone.repo.UserRepo;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserRepo users;
    private final BCryptPasswordEncoder enc = new BCryptPasswordEncoder();

    public AuthController(UserRepo users) {
        this.users = users;
    }

    public record RegisterReq(String name, String phone, String password) {}
    public record LoginReq(String phone, String password) {}

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody RegisterReq r) {
        if (blank(r.name()) || blank(r.phone()) || blank(r.password()) || r.password().length() < 6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name, phone and a password of 6+ characters are required");
        if (users.findByPhone(r.phone().trim()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone already registered");
        User u = new User();
        u.name = r.name().trim();
        u.phone = r.phone().trim();
        u.passwordHash = enc.encode(r.password());
        u.token = UUID.randomUUID().toString();
        users.save(u);
        return Map.of("token", u.token, "user", u);
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginReq r) {
        User u = users.findByPhone(r.phone() == null ? "" : r.phone().trim()).orElse(null);
        if (u == null || r.password() == null || !enc.matches(r.password(), u.passwordHash))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong phone or password");
        u.token = UUID.randomUUID().toString();
        users.save(u);
        return Map.of("token", u.token, "user", u);
    }

    @GetMapping("/me")
    public User me(@RequestAttribute("user") User user) {
        return user;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
