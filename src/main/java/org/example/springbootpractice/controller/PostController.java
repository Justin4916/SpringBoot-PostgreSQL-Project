package org.example.springbootpractice.controller;
import org.example.springbootpractice.dto.PostRequestDTO;
import org.example.springbootpractice.dto.PostResponseDTO;
import org.example.springbootpractice.model.Post;
import org.example.springbootpractice.service.PostService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PostController {

    private final PostService service;

    public PostController(PostService service) {
        this.service = service;
    }

    // Create a post for a specific user
    @PostMapping("/users/{userId}/posts")
    public ResponseEntity<PostResponseDTO> createPost(
            @PathVariable Long userId,
            @RequestBody PostRequestDTO request) {

        PostResponseDTO created = service.createPost(userId, request);
        if (created == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(created);
    }

    // Get all posts by a specific user
    @GetMapping("/users/{userId}/posts")
    public ResponseEntity<List<PostResponseDTO>> getPostsByUser(@PathVariable Long userId) {
        List<PostResponseDTO> posts = service.getPostsByUserId(userId);
        if (posts == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(posts);
    }

    // Get every post across all users
    @GetMapping("/posts")
    public List<PostResponseDTO> getAllPosts() {
        return service.getAllPosts();
    }

    // Get one post by ID
    @GetMapping("/posts/{id}")
    public ResponseEntity<PostResponseDTO> getPostById(@PathVariable Long id) {
        PostResponseDTO post = service.getPostById(id);
        if (post == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(post);
    }

    // Update a post
    @PutMapping("/posts/{id}")
    public ResponseEntity<PostResponseDTO> updatePost(
            @PathVariable Long id,
            @RequestBody PostRequestDTO request) {

        PostResponseDTO post = service.updatePost(id, request);
        if (post == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(post);
    }

    // Delete a post
    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {
        if (!service.deletePost(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
