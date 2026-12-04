package com.example.alexandria.service;

import com.example.alexandria.repository.AnnouncementRepository;
import com.example.alexandria.repository.entity.Announcement;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.service.dto.AnnouncementDTO;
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

class AnnouncementServiceTest {
    private static final String OLD_TITLE = "Old";
    private static final String BODY = "Body";

    private final AnnouncementRepository repo = mock(AnnouncementRepository.class);
    private final AnnouncementService service = new AnnouncementService(repo);
    private final Announcement entity = Announcement.builder().id(1).title(OLD_TITLE).content(BODY).authorId(Teacher.builder().id(2).build()).build();

    @Test
    void findAnnouncementMapsAuthor() {
        Announcement announcement = Announcement.builder().id(1).title("News").content("Hello").authorId(Teacher.builder().id(3).build()).build();
        when(repo.findById(1L)).thenReturn(Optional.of(announcement));

        assertThat(service.findAnnouncement(1).authorId()).isEqualTo(3);
    }

    @Test
    void findAnnouncementByTitleReturnsAnnouncement() {
        when(repo.findAnnouncementByTitle(OLD_TITLE)).thenReturn(Optional.of(entity));

        assertThat(service.findAnnouncementByTitle(OLD_TITLE).title()).isEqualTo(OLD_TITLE);
    }

    @Test
    void findAnnouncementsReturnsAllAnnouncements() {
        when(repo.findAll()).thenReturn(List.of(entity));

        assertThat(service.findAnnouncements()).hasSize(1);
    }

    @Test
    void updateChangesTitleAndContent() {
        when(repo.findById(1L)).thenReturn(Optional.of(entity));
        when(repo.save(any(Announcement.class))).thenAnswer(call -> call.getArgument(0));

        service.update(AnnouncementDTO.builder().id(1).title("New").content("Updated").build());

        assertThat(entity.getTitle()).isEqualTo("New");
        assertThat(entity.getContent()).isEqualTo("Updated");
        verify(repo).save(entity);
    }

    @Test
    void createSavesAnnouncementWithAuthor() {
        when(repo.save(any(Announcement.class))).thenAnswer(call -> call.getArgument(0));

        AnnouncementDTO result = service.create(AnnouncementDTO.builder().title("News").content(BODY).authorId(2).build());

        assertThat(result.authorId()).isEqualTo(2);
    }

    @Test
    void createRejectsBlankTitle() {
        AnnouncementDTO invalid = AnnouncementDTO.builder().title("").build();

        assertThatThrownBy(() -> service.create(invalid)).isInstanceOf(ResponseStatusException.class);
        verify(repo, never()).save(any(Announcement.class));
    }

    @Test
    void deleteRemovesEntity() {
        when(repo.findAnnouncementById(1L)).thenReturn(Optional.of(entity));

        service.delete(1L);

        verify(repo).delete(entity);
    }
}
