package com.mshiraz.contacts_backend.auth;

import com.mshiraz.contacts_backend.user.UserResponse;

public record AuthResponse(String token, UserResponse user) {
}
