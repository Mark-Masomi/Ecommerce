package com.ecommerce.user_service.repository;

import com.ecommerce.user_service.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository <User,Long> {

    /** Used at login — returns Optional so the service can throw a proper exception. */
    Optional <User> findByEmail (String email);

    /** Used at registration — cheaper than findByEmail().isPresent(). */
    boolean existsByEmail(String email);
}
