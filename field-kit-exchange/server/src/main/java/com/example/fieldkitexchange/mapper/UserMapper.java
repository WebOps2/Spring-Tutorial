package com.example.fieldkitexchange.mapper;
import com.example.fieldkitexchange.domain.User;
import com.example.fieldkitexchange.domain.dto.UserDto;
public interface UserMapper {
    UserDto toDto(User user);
}
