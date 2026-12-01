package com.example.demo.Mapper;
import com.example.demo.domain.dto.HistoryDto;
import com.example.demo.domain.entity.ProjectHistory;
public interface HistoryMapper {
    HistoryDto toDto(ProjectHistory projectHistory);
}
