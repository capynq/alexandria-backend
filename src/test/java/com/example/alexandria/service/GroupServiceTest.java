package com.example.alexandria.service;

import com.example.alexandria.repository.GroupRepository;
import com.example.alexandria.repository.TeacherRepository;
import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.entity.Teacher;
import com.example.alexandria.service.dto.GroupDTO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GroupServiceTest {
    private static final String GROUP_NAME = "A1";

    private final GroupRepository groups = mock(GroupRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final GroupService service = new GroupService(groups, teachers);
    private final Group group = Group.builder().id(5).name(GROUP_NAME).build();
    private final Teacher teacher = Teacher.builder().id(9).build();

    @Test
    void createSavesGroupAndReturnsName() {
        when(groups.save(any(Group.class))).thenReturn(group);

        assertThat(service.create(GroupDTO.builder().name(GROUP_NAME).build()).name()).isEqualTo(GROUP_NAME);
    }

    @Test
    void assignGroupsToTeacherReplacesTeacherGroups() {
        when(teachers.findById(9L)).thenReturn(Optional.of(teacher));
        when(groups.findAllById(List.of(5L))).thenReturn(List.of(group));

        service.assignGroupsToTeacher(9L, List.of(5L));

        assertThat(teacher.getGroups()).containsExactly(group);
        verify(teachers).save(teacher);
    }

    @Test
    void findGroupByNameReturnsEntity() {
        when(groups.findGroupByName(GROUP_NAME)).thenReturn(Optional.of(group));

        assertThat(service.findGroup(GROUP_NAME)).isSameAs(group);
    }

    @Test
    void findGroupByIdReturnsMappedGroup() {
        when(groups.findGroupById(5L)).thenReturn(Optional.of(group));

        assertThat(service.findGroup(5L).name()).isEqualTo(GROUP_NAME);
    }

    @Test
    void findGroupsReturnsAllGroups() {
        when(groups.findAll()).thenReturn(List.of(group));

        assertThat(service.findGroups()).hasSize(1);
    }

    @Test
    void updateSavesGroupWithNewName() {
        when(groups.save(any(Group.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.update(GroupDTO.builder().id(5L).name("B1").build()).name()).isEqualTo("B1");
    }

    @Test
    void deleteRemovesGroupById() {
        service.delete(5L);

        verify(groups).deleteById(5L);
    }
}
