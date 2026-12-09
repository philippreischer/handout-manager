package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.project.Project;

public record InvitePreviewSummary(Long projectId,
                                   String projectName,
                                   String gameSystem,
                                   boolean isMember) {
    public static InvitePreviewSummary of(Project project, boolean isMember) {
        return new InvitePreviewSummary(
                project.getId(),
                project.getName(),
                project.getGameSystem(),
                isMember);
    }
}
