package at.handoutmanager.backend.project.invite;

public record InvitePreviewResponseDTO(Long projectId,
                                       String projectName,
                                       String gameSystem,
                                       boolean isMember) {

    public static InvitePreviewResponseDTO from(InvitePreviewSummary summary) {
        return new InvitePreviewResponseDTO(
                summary.projectId(),
                summary.projectName(),
                summary.gameSystem(),
                summary.isMember());
    }
}
