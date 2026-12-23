package com.ecommerce.user_service.service;


import com.ecommerce.user_service.dto.AuthResponse;
import com.ecommerce.user_service.dto.LoginRequest;
import com.ecommerce.user_service.dto.RegisterRequest;
import com.ecommerce.user_service.dto.UserResponse;

/**
 * Public contract for user business operations.
 * Implementation lives in {@code UserServiceImpl}.
 */
public interface UserService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse getById(Long id);

}
