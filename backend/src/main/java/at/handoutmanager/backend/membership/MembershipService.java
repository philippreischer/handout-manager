package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.common.StringUtil;
import at.handoutmanager.backend.user.User;
import at.handoutmanager.backend.user.UserRepository;
import org.springframework.stereotype.Service;

import java.text.Collator;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public MembershipService(MembershipRepository membershipRepository, UserRepository userRepository) {
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    public Membership createMembership(Long userId, Long projectId,
                                       String nickName, MembershipRole membershipRole){
        String normalizedNickName = StringUtil.blankToNull(nickName);
        Membership membership = new Membership(userId, projectId, normalizedNickName, membershipRole);

        return membershipRepository.save(membership);
    }

    public List<MembershipSummary> getMembershipsForProject(Long userId, Long projectId){
        findMembershipOrThrow(userId, projectId);

        List<Membership> memberships = membershipRepository.findByProjectId(projectId);

        List<Long> userIds = memberships.stream()
                .map(Membership::getUserId)
                .toList();

        Map<Long, User> usersById = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<MembershipSummary> summaries = memberships.stream()
                .map(membership -> MembershipSummary.of(
                        membership,
                        usersById.get(membership.getUserId()),
                        membership.getUserId().equals(userId)
                ))
                .toList();

        Collator collator = Collator.getInstance(Locale.GERMAN);

        return summaries.stream()
                .sorted(Comparator
                        .comparing((MembershipSummary summary) -> summary.membershipRole() != MembershipRole.GAME_MASTER)
                        .thenComparing(this::displayName, collator))
                .toList();
    }

    public List<Membership> getMembershipsByUserId(Long userId){
        return membershipRepository.findByUserId(userId);
    }

    public Optional<Membership> findMembership(Long userId, Long projectId){
        return membershipRepository.findByUserIdAndProjectId(userId, projectId);
    }

    public Membership findMembershipOrThrow(Long userId, Long projectId){
        return findMembership(userId, projectId)
                .orElseThrow(()-> new ProjectNotFoundException(
                        "No membership found, userId: " + userId + ", projectId: " + projectId));
    }

    public void requireGameMaster(Membership membership){
        if (membership.getMembershipRole() != MembershipRole.GAME_MASTER){
            throw new ProjectAccessDeniedException(
                    "userId: " + membership.getUserId() + ", projectId: " + membership.getProjectId());
        }
    }

    private String displayName(MembershipSummary summary) {
        return summary.nickName() != null ? summary.nickName() : summary.userName();
    }
}
