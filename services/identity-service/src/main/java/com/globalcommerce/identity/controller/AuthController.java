package com.globalcommerce.identity.controller;

import com.globalcommerce.identity.config.JwtTokenUtil;
import com.globalcommerce.identity.dto.LoginRequest;
import com.globalcommerce.identity.dto.LoginResponse;
import com.globalcommerce.identity.dto.RegisterRequest;
import com.globalcommerce.identity.model.Party;
import com.globalcommerce.identity.model.Person;
import com.globalcommerce.identity.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenUtil jwtTokenUtil;
    private final AuthService authService;

    public AuthController(AuthenticationManager authenticationManager, JwtTokenUtil jwtTokenUtil,
                          AuthService authService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenUtil = jwtTokenUtil;
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().trim(), request.getPassword()));
        String partyId = authService.getPartyId(request.getEmail());
        return ResponseEntity.ok(new LoginResponse(jwtTokenUtil.generateToken(authentication), partyId));
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (authService.emailExists(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        Person person = new Person(request.getFirstName().trim(), request.getLastName().trim(), request.getEmail());
        person.setPasswordHash(request.getPassword());
        try {
            Person saved = authService.register(person, new Party("INDIVIDUAL"));
            String token = jwtTokenUtil.generateToken(saved.getEmail());
            return ResponseEntity.status(HttpStatus.CREATED).body(new LoginResponse(token, saved.getPartyId().toString()));
        } catch (DataIntegrityViolationException duplicate) {
            // The database unique index is authoritative when two registrations race.
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    @GetMapping("/me")
    public ResponseEntity<AuthService.Profile> currentProfile(Authentication authentication) {
        return ResponseEntity.ok(authService.getProfile(authentication.getName()));
    }
}

