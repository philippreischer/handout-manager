package at.handoutmanager.backend.project.invite;

import java.time.Instant;

public record InviteLinkResponseDTO(String token, Instant expiresAt) {
    public static InviteLinkResponseDTO from(InviteLinkSummary summary) {
        return new InviteLinkResponseDTO(
                summary.token(),
                summary.expiresAt());
    }
}
