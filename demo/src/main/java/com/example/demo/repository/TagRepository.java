package com.example.demo.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.example.demo.domain.entity.Tag;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository 
public interface TagRepository extends JpaRepository<Tag, UUID> {
    Optional<Tag> findByName(String name);

    @Query("SELECT t FROM Tag t JOIN t.tasks task WHERE task.id = :taskId")
    List<Tag> findByTaskId(@Param("taskId") UUID taskId);
}
