package com.example.demo.service.impl;
import com.example.demo.domain.entity.Tag;
import com.example.demo.repository.TagRepository;
import com.example.demo.service.TagService;
import java.util.List;
import java.util.UUID;
import com.example.demo.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import com.example.demo.domain.CreateTagRequest;
import com.example.demo.domain.entity.Task;
import com.example.demo.exception.TaskNotFoundException;

@Service 
@Transactional
public class TagServiceImpl implements TagService {
    private final TagRepository tagRepository;
    private final TaskRepository taskRepository;

    public TagServiceImpl(TagRepository tagRepository, TaskRepository taskRepository) {
        this.tagRepository = tagRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    public Tag createTag(CreateTagRequest request) {
        Task task = taskRepository.findById(request.taskId())
            .orElseThrow(() -> new TaskNotFoundException(request.taskId()));

        Tag tag = tagRepository.findByName(request.name()).orElseGet(() -> {
            Tag newTag = new Tag();
            newTag.setName(request.name());
            return tagRepository.save(newTag);
        });
        task.addTag(tag);
        return tag;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tag> getTagsByTaskId(UUID taskId) {
        return tagRepository.findByTaskId(taskId);
    }

    @Override
    public void deleteTag(UUID tagId) {
        Tag tag = tagRepository.findById(tagId)
            .orElseThrow(() -> new RuntimeException("Tag not found with id: " + tagId));
        for (Task task : new ArrayList<>(tag.getTasks())) {
            task.removeTag(tag);
        }
        tagRepository.delete(tag);
    }
}
