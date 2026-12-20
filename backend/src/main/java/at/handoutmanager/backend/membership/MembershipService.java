package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.common.*;
import at.handoutmanager.backend.user.User;
import at.handoutmanager.backend.user.UserNotFoundException;
import at.handoutmanager.backend.user.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.text.Collator;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MembershipService {

    private static final Logger log = LoggerFactory.getLogger(MembershipService.class);

    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public MembershipService(MembershipRepository membershipRepository, UserRepository userRepository) {
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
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

    @Transactional
    public MembershipSummary updateMemberNickName(Long userId, Long projectId,
                                                  Long membershipId, String nickName){
        Membership callerMembership = findMembershipOrThrow(userId, projectId);
        requireGameMaster(callerMembership);

        Membership membership = findMembershipByIdAndProjectIdOrThrow(membershipId, projectId);
        User user = findUserByIdOrThrow(membership.getUserId());

        String normalizedNickName = StringUtil.blankToNull(nickName);
        membership.setNickName(normalizedNickName);

        boolean isCurrentUser = userId.equals(membership.getUserId());

        Membership updatedMembership = membershipRepository.save(membership);

        log.info("Nickname of membership {} changed in project {} by user {}", membershipId, projectId, userId);

        return MembershipSummary.of(updatedMembership, user, isCurrentUser);
    }

    @Transactional
    public MembershipSummary updateOwnNickName(Long userId, Long projectId, String nickName){
        Membership membership = findMembershipOrThrow(userId, projectId);

        User user = findUserByIdOrThrow(userId);

        String normalizedNickName = StringUtil.blankToNull(nickName);
        membership.setNickName(normalizedNickName);

        Membership updatedMembership = membershipRepository.save(membership);

        log.info("User {} changed own nickname in project {}", userId, projectId);

        return MembershipSummary.of(updatedMembership, user, true);
    }


    @Transactional
    public void removeMembership(Long userId, Long projectId, Long membershipId){
        Membership callerMembership = findMembershipOrThrow(userId, projectId);
        requireGameMaster(callerMembership);

        Membership membership = findMembershipByIdAndProjectIdOrThrow(membershipId, projectId);
        requireNotGameMaster(membership);
        membershipRepository.delete(membership);

        log.info("Membership {} removed from project {} by user {}", membershipId, projectId, userId);
    }

    @Transactional
    public void leaveProject(Long userId, Long projectId){
        Membership membership = findMembershipOrThrow(userId, projectId);

        requireNotGameMaster(membership);
        membershipRepository.delete(membership);
        log.info("User {} left project {}", userId, projectId);
    }

    public Membership createMembership(Long userId, Long projectId,
                                       String nickName, MembershipRole membershipRole){
        String normalizedNickName = StringUtil.blankToNull(nickName);
        Membership membership = new Membership(userId, projectId, normalizedNickName, membershipRole);

        return membershipRepository.save(membership);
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

    private void requireNotGameMaster(Membership membership) {
        if (membership.getMembershipRole() == MembershipRole.GAME_MASTER) {
            throw new GameMasterMembershipException(
                    "userId: " + membership.getUserId() + ", projectId: " + membership.getProjectId());
        }
    }

    private Membership findMembershipByIdAndProjectIdOrThrow(Long membershipId, Long projectId){
        return membershipRepository.findByIdAndProjectId(membershipId, projectId)
                .orElseThrow(()-> new MembershipNotFoundException(
                        "Membership with membershipId: " + membershipId +
                                " does not exist or does not belong to project, projectId: " + projectId));
    }

    private User findUserByIdOrThrow(Long userId){
        return userRepository.findById(userId)
                .orElseThrow(()-> new UserNotFoundException(userId));
    }

    private String displayName(MembershipSummary summary) {
        return summary.nickName() != null ? summary.nickName() : summary.userName();
    }
}
