package org.example.springbootpractice.service;
import org.example.springbootpractice.dto.PostRequestDTO;
import org.example.springbootpractice.dto.PostResponseDTO;
import org.example.springbootpractice.model.Post;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.PostRepository;
import org.example.springbootpractice.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public PostService(PostRepository postRepository, UserRepository userRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    // Creates a post authored by the logged-in user
    public PostResponseDTO createPost(String currentUsername, PostRequestDTO request) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Post post = new Post(request.getTitle(), request.getContent(), user);
        Post saved = postRepository.save(post);
        return mapToResponseDTO(saved);
    }
    @Transactional(readOnly = true)
    public List<PostResponseDTO> getAllPosts() {
        return postRepository.findAll().stream()
                .map(this::mapToResponseDTO)
                .toList();    }
    @Transactional(readOnly = true)
    public List<PostResponseDTO> getPostsByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw notFound("User");
        }
        return postRepository.findByUserId(userId).stream()
                .map(this::mapToResponseDTO)
                .toList();    }

    @Transactional(readOnly = true)
    public PostResponseDTO getPostById(Long id) {
        return mapToResponseDTO(findPost(id));
    }
    @Transactional
    public PostResponseDTO updatePost(Long id, PostRequestDTO request, String currentUsername) {
        Post existing = findPost(id);
        requireAuthor(existing, currentUsername);
        existing.setTitle(request.getTitle());
        existing.setContent(request.getContent());
        return mapToResponseDTO(postRepository.save(existing));
    }

    @Transactional
    public void deletePost(Long id, String currentUsername) {
        Post existing = findPost(id);
        requireAuthor(existing, currentUsername);
        postRepository.delete(existing);
    }

    private Post findPost(Long id) {
        return postRepository.findById(id).orElseThrow(() -> notFound("Post"));
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }

    // Only the post's author may change or delete it
    private void requireAuthor(Post post, String currentUsername) {
        if (!post.getUser().getUsername().equals(currentUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only modify your own posts");
        }
    }
    private PostResponseDTO mapToResponseDTO(Post post) {
        Long authorId = post.getUser() != null ? post.getUser().getId() : null;
        String authorUsername = post.getUser() != null ? post.getUser().getUsername() : null;

        return new PostResponseDTO(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getCreatedAt(),
                authorId,
                authorUsername
        );
    }
}
