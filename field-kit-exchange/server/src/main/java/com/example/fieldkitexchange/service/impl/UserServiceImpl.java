package com.example.fieldkitexchange.service.impl;
import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.repository.UserRepository;
import com.example.fieldkitexchange.service.UserService;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<User> getAllUsers() {
        // Implement the logic to retrieve all users
        return userRepository.findAll();
    }

    @Override
    public User getUserByEmail(String email) {
        // Implement the logic to retrieve a user by email
        return userRepository.findByEmailIgnoreCase(email);
    }
}
