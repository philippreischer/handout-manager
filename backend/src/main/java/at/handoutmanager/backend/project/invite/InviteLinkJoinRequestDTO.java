package at.handoutmanager.backend.project.invite;

import jakarta.validation.constraints.Size;

public record InviteLinkJoinRequestDTO(@Size(max = 255, message = "Nickname must not exceed 255 characters")
                                       String nickName) {
}
