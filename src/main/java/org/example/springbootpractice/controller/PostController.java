package org.example.springbootpractice.controller;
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
            @RequestBody PostRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(service.createPost(authentication.getName(), request));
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
            @RequestBody PostRequestDTO request,
            Authentication authentication) {

        PostResponseDTO post = service.updatePost(id, request, authentication.getName());
        if (post == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(post);
    }

    // Delete a post
    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id, Authentication authentication) {
        if (!service.deletePost(id, authentication.getName())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
