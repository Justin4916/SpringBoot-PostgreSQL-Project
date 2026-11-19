package org.example.springbootpractice.service;

import org.example.springbootpractice.model.Post;
import org.example.springbootpractice.model.User;
import org.example.springbootpractice.repository.PostRepository;
import org.example.springbootpractice.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public PostService(PostRepository postRepository, UserRepository userRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    public Post createPost(Long userId, Post post) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return null;
        }
        post.setUser(user);
        return postRepository.save(post);
    }

    public List<Post> getAllPosts() {
        return postRepository.findAll();
    }

    public List<Post> getPostsByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            return null;
        }
        return postRepository.findByUserId(userId);
    }

    public Post getPostById(Long id) {
        return postRepository.findById(id).orElse(null);
    }

    public Post updatePost(Long id, Post updatedPost) {
        Post existing = postRepository.findById(id).orElse(null);
        if (existing == null) {
            return null;
        }
        existing.setTitle(updatedPost.getTitle());
        existing.setContent(updatedPost.getContent());
        return postRepository.save(existing);
    }

    public boolean deletePost(Long id) {
        if (!postRepository.existsById(id)) {
            return false;
        }
        postRepository.deleteById(id);
        return true;
    }
}
