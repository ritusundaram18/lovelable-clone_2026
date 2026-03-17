package com.codingshuttle.projects.lovable_clone.mapper;

import com.codingshuttle.projects.lovable_clone.dto.member.MemberResponse;
import com.codingshuttle.projects.lovable_clone.entity.ProjectMember;
import com.codingshuttle.projects.lovable_clone.entity.ProjectMemberId;
import com.codingshuttle.projects.lovable_clone.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel="spring")
public interface ProjectMemberMapper {
    default Long map(ProjectMemberId value) {
        if (value == null) {
            return null;
        }
        // Assuming ProjectMemberId has a method to get the ID as Long
        return value.getProjectId(); // Replace `getSomeId` with the actual method in ProjectMemberId
    }

    @Mapping(target="userId",source="id")
    @Mapping(target="projectRole",constant="OWNER")
    MemberResponse toProjectMemberResponseFromOwner(User owner);

    @Mapping(target="userId",source="user.id")
    @Mapping(target="username",source="user.username")
    @Mapping(target="name",source="user.name")
    MemberResponse toProjectMemberResponseFromMember(ProjectMember projectMember);
}
