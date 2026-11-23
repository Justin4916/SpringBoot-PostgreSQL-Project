package org.example.springbootpractice.service;
import org.example.springbootpractice.dto.UserRequestDTO;
import org.example.springbootpractice.dto.UserResponseDTO;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public List<UserResponseDTO> getAllUsers() {
        return repository.findAll().stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    public UserResponseDTO getUserById(Long id) {
        return repository.findById(id)
                .map(this::mapToResponseDTO)
                .orElse(null);
    }

    public UserResponseDTO updateUser(Long id, UserRequestDTO request, String currentUsername) {

        return repository.findById(id).map(user -> {
            requireSelf(user, currentUsername);

            if (!user.getUsername().equals(request.getUsername())
                    && repository.existsByUsername(request.getUsername())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
            }
            if (!user.getEmail().equals(request.getEmail())
                    && repository.existsByEmail(request.getEmail())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
            }

            user.setUsername(request.getUsername());
            user.setEmail(request.getEmail());
            user.setAge(request.getAge());
            return mapToResponseDTO(repository.save(user));
        }).orElse(null);
    }

    public boolean deleteUser(Long id, String currentUsername) {

        User user = repository.findById(id).orElse(null);
        if (user == null) {
            return false;
        }

        requireSelf(user, currentUsername);
        repository.delete(user);
        return true;
    }

    // Users may only change or delete their own account
    private void requireSelf(User user, String currentUsername) {
        if (!user.getUsername().equals(currentUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only modify your own account");
        }
    }
    private UserResponseDTO mapToResponseDTO(User user) {
        return new UserResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAge()
        );
    }
}