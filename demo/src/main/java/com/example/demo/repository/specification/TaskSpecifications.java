package com.example.demo.repository.specification;

import java.util.UUID;
import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.example.demo.domain.entity.Task;
import com.example.demo.domain.entity.TaskStatus;
import com.example.demo.domain.entity.TaskPriority;

public class TaskSpecifications {

    public static Specification<Task> belongsToProject(UUID projectId) {
        return (root, query, cb) ->
                cb.equal(root.get("project").get("id"), projectId);
    }

    public static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) ->
                cb.equal(root.get("status"), status);
    }

    public static Specification<Task> hasPriority(TaskPriority priority) {
        return (root, query, cb) ->
                cb.equal(root.get("priority"), priority);
    }

    public static Specification<Task> hasTitle(String title) {
        return (root, query, cb) ->
                cb.equal(root.get("title"), title);
    } 

    public static Specification<Task> titleContainsText(String text) {
        return (root, query, cb) ->
                cb.like(root.get("title"), "%" + text + "%");
    }

    public static Specification<Task> hasDueDateBetween(LocalDate startDate, LocalDate endDate) {
        return (root, query, cb) ->
                cb.between(root.get("dueDate"), startDate, endDate);
    }

    public static Specification<Task> hasDueDateAfter(LocalDate startDate) {
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("dueDate"), startDate);
    }

    public static Specification<Task> hasDueDateBefore(LocalDate endDate) {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("dueDate"), endDate);
    }

    public static Specification<Task> isOverdue() {
        return (root, query, cb) ->
                cb.and(
                        cb.lessThan(root.get("dueDate"), LocalDate.now()),
                        cb.notEqual(root.get("status"), TaskStatus.COMPLETE)
                );
    }

    public static Specification<Task> createdSince(LocalDate createdFrom){
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom);
    }
}