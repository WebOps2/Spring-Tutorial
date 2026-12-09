package com.example.fieldkitexchange.service;

import com.example.fieldkitexchange.domain.User;
import java.util.List;

public interface UserService {
    List<User> getAllUsers();
    User getUserByEmail(String email);
}