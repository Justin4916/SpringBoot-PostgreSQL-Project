package org.example.springbootpractice.service;
import org.example.springbootpractice.dto.UserRequestDTO;
import org.example.springbootpractice.dto.UserResponseDTO;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public UserResponseDTO createUser(UserRequestDTO request) {
        User user = new User(
                request.getUsername(),
                request.getEmail(),
                request.getAge()
        );
        User saved = repository.save(user);
        return mapToResponseDTO(saved);    }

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

    public UserResponseDTO updateUser(Long id, UserRequestDTO request) {

        return repository.findById(id).map(user -> {
            user.setUsername(request.getUsername());
            user.setEmail(request.getEmail());
            user.setAge(request.getAge());
            return mapToResponseDTO(repository.save(user));
        }).orElse(null);
    }

    public boolean deleteUser(Long id) {

        if (!repository.existsById(id)) {
            return false;
        }

        repository.deleteById(id);
        return true;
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