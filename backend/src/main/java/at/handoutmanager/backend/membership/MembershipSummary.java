package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.user.User;

public record MembershipSummary(Long id,
                                String userName,
                                String nickName,
                                MembershipRole membershipRole,
                                boolean isCurrentUser) {

    public static MembershipSummary of(Membership membership,
                                       User user,
                                       boolean isCurrentUser) {
        return new MembershipSummary(
                membership.getId(),
                user.getUserName(),
                membership.getNickName(),
                membership.getMembershipRole(),
                isCurrentUser);
    }
}
