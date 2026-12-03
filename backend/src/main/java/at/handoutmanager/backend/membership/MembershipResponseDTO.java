package at.handoutmanager.backend.membership;

public record MembershipResponseDTO(Long id,
                                    String userName,
                                    String nickName,
                                    MembershipRole membershipRole,
                                    boolean isCurrentUser) {

    public static MembershipResponseDTO from(MembershipSummary summary) {
        return new MembershipResponseDTO(
                summary.id(),
                summary.userName(),
                summary.nickName(),
                summary.membershipRole(),
                summary.isCurrentUser());
    }
}
