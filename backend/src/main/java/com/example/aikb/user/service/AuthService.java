package com.example.aikb.user.service;

import com.example.aikb.user.api.dto.LoginRequest;
import com.example.aikb.user.api.dto.LoginResponse;
import com.example.aikb.user.api.dto.RegisterRequest;
import com.example.aikb.user.api.dto.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    void logout();

    UserResponse currentUser();
}
