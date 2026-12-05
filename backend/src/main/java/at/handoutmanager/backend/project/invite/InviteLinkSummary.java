package at.handoutmanager.backend.project.invite;

import java.time.Instant;

public record InviteLinkSummary(String token, Instant expiresAt) {
}
