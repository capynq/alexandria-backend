package com.example.alexandria.service;

import com.example.alexandria.repository.StudentRepository;
import com.example.alexandria.repository.entity.Student;
import com.example.alexandria.security.PasswordUtil;
import com.example.alexandria.service.dto.GroupDTO;
import com.example.alexandria.service.dto.StudentDTO;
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

class StudentServiceTest {
    private static final String LOGIN = "student";
    private static final String PASSWORD = "secret123";
    private static final String NEW_PASSWORD = "newpass123";
    private static final String GROUP_NAME = "A1";
    private static final String PASSWORD_HASH = PasswordUtil.hashPassword(PASSWORD);

    private final StudentRepository repo = mock(StudentRepository.class);
    private final GroupService groups = mock(GroupService.class);
    private final StudentService service = new StudentService(repo, groups);
    private final Student student = Student.builder().id(2).login(LOGIN).password(PASSWORD_HASH).groupName(GROUP_NAME).build();

    @Test
    void createReturnsStudentWithLogin() {
        StudentDTO dto = StudentDTO.builder().fullName("Student One").login(LOGIN).password(PASSWORD).groupName(GROUP_NAME).build();
        when(repo.save(any(Student.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(dto).login()).isEqualTo(LOGIN);
    }

    @Test
    void createCreatesGroupWhenItDoesNotExist() {
        StudentDTO dto = StudentDTO.builder().fullName("Student One").login(LOGIN).password(PASSWORD).groupName(GROUP_NAME).build();
        when(repo.save(any(Student.class))).thenAnswer(call -> call.getArgument(0));

        service.create(dto);

        verify(groups).create(any(GroupDTO.class));
    }

    @Test
    void findStudentReturnsMappedStudent() {
        when(repo.findById(2L)).thenReturn(Optional.of(student));

        assertThat(service.findStudent(2).login()).isEqualTo(LOGIN);
    }

    @Test
    void findStudentsReturnsAllStudents() {
        when(repo.findAll()).thenReturn(List.of(student));

        assertThat(service.findStudents()).hasSize(1);
    }

    @Test
    void updateHashesNewPassword() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(student));

        service.update(LOGIN, StudentDTO.builder().login(LOGIN).password(NEW_PASSWORD).build());

        assertThat(PasswordUtil.checkPassword(NEW_PASSWORD, student.getPassword())).isTrue();
    }

    @Test
    void deleteRemovesStudentByLogin() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(student));

        service.delete(LOGIN);

        verify(repo).delete(student);
    }

    @Test
    void logInReturnsStudentWhenPasswordMatches() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(student));

        assertThat(service.logIn(StudentDTO.builder().login(LOGIN).password(PASSWORD).build()).id()).isEqualTo(2);
    }

    @Test
    void logInRejectsWrongPassword() {
        when(repo.findByLogin(LOGIN)).thenReturn(Optional.of(student));
        StudentDTO wrongPassword = StudentDTO.builder().login(LOGIN).password("incorrect").build();

        assertThatThrownBy(() -> service.logIn(wrongPassword)).isInstanceOf(ResponseStatusException.class);
    }
}
