package com.example.alexandria.service;

import com.example.alexandria.repository.HomeworkRepository;
import com.example.alexandria.repository.HomeworkStatusRepository;
import com.example.alexandria.repository.StudentRepository;
import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.entity.Homework;
import com.example.alexandria.repository.entity.HomeworkStatus;
import com.example.alexandria.repository.entity.Student;
import com.example.alexandria.service.dto.HomeworkStatusDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HomeworkStatusServiceTest {
    private final HomeworkStatusRepository homeworkStatusRepository = mock(HomeworkStatusRepository.class);
    private final HomeworkRepository homeworkRepository = mock(HomeworkRepository.class);
    private final StudentRepository studentRepository = mock(StudentRepository.class);
    private final HomeworkStatusService service = new HomeworkStatusService(homeworkStatusRepository, homeworkRepository, studentRepository);

    @Test
    void markHomeworkAsDoneSetsDoneAndTimestampOnFirstCompletion() {
        Long homeworkId = 4L;
        Long studentId = 2L;
        Homework homework = homework(homeworkId, "A1");
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework).student(student).isDone(false).build();
        when(homeworkRepository.findById(homeworkId)).thenReturn(Optional.of(homework));
        when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findByHomeworkIdAndStudentId(homeworkId, studentId)).thenReturn(Optional.of(status));

        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);
        HomeworkStatusDTO result = service.markHomeworkAsDone(homeworkId, studentId);
        Instant after = Instant.now();

        assertThat(status.isDone()).isTrue();
        assertThat(status.getMarkedAt()).isBetween(before, after);
        assertThat(result.id()).isEqualTo(9);
        assertThat(result.homeworkId()).isEqualTo(4);
        assertThat(result.studentId()).isEqualTo(2);
        assertThat(result.isDone()).isTrue();
        assertThat(result.markedAt()).isEqualTo(status.getMarkedAt().toString());
        verify(homeworkStatusRepository).insertIfAbsent(4L, 2L);
        verify(homeworkStatusRepository).save(status);
    }

    @Test
    void markHomeworkAsDoneKeepsOriginalTimestampWhenAlreadyDone() {
        Long homeworkId = 4L;
        Long studentId = 2L;
        Instant original = Instant.parse("2030-02-03T04:05:06Z");
        Homework homework = homework(homeworkId, "A1");
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework).student(student).isDone(true).markedAt(original).build();
        when(homeworkRepository.findById(homeworkId)).thenReturn(Optional.of(homework));
        when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findByHomeworkIdAndStudentId(homeworkId, studentId)).thenReturn(Optional.of(status));

        HomeworkStatusDTO result = service.markHomeworkAsDone(homeworkId, studentId);

        assertThat(status.getMarkedAt()).isEqualTo(original);
        assertThat(result.isDone()).isTrue();
        assertThat(result.markedAt()).isEqualTo("2030-02-03T04:05:06Z");
        verify(homeworkStatusRepository, never()).save(any(HomeworkStatus.class));
    }

    @Test
    void markHomeworkAsDoneRejectsUnknownHomework() {
        when(homeworkRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markHomeworkAsDone(4L, 2L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(studentRepository, homeworkStatusRepository);
    }

    @Test
    void markHomeworkAsDoneRejectsUnknownStudent() {
        Long studentId = 2L;
        when(homeworkRepository.findById(4L)).thenReturn(Optional.of(homework(4L, "A1")));
        when(studentRepository.findById(studentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markHomeworkAsDone(4L, studentId))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void markHomeworkAsDoneRejectsStudentOutsideHomeworkGroup() {
        Long studentId = 2L;
        Student student = Student.builder().id(2).groupName("B1").build();
        when(homeworkRepository.findById(4L)).thenReturn(Optional.of(homework(4L, "A1")));
        when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> service.markHomeworkAsDone(4L, studentId))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("Student is not in homework group");
                });
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void findByHomeworkIdAndDoneReturnsMatchingStatusesAfterReconciling() {
        Long homeworkId = 4L;
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework(homeworkId, "A1")).student(student).isDone(true).markedAt(Instant.parse("2030-02-03T04:05:06Z")).build();
        when(homeworkRepository.findById(homeworkId)).thenReturn(Optional.of(homework(homeworkId, "A1")));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findByHomeworkIdAndIsDone(homeworkId, true)).thenReturn(List.of(status));

        List<HomeworkStatusDTO> result = service.findByHomeworkIdAndDone(homeworkId, true);

        assertThat(result).singleElement().satisfies(dto -> {
            assertThat(dto.id()).isEqualTo(9);
            assertThat(dto.homeworkId()).isEqualTo(4);
            assertThat(dto.studentId()).isEqualTo(2);
            assertThat(dto.isDone()).isTrue();
            assertThat(dto.markedAt()).isEqualTo("2030-02-03T04:05:06Z");
        });
        verify(homeworkStatusRepository).insertIfAbsent(4L, 2L);
    }

    @Test
    void findByHomeworkIdAndDoneRejectsUnknownHomework() {
        when(homeworkRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByHomeworkIdAndDone(4L, false))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void findByHomeworkIdReturnsAllStatusesAfterReconciling() {
        Long homeworkId = 4L;
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework(homeworkId, "A1")).student(student).isDone(false).build();
        when(homeworkRepository.findById(homeworkId)).thenReturn(Optional.of(homework(homeworkId, "A1")));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findByHomeworkId(homeworkId)).thenReturn(List.of(status));

        List<HomeworkStatusDTO> result = service.findByHomeworkId(homeworkId);

        assertThat(result).singleElement().satisfies(dto -> {
            assertThat(dto.homeworkId()).isEqualTo(4);
            assertThat(dto.studentId()).isEqualTo(2);
            assertThat(dto.isDone()).isFalse();
            assertThat(dto.markedAt()).isNull();
        });
        verify(homeworkStatusRepository).insertIfAbsent(4L, 2L);
    }

    @Test
    void findByHomeworkIdRejectsUnknownHomework() {
        when(homeworkRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByHomeworkId(4L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void findByStudentIdReconcilesOnlyHomeworkInStudentsGroup() {
        Long studentId = 2L;
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework(4L, "A1")).student(student).isDone(false).build();
        when(studentRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(homeworkRepository.findAll()).thenReturn(List.of(homework(4L, "A1"), homework(6L, "B1")));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findByStudentId(studentId)).thenReturn(List.of(status));

        List<HomeworkStatusDTO> result = service.findByStudentId(studentId);

        assertThat(result).singleElement().satisfies(dto -> {
            assertThat(dto.homeworkId()).isEqualTo(4);
            assertThat(dto.studentId()).isEqualTo(2);
        });
        verify(homeworkStatusRepository).insertIfAbsent(4L, 2L);
        verify(homeworkStatusRepository, never()).insertIfAbsent(6L, 2L);
        verify(studentRepository, never()).findByGroupName("B1");
    }

    @Test
    void findByStudentIdRejectsUnknownStudent() {
        Long studentId = 2L;
        when(studentRepository.findById(studentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByStudentId(studentId))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void findAllReconcilesEveryHomeworkAndMapsAllStatuses() {
        Student student = Student.builder().id(2).groupName("A1").build();
        HomeworkStatus status = HomeworkStatus.builder().id(9).homework(homework(4L, "A1")).student(student).isDone(true).markedAt(Instant.parse("2030-02-03T04:05:06Z")).build();
        when(homeworkRepository.findAll()).thenReturn(List.of(homework(4L, "A1")));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(student));
        when(homeworkStatusRepository.findAll()).thenReturn(List.of(status));

        List<HomeworkStatusDTO> result = service.findAll();

        assertThat(result).singleElement().satisfies(dto -> {
            assertThat(dto.id()).isEqualTo(9);
            assertThat(dto.isDone()).isTrue();
            assertThat(dto.markedAt()).isEqualTo("2030-02-03T04:05:06Z");
        });
        verify(homeworkStatusRepository).insertIfAbsent(4L, 2L);
    }

    private static Homework homework(long id, String groupName) {
        return Homework.builder().id(id).group(Group.builder().name(groupName).build()).build();
    }
}
