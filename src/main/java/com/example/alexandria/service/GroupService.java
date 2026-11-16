package com.example.alexandria.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


import com.example.alexandria.repository.entity.Group;
import com.example.alexandria.repository.GroupRepository;
import com.example.alexandria.repository.TeacherRepository;
import com.example.alexandria.service.dto.GroupDTO;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {
    private final GroupRepository groupRepository;
    private final TeacherRepository teacherRepository;

    public Group findGroup(String name) {
        return groupRepository.findGroupByName(name)
                .orElse(null);
    }

    public GroupDTO findGroup(Long id) {
        return groupRepository.findGroupById(id)
                .map(this::mapGroup)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    public List<GroupDTO> findGroups() {
        return groupRepository.findAll().stream()
                .map(this::mapGroup)
                .toList();
    }

    private GroupDTO mapGroup(Group group) {
        return GroupDTO.builder()
                .id(group.getId())
                .name(group.getName())
                .build();
    }

    public GroupDTO create(GroupDTO group) {
        if (group.name() == null || group.name().isBlank() || group.name().length() > 8) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid group");
        var savedGroup = groupRepository.save(Group.builder()
                .name(group.name())
                .build());
        return mapGroup(savedGroup);
    }

    public GroupDTO update(GroupDTO group) {
        var savedGroup = groupRepository.save(Group.builder()
                .id(group.id())
                .name(group.name())
                .build());
        return mapGroup(savedGroup);
    }

    @Transactional
    public void assignGroupsToTeacher(long teacherId, List<Long> groupIds) {
        var teacher = teacherRepository.findById(teacherId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher not found"));
        List<Group> groups = groupRepository.findAllById(groupIds);
        if (groups.size() != groupIds.stream().distinct().count()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found");
        }
        teacher.setGroups(groups);
        teacherRepository.save(teacher);

    }

    public void delete(Long id) {
        groupRepository.deleteById(id);
    }
}

