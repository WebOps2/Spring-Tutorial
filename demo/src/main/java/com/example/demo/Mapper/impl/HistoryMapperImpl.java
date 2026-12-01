package com.example.demo.Mapper.impl;
import com.example.demo.Mapper.HistoryMapper;
import com.example.demo.domain.entity.ProjectHistory;
import com.example.demo.domain.dto.HistoryDto;
import org.springframework.stereotype.Component;

@Component 

public class HistoryMapperImpl implements HistoryMapper {
    @Override
    public HistoryDto toDto(ProjectHistory projectHistory) {
        return new HistoryDto(
            projectHistory.getId(),
            projectHistory.getTask().getId(),
            projectHistory.getBefore(),
            projectHistory.getAfter(),
            projectHistory.getChangedAt()
        );
    }
}
