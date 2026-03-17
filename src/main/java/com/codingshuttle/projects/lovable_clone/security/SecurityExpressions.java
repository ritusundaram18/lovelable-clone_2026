package com.codingshuttle.projects.lovable_clone.security;

import com.codingshuttle.projects.lovable_clone.enums.ProjectPermission;
import com.codingshuttle.projects.lovable_clone.enums.ProjectRole;
import com.codingshuttle.projects.lovable_clone.repository.ProjectMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("security")
@RequiredArgsConstructor
public class SecurityExpressions {
    private  final ProjectMemberRepository projectMemberRepository;
    private  final AuthUtil authUtil;

    private boolean hasPermission(Long projectId, ProjectPermission requiredPermission) {
        Long userId = authUtil.getCurrentUserId();
        return projectMemberRepository.findRoleProjectIdAndUserId(projectId, userId)
                .map(role -> role.getPermissions().contains(ProjectPermission.VIEW))
                .orElse(false);
    }
    public boolean canViewProject(Long projectId) {
        return hasPermission(projectId, ProjectPermission.VIEW);

        // Implement logic to check if the authenticated user can view the project
//        Long userId=authUtil.getCurrentUserId();
//        return projectMemberRepository.findRoleProjectIdAndUserId(projectId,userId)
//                .map(role ->role.getPermissions().contains(ProjectPermission.VIEW))
//                .orElse(false) ; // Placeholder, replace with actual implementation
    }
    public boolean canEditProject(Long projectId) {
        return hasPermission(projectId, ProjectPermission.EDIT);
//        Long userId=authUtil.getCurrentUserId();
//        return projectMemberRepository.findRoleProjectIdAndUserId(projectId,userId).
//                map(role ->role.getPermissions().contains(ProjectPermission.EDIT))
//                        .orElse(false) ;
    }
    public boolean canDeleteProject(Long projectId) {
        return hasPermission(projectId, ProjectPermission.DELETE);
    }

    public boolean canViewMembers(Long projectId) {
        return hasPermission(projectId, ProjectPermission.VIEW_MEMBERS);
    }
    public boolean canManageMembers(Long projectId) {
        return hasPermission(projectId, ProjectPermission.MANAGE_MEMBERS);
    }
}
