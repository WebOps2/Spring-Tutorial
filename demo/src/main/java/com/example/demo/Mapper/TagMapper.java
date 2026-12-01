package com.example.demo.Mapper;
import com.example.demo.domain.CreateTagRequest;
import com.example.demo.domain.dto.TagDto;
import com.example.demo.domain.entity.Tag;
import com.example.demo.domain.dto.CreateTagRequestDto;

public interface TagMapper {
    TagDto toDto(Tag tag);
    CreateTagRequest fromDto(CreateTagRequestDto dto);
}
