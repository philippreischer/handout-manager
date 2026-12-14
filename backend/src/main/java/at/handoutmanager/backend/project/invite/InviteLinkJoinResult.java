package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.project.ProjectSummary;

public record InviteLinkJoinResult(ProjectSummary project,
                                   boolean isNewMembership) {
}
