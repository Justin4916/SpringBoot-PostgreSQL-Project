package org.example.springbootpractice.controller;

import jakarta.validation.Valid;
import org.example.springbootpractice.dto.UserRequestDTO;
import org.example.springbootpractice.dto.UserResponseDTO;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserResponseDTO> getAllUsers() {
        return service.getAllUsers();
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {

        return ResponseEntity.ok(service.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(service.updateUser(id, request, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {

        service.deleteUser(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}