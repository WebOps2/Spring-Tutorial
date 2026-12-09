package com.example.fieldkitexchange.repository;

import java.util.UUID;

import com.example.fieldkitexchange.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    User findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
