package com.ecommerce.user_service.mapper;

import com.ecommerce.user_service.dto.RegisterRequest;
import com.ecommerce.user_service.dto.UserResponse;
import com.ecommerce.user_service.model.Role;
import com.ecommerce.user_service.model.User;
import org.springframework.stereotype.Component;

/**
 * Pure translation between entity and DTO layers.
 * No hashing, no email normalization, no default-role decisions - those live
 * in {@code UserServiceImpl}. same convention as {@code ProductMapper}.
 */
@Component
public class UserMapper {

    public User toEntity(RegisterRequest request,String encodedPassword, Role role){
        return User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(encodedPassword)
                .role(role)
                .enabled(true)
                .build();
    }

    public UserResponse toResponse(User user){
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
