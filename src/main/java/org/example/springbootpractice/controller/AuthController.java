package org.example.springbootpractice.controller;

import org.example.springbootpractice.dto.AuthResponseDTO;
import org.example.springbootpractice.dto.LoginRequestDTO;
import org.example.springbootpractice.dto.RegisterRequestDTO;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.UserRepository;
import org.example.springbootpractice.service.JwtService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(
            UserRepository repository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequestDTO request) {

        if (repository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        if (repository.existsByEmail(request.getEmail())) {
            return ResponseEntity.badRequest().body("Email already exists");
        }

        User user = new User(
                request.getUsername(),
                request.getEmail(),
                request.getAge(),
                passwordEncoder.encode(request.getPassword())
        );

        User saved = repository.save(user);

        String token = jwtService.generateToken(saved.getUsername());

        return ResponseEntity.ok(
                new AuthResponseDTO(
                        "Registration successful",
                        saved.getId(),
                        saved.getUsername(),
                        token
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(
            @RequestBody LoginRequestDTO request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        String token = jwtService.generateToken(authentication.getName());

        User user = repository.findByUsername(authentication.getName())
                .orElseThrow();

        return ResponseEntity.ok(
                new AuthResponseDTO(
                        "Login successful",
                        user.getId(),
                        authentication.getName(),
                        token
                )
        );
    }
}