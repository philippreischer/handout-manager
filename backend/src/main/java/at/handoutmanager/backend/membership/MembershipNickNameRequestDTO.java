package at.handoutmanager.backend.membership;

import jakarta.validation.constraints.Size;

public record MembershipNickNameRequestDTO(@Size(max = 255, message = "Nickname must not exceed 255 characters")
                                           String nickName) {
}
