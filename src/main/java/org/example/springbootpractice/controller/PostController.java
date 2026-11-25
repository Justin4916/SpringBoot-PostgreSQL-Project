package org.example.springbootpractice.controller;

import jakarta.validation.Valid;
import org.example.springbootpractice.dto.PostRequestDTO;
import org.example.springbootpractice.dto.PostResponseDTO;
import org.example.springbootpractice.model.Post;
import org.example.springbootpractice.service.PostService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PostController {

    private final PostService service;

    public PostController(PostService service) {
        this.service = service;
    }

    // Create a post as the logged-in user
    @PostMapping("/posts")
    public ResponseEntity<PostResponseDTO> createPost(
            @Valid @RequestBody PostRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(service.createPost(authentication.getName(), request));
    }

    // Get all posts by a specific user
    @GetMapping("/users/{userId}/posts")
    public ResponseEntity<List<PostResponseDTO>> getPostsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getPostsByUserId(userId));
    }

    // Get every post across all users
    @GetMapping("/posts")
    public List<PostResponseDTO> getAllPosts() {
        return service.getAllPosts();
    }

    // Get one post by ID
    @GetMapping("/posts/{id}")
    public ResponseEntity<PostResponseDTO> getPostById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getPostById(id));
    }

    // Update a post
    @PutMapping("/posts/{id}")
    public ResponseEntity<PostResponseDTO> updatePost(
            @PathVariable Long id,
            @Valid @RequestBody PostRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(service.updatePost(id, request, authentication.getName()));
    }

    // Delete a post
    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id, Authentication authentication) {
        service.deletePost(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
