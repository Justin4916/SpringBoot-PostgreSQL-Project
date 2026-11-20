package org.example.springbootpractice.service;
import org.example.springbootpractice.dto.PostRequestDTO;
import org.example.springbootpractice.dto.PostResponseDTO;
import org.example.springbootpractice.model.Post;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.PostRepository;
import org.example.springbootpractice.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public PostService(PostRepository postRepository, UserRepository userRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    public PostResponseDTO createPost(Long userId, PostRequestDTO request) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return null;
        }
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
            return null;
        }
        return postRepository.findByUserId(userId).stream()
                .map(this::mapToResponseDTO)
                .toList();    }

    @Transactional(readOnly = true)
    public PostResponseDTO getPostById(Long id) {
        return postRepository.findById(id)
                .map(this::mapToResponseDTO)
                .orElse(null);    }
    @Transactional
    public PostResponseDTO updatePost(Long id, PostRequestDTO request) {
        Post existing = postRepository.findById(id).orElse(null);
        if (existing == null) {
            return null;
        }
        existing.setTitle(request.getTitle());
        existing.setContent(request.getContent());
        return mapToResponseDTO(postRepository.save(existing));
    }

    public boolean deletePost(Long id) {
        if (!postRepository.existsById(id)) {
            return false;
        }
        postRepository.deleteById(id);
        return true;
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
