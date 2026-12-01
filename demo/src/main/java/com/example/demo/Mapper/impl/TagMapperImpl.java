package com.example.demo.Mapper.impl;
import org.springframework.stereotype.Component;

import com.example.demo.Mapper.TagMapper;
import com.example.demo.domain.CreateTagRequest;
import com.example.demo.domain.dto.TagDto;
import com.example.demo.domain.entity.Tag;
import com.example.demo.domain.dto.CreateTagRequestDto;

@Component
public class TagMapperImpl implements TagMapper {
    @Override
    public TagDto toDto(Tag tag) {
        return new TagDto(tag.getId(), tag.getName(),
            tag.getTasks().stream().map(task -> task.getId()).sorted().toList());
    }

    @Override
    public CreateTagRequest fromDto(CreateTagRequestDto dto) {
        return new CreateTagRequest(dto.name(), dto.taskId());
    }
}
