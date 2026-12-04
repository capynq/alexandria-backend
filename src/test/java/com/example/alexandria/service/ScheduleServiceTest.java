package com.example.alexandria.service;

import com.example.alexandria.repository.ScheduleRepository;
import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.entity.Schedule;
import com.example.alexandria.repository.entity.Subject;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.service.dto.ScheduleDTO;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScheduleServiceTest {
    private static final String MONDAY = "MONDAY";

    private final ScheduleRepository repo = mock(ScheduleRepository.class);
    private final ScheduleService service = new ScheduleService(repo);
    private final ScheduleDTO dto = ScheduleDTO.builder().subjectId(1).groupId(2).teacherId(3).dayOfWeek(MONDAY).lessonNum(1).weekType(1).build();
    private final Schedule schedule = Schedule.builder().id(1).subject(Subject.builder().id(1).build()).group(Group.builder().id(2).build())
            .teacher(Teacher.builder().id(3).build()).dayOfWeek(MONDAY).lessonNum(1).weekType(1).build();

    @Test
    void createSavesScheduleAndMapsGroupId() {
        when(repo.save(any(Schedule.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(dto).groupId()).isEqualTo(2);
    }

    @Test
    void createRejectsInvalidSchedule() {
        ScheduleDTO invalid = ScheduleDTO.builder().build();

        assertThatThrownBy(() -> service.create(invalid)).isInstanceOf(ResponseStatusException.class);
        verify(repo, never()).save(any(Schedule.class));
    }

    @Test
    void updateAppliesDtoToStoredSchedule() {
        Schedule existing = Schedule.builder().id(1).subject(Subject.builder().id(10).build()).group(Group.builder().id(20).build())
                .teacher(Teacher.builder().id(30).build()).dayOfWeek("TUESDAY").lessonNum(2).weekType(2).build();
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any(Schedule.class))).thenAnswer(call -> call.getArgument(0));

        service.update(1L, dto);

        assertThat(existing.getSubject().getId()).isEqualTo(1);
        assertThat(existing.getGroup().getId()).isEqualTo(2);
        assertThat(existing.getTeacher().getId()).isEqualTo(3);
        assertThat(existing.getDayOfWeek()).isEqualTo(MONDAY);
        assertThat(existing.getLessonNum()).isEqualTo(1);
        assertThat(existing.getWeekType()).isEqualTo(1);
        verify(repo).save(existing);
    }

    @Test
    void findScheduleReturnsMappedDayOfWeek() {
        when(repo.findScheduleById(1L)).thenReturn(Optional.of(schedule));

        assertThat(service.findSchedule(1L).dayOfWeek()).isEqualTo(MONDAY);
    }

    @Test
    void findSchedulesReturnsAllSchedules() {
        when(repo.findAll()).thenReturn(List.of(schedule));

        assertThat(service.findSchedules()).hasSize(1);
    }

    @Test
    void findScheduleByGroupNameMapsGroupId() {
        when(repo.findScheduleByGroup_Name("A1")).thenReturn(List.of(schedule));

        assertThat(service.findScheduleByGroupName("A1")).singleElement().satisfies(result -> assertThat(result.groupId()).isEqualTo(2));
    }

    @Test
    void deleteRemovesScheduleById() {
        service.delete(1L);

        verify(repo).deleteById(1L);
    }
}
