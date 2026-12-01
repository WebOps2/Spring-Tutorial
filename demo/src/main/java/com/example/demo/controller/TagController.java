package com.example.demo.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.example.demo.Mapper.TagMapper;
import com.example.demo.service.TagService;
import com.example.demo.domain.dto.CreateTagRequestDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import com.example.demo.domain.CreateTagRequest;
import com.example.demo.domain.dto.TagDto;
import com.example.demo.domain.entity.Tag;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController 
@RequestMapping("/api/v1/tags")
public class TagController {
    private final TagService tagService;
    private final TagMapper tagMapper;

    public TagController(TagService tagService, TagMapper tagMapper) {
        this.tagService = tagService;
        this.tagMapper = tagMapper;
    }

    @PostMapping()
    public ResponseEntity<TagDto> createTag(@Valid @RequestBody CreateTagRequestDto createTagRequestDto) {
        CreateTagRequest createTagRequest = tagMapper.fromDto(createTagRequestDto); 
        Tag tag = tagService.createTag(createTagRequest);
        TagDto tagDto = tagMapper.toDto(tag);
        return new ResponseEntity<>(tagDto, HttpStatus.CREATED);
    }

    @GetMapping 
    public ResponseEntity<List<TagDto>> getTagsByTaskId(@RequestParam("taskId") UUID taskId) {
        List<Tag> tags = tagService.getTagsByTaskId(taskId);
        List<TagDto> tagDtos = tags.stream().map(tagMapper::toDto).toList();
        return new ResponseEntity<>(tagDtos, HttpStatus.OK);
    }

    @DeleteMapping 
    public ResponseEntity<Void> deleteTag(@RequestBody UUID tagId) {
        tagService.deleteTag(tagId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
        
}
