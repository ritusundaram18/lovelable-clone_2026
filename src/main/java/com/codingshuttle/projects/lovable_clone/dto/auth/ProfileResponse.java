package com.codingshuttle.projects.lovable_clone.dto.auth;

public record ProfileResponse(
        Long id,
        String email,
        String name,
        String avatarUrl
) {
}
