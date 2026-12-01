package com.example.demo.service;
import com.example.demo.domain.CreateTagRequest;
import com.example.demo.domain.entity.Tag;
import java.util.List;
import java.util.UUID;

public interface TagService {

    Tag createTag(CreateTagRequest request);
    List<Tag> getTagsByTaskId(UUID taskId);
    void deleteTag(UUID tagId);
    
}
