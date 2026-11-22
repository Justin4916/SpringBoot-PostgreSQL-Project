package org.example.springbootpractice.dto;

public class AuthResponseDTO {

    private String message;
    private Long userId;
    private String username;
    private String token;

    public AuthResponseDTO(
            String message,
            Long userId,
            String username,
            String token) {

        this.message = message;
        this.userId = userId;
        this.username = username;
        this.token = token;
    }

    public String getMessage() {
        return message;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getToken() {
        return token;
    }
}