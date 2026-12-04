package com.example.alexandria.service;

import com.example.alexandria.repository.TeacherRepository;
import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.entity.Subject;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.security.PasswordUtil;
import com.example.alexandria.service.dto.TeacherDTO;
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

class TeacherServiceTest {
    private static final String LOGIN = "teacher";
    private static final String PASSWORD = "secret123";
    private static final String NEW_PASSWORD = "newpass123";
    private static final String PASSWORD_HASH = PasswordUtil.hashPassword(PASSWORD);

    private final TeacherRepository repo = mock(TeacherRepository.class);
    private final TeacherService service = new TeacherService(repo);
    private final Teacher teacher = Teacher.builder().id(3).fullName("Teacher One").login(LOGIN).password(PASSWORD_HASH)
            .groups(List.of(Group.builder().id(4).name("A1").build())).subjects(List.of(Subject.builder().id(5).subjectName("Math").build())).build();

    @Test
    void findTeacherMapsGroups() {
        when(repo.findById(3L)).thenReturn(Optional.of(teacher));

        assertThat(service.findTeacher(3).groups()).hasSize(1);
    }

    @Test
    void findTeachersReturnsAllTeachers() {
        when(repo.findAll()).thenReturn(List.of(teacher));

        assertThat(service.findTeachers()).hasSize(1);
    }

    @Test
    void findGroupsByTeacherReturnsTeacherGroups() {
        when(repo.findByIdWithGroups(3L)).thenReturn(Optional.of(teacher));

        assertThat(service.findGroupsByTeacher(3)).hasSize(1);
    }

    @Test
    void findSubjectsByTeacherReturnsTeacherSubjects() {
        when(repo.findByIdWithSubjects(3L)).thenReturn(Optional.of(teacher));

        assertThat(service.findSubjectsByTeacher(3)).hasSize(1);
    }

    @Test
    void createSavesTeacherAndReturnsLogin() {
        when(repo.save(any(Teacher.class))).thenAnswer(call -> call.getArgument(0));

        TeacherDTO result = service.create(TeacherDTO.builder().fullName("Teacher Two").login("other").password(PASSWORD).build());

        assertThat(result.login()).isEqualTo("other");
    }

    @Test
    void updateHashesNewPassword() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(teacher));
        when(repo.save(any(Teacher.class))).thenAnswer(call -> call.getArgument(0));

        service.update(LOGIN, TeacherDTO.builder().password(NEW_PASSWORD).build());

        assertThat(PasswordUtil.checkPassword(NEW_PASSWORD, teacher.getPassword())).isTrue();
    }

    @Test
    void deleteRemovesTeacherByLogin() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(teacher));

        service.delete(LOGIN);

        verify(repo).delete(teacher);
    }

    @Test
    void logInReturnsTeacherWhenPasswordMatches() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(teacher));

        assertThat(service.logIn(TeacherDTO.builder().login(LOGIN).password(PASSWORD).build()).id()).isEqualTo(3);
    }

    @Test
    void logInRejectsWrongPassword() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(teacher));
        TeacherDTO wrongPassword = TeacherDTO.builder().login(LOGIN).password("incorrect").build();

        assertThatThrownBy(() -> service.logIn(wrongPassword)).isInstanceOf(ResponseStatusException.class);
    }
}
