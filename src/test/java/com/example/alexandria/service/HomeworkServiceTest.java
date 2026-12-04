package com.example.alexandria.service;

import com.example.alexandria.repository.GroupRepository;
import com.example.alexandria.repository.HomeworkRepository;
import com.example.alexandria.repository.HomeworkStatusRepository;
import com.example.alexandria.repository.StudentRepository;
import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.entity.Homework;
import com.example.alexandria.repository.entity.HomeworkStatus;
import com.example.alexandria.repository.entity.Student;
import com.example.alexandria.repository.entity.Subject;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.service.dto.HomeworkDTO;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HomeworkServiceTest {
    private final HomeworkRepository homeworkRepository = mock(HomeworkRepository.class);
    private final HomeworkStatusRepository homeworkStatusRepository = mock(HomeworkStatusRepository.class);
    private final StudentRepository studentRepository = mock(StudentRepository.class);
    private final GroupRepository groupRepository = mock(GroupRepository.class);
    private final HomeworkService service = new HomeworkService(homeworkRepository, homeworkStatusRepository, studentRepository, groupRepository);

    @Test
    void createSavesHomeworkAndCreatesUndoneStatusForEachGroupStudent() {
        when(groupRepository.findById(5L)).thenReturn(Optional.of(Group.builder().id(5).name("A1").build()));
        when(homeworkRepository.save(any(Homework.class))).thenAnswer(call -> {
            Homework saved = call.getArgument(0);
            saved.setId(11);
            return saved;
        });
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of(
                Student.builder().id(21).groupName("A1").build(),
                Student.builder().id(22).groupName("A1").build()));

        HomeworkDTO result = service.create(validDto().build());

        assertThat(result.id()).isEqualTo(11);
        assertThat(result.title()).isEqualTo("Essay");
        assertThat(result.description()).isEqualTo("Write it");
        assertThat(result.deadline()).isEqualTo("2030-01-01T00:00:00Z");
        assertThat(result.subjectId()).isEqualTo(7);
        assertThat(result.teacherId()).isEqualTo(6);
        assertThat(result.groupId()).isEqualTo(5);

        ArgumentCaptor<HomeworkStatus> statuses = ArgumentCaptor.forClass(HomeworkStatus.class);
        verify(homeworkStatusRepository, times(2)).save(statuses.capture());
        assertThat(statuses.getAllValues()).allSatisfy(status -> {
            assertThat(status.isDone()).isFalse();
            assertThat(status.getMarkedAt()).isNotNull();
            assertThat(status.getHomework().getId()).isEqualTo(11);
        });
        assertThat(statuses.getAllValues()).extracting(status -> status.getStudent().getId()).containsExactly(21L, 22L);
    }

    @Test
    void createDoesNotCreateStatusesWhenGroupHasNoStudents() {
        when(groupRepository.findById(5L)).thenReturn(Optional.of(Group.builder().id(5).name("A1").build()));
        when(homeworkRepository.save(any(Homework.class))).thenAnswer(call -> call.getArgument(0));
        when(studentRepository.findByGroupName("A1")).thenReturn(List.of());

        service.create(validDto().build());

        verify(homeworkRepository).save(any(Homework.class));
        verifyNoInteractions(homeworkStatusRepository);
    }

    @Test
    void createRejectsUnknownGroup() {
        when(groupRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(validDto().build()))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(homeworkRepository, never()).save(any(Homework.class));
        verifyNoInteractions(homeworkStatusRepository, studentRepository);
    }

    @Test
    void createRejectsNullTitle() {
        assertCreateRejectedBeforeLookup(validDto().title(null).build(), "Invalid homework");
    }

    @Test
    void createRejectsBlankTitle() {
        assertCreateRejectedBeforeLookup(validDto().title("   ").build(), "Invalid homework");
    }

    @Test
    void createRejectsTitleLongerThan255Characters() {
        assertCreateRejectedBeforeLookup(validDto().title("a".repeat(256)).build(), "Invalid homework");
    }

    @Test
    void createRejectsNullDescription() {
        assertCreateRejectedBeforeLookup(validDto().description(null).build(), "Invalid homework");
    }

    @Test
    void createRejectsBlankDescription() {
        assertCreateRejectedBeforeLookup(validDto().description(" ").build(), "Invalid homework");
    }

    @Test
    void createRejectsMissingDeadline() {
        assertCreateRejectedBeforeLookup(validDto().deadline(null).build(), "Invalid homework");
    }

    @Test
    void createRejectsUnparseableDeadline() {
        assertCreateRejectedBeforeLookup(validDto().deadline("next tuesday").build(), "Invalid deadline");
    }

    @Test
    void createRejectsNonPositiveGroupId() {
        assertCreateRejectedBeforeLookup(validDto().groupId(0).build(), "Invalid homework");
    }

    @Test
    void createRejectsNonPositiveSubjectId() {
        assertCreateRejectedBeforeLookup(validDto().subjectId(0).build(), "Invalid homework");
    }

    @Test
    void createRejectsNonPositiveTeacherId() {
        assertCreateRejectedBeforeLookup(validDto().teacherId(0).build(), "Invalid homework");
    }

    @Test
    void updateChangesFieldsWhenGroupIsUnchanged() {
        Homework existing = Homework.builder().id(4).title("Old").description("Old description")
                .deadline(Instant.parse("2029-01-01T00:00:00Z"))
                .group(Group.builder().id(5).name("A1").build())
                .subject(Subject.builder().id(1).build())
                .teacher(Teacher.builder().id(2).build())
                .build();
        when(homeworkRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(homeworkRepository.save(any(Homework.class))).thenAnswer(call -> call.getArgument(0));

        HomeworkDTO result = service.update(4L, validDto().build());

        assertThat(result.id()).isEqualTo(4);
        assertThat(result.title()).isEqualTo("Essay");
        assertThat(result.description()).isEqualTo("Write it");
        assertThat(result.deadline()).isEqualTo("2030-01-01T00:00:00Z");
        assertThat(result.subjectId()).isEqualTo(7);
        assertThat(result.teacherId()).isEqualTo(6);
        assertThat(result.groupId()).isEqualTo(5);
        verify(homeworkRepository).save(existing);
        verify(homeworkStatusRepository, never()).existsByHomeworkId(anyLong());
    }

    @Test
    void updateAllowsGroupChangeWhenNoAssignmentsExist() {
        Homework existing = Homework.builder().id(4).group(Group.builder().id(5).name("A1").build()).build();
        when(homeworkRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(homeworkStatusRepository.existsByHomeworkId(4L)).thenReturn(false);
        when(homeworkRepository.save(any(Homework.class))).thenAnswer(call -> call.getArgument(0));

        HomeworkDTO result = service.update(4L, validDto().groupId(6).build());

        assertThat(result.groupId()).isEqualTo(6);
        verify(homeworkRepository).save(existing);
    }

    @Test
    void updateRejectsGroupChangeOnceAssignmentsExist() {
        Homework existing = Homework.builder().id(4).group(Group.builder().id(5).name("A1").build()).build();
        when(homeworkRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(homeworkStatusRepository.existsByHomeworkId(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(4L, validDto().groupId(6).build()))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("Cannot change group after assignments exist");
                });
        verify(homeworkRepository, never()).save(any(Homework.class));
    }

    @Test
    void updateRejectsUnknownHomework() {
        when(homeworkRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(4L, validDto().build()))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getReason()).isEqualTo("Homework not found");
                });
        verify(homeworkRepository, never()).save(any(Homework.class));
    }

    @Test
    void updateRejectsUnparseableDeadlineBeforeLookup() {
        assertUpdateRejectedBeforeLookup(validDto().deadline("31/12/2030").build(), "Invalid deadline");
    }

    @Test
    void updateRejectsInvalidPayloadBeforeLookup() {
        assertUpdateRejectedBeforeLookup(validDto().title("").build(), "Invalid homework");
    }

    @Test
    void findHomeworkByTitleReturnsMappedDto() {
        when(homeworkRepository.findHomeworkByTitle("Essay")).thenReturn(Optional.of(storedHomework()));

        HomeworkDTO result = service.findHomeworkByTitle("Essay");

        assertThat(result.id()).isEqualTo(4);
        assertThat(result.subjectId()).isEqualTo(7);
        assertThat(result.teacherId()).isEqualTo(6);
        assertThat(result.groupId()).isEqualTo(5);
        assertThat(result.deadline()).isEqualTo("2030-01-01T00:00:00Z");
    }

    @Test
    void findHomeworkMapsGroupId() {
        when(homeworkRepository.findHomeworkById(4L)).thenReturn(Optional.of(storedHomework()));

        assertThat(service.findHomework(4).groupId()).isEqualTo(5);
    }

    @Test
    void findHomeworkMapsDeadline() {
        when(homeworkRepository.findHomeworkById(4L)).thenReturn(Optional.of(storedHomework()));

        assertThat(service.findHomework(4).deadline()).isEqualTo("2030-01-01T00:00:00Z");
    }

    @Test
    void findHomeworksMapsEveryStoredHomework() {
        when(homeworkRepository.findAll()).thenReturn(List.of(storedHomework(), storedHomework()));

        assertThat(service.findHomeworks()).hasSize(2).allSatisfy(dto -> assertThat(dto.title()).isEqualTo("Essay"));
    }

    private void assertCreateRejectedBeforeLookup(HomeworkDTO dto, String reason) {
        assertRejected(() -> service.create(dto), reason);
    }

    private void assertUpdateRejectedBeforeLookup(HomeworkDTO dto, String reason) {
        assertRejected(() -> service.update(4L, dto), reason);
    }

    private void assertRejected(ThrowingCallable call, String reason) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getReason()).isEqualTo(reason);
                });
        verifyNoInteractions(homeworkRepository, homeworkStatusRepository, studentRepository, groupRepository);
    }

    private static HomeworkDTO.HomeworkDTOBuilder validDto() {
        return HomeworkDTO.builder()
                .title("Essay")
                .description("Write it")
                .deadline("2030-01-01T00:00:00Z")
                .subjectId(7)
                .teacherId(6)
                .groupId(5);
    }

    private static Homework storedHomework() {
        return Homework.builder().id(4).title("Essay").description("Write it")
                .deadline(Instant.parse("2030-01-01T00:00:00Z"))
                .group(Group.builder().id(5).build())
                .teacher(Teacher.builder().id(6).build())
                .subject(Subject.builder().id(7).build())
                .build();
    }
}
