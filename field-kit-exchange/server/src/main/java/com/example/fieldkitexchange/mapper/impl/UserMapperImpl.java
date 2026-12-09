package com.example.fieldkitexchange.mapper.impl;

import org.springframework.stereotype.Component;
import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.domain.dto.UserDto;
import com.example.fieldkitexchange.mapper.UserMapper;

@Component
public class UserMapperImpl implements UserMapper {
    @Override
    public UserDto toDto(User user) {
        return new UserDto(
            user.getId(),
            user.getEmail(),
            user.getDisplayName(),
            user.getRole(),
            user.getCreatedAt()
        );
    }
}
