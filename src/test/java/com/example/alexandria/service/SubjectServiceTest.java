package com.example.alexandria.service;

import com.example.alexandria.repository.SubjectRepository;
import com.example.alexandria.repository.TeacherRepository;
import com.example.alexandria.repository.entity.Subject;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.service.dto.SubjectDTO;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubjectServiceTest {
    private static final String MATH = "Math";
    private static final String PHYSICS = "Physics";

    private final SubjectRepository subjects = mock(SubjectRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final SubjectService service = new SubjectService(subjects, teachers);
    private final Subject subject = Subject.builder().id(8).subjectName(MATH).build();
    private final Teacher teacher = Teacher.builder().id(9).build();

    @Test
    void createSavesSubjectAndReturnsName() {
        when(subjects.save(any(Subject.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(SubjectDTO.builder().id(8).subjectName(MATH).build()).subjectName()).isEqualTo(MATH);
    }

    @Test
    void updateChangesSubjectName() {
        when(subjects.save(any(Subject.class))).thenAnswer(call -> call.getArgument(0));
        when(subjects.findSubjectById(8L)).thenReturn(Optional.of(subject));

        assertThat(service.update(SubjectDTO.builder().id(8).subjectName(PHYSICS).build()).subjectName()).isEqualTo(PHYSICS);
    }

    @Test
    void findSubjectReflectsUpdatedName() {
        when(subjects.save(any(Subject.class))).thenAnswer(call -> call.getArgument(0));
        when(subjects.findSubjectById(8L)).thenReturn(Optional.of(subject));
        service.update(SubjectDTO.builder().id(8).subjectName(PHYSICS).build());

        assertThat(service.findSubject(8L).subjectName()).isEqualTo(PHYSICS);
    }

    @Test
    void findSubjectsReturnsAllSubjects() {
        when(subjects.findAll()).thenReturn(List.of(subject));

        assertThat(service.findSubjects()).hasSize(1);
    }

    @Test
    void assignSubjectsToTeacherReplacesTeacherSubjects() {
        when(subjects.findAllById(List.of(8L))).thenReturn(List.of(subject));
        when(teachers.findById(9L)).thenReturn(Optional.of(teacher));

        service.assignSubjectsToTeacher(9L, List.of(8L));

        assertThat(teacher.getSubjects()).containsExactly(subject);
        verify(teachers).save(teacher);
    }

    @Test
    void assignSubjectsToTeacherRejectsUnknownTeacher() {
        List<Long> subjectIds = List.of(8L);

        assertThatThrownBy(() -> service.assignSubjectsToTeacher(10L, subjectIds)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void deleteRemovesSubjectById() {
        service.delete(8L);

        verify(subjects).deleteById(8L);
    }
}
