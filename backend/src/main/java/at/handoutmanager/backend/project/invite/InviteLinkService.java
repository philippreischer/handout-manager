package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.membership.Membership;
import at.handoutmanager.backend.membership.MembershipRole;
import at.handoutmanager.backend.membership.MembershipService;
import at.handoutmanager.backend.project.Project;
import at.handoutmanager.backend.project.ProjectRepository;
import at.handoutmanager.backend.project.ProjectSummary;
import at.handoutmanager.backend.security.SecureTokenUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class InviteLinkService {

    private static final Logger log = LoggerFactory.getLogger(InviteLinkService.class);

    private final InviteLinkProperties inviteLinkProperties;
    private final MembershipService membershipService;
    private final ProjectRepository projectRepository;

    public InviteLinkService(InviteLinkProperties inviteLinkProperties,
                             MembershipService membershipService,
                             ProjectRepository projectRepository) {
        this.inviteLinkProperties = inviteLinkProperties;
        this.membershipService = membershipService;
        this.projectRepository = projectRepository;
    }

    @Transactional
    public InviteLinkSummary createInviteLink(Long userId, Long projectId) {
        Membership membership = membershipService.findMembershipOrThrow(userId, projectId);
        membershipService.requireGameMaster(membership);

        Project project = findProjectOrThrow(projectId);

        // Stored as plain text on purpose: the game master must be able to copy the
        // link again later. A leaked link only grants joining as a player.
        String token = SecureTokenUtil.createRawToken();
        Instant expiresAt = Instant.now().plus(inviteLinkProperties.getTtl());

        project.renewInviteToken(token, expiresAt);
        Project savedProject = projectRepository.save(project);

        // Never log the token itself: anyone reading the log could join the project.
        log.info("Invite link created for project {} by user {}", projectId, userId);

        return new InviteLinkSummary(savedProject.getInviteToken(), savedProject.getInviteTokenExpiresAt());
    }

    public InviteLinkSummary getInviteLink(Long userId, Long projectId){
        Membership membership = membershipService.findMembershipOrThrow(userId, projectId);
        membershipService.requireGameMaster(membership);

        Project project = findProjectOrThrow(projectId);

        if (!project.hasActiveInviteToken(Instant.now())) {
            return new InviteLinkSummary(null, null);
        }

        return new InviteLinkSummary(project.getInviteToken(), project.getInviteTokenExpiresAt());
    }

    @Transactional
    public void deleteInviteLink(Long userId, Long projectId){
        Membership membership = membershipService.findMembershipOrThrow(userId, projectId);
        membershipService.requireGameMaster(membership);

        Project project = findProjectOrThrow(projectId);
        project.clearInviteToken();

        projectRepository.save(project);

        log.info("Invite link disabled for project {} by user {}", projectId, userId);
    }

    public InvitePreviewSummary getInvitePreview(Long userId, String token){
        Project project = findProjectByActiveInviteTokenOrThrow(token);

        boolean isMember = membershipService.findMembership(userId, project.getId()).isPresent();

        return InvitePreviewSummary.of(project, isMember);
    }

    @Transactional
    public InviteLinkJoinResult joinProject(Long userId, String token, String nickName){
        Project project = findProjectByActiveInviteTokenOrThrow(token);

        Optional<Membership> existingMembership = membershipService.findMembership(userId, project.getId());

        if (existingMembership.isPresent()) {
            MembershipRole role = existingMembership.get().getMembershipRole();
            return new InviteLinkJoinResult(ProjectSummary.of(project, role), false);
        }

        Membership membership = membershipService.createMembership(userId, project.getId(), nickName, MembershipRole.PLAYER);
        log.info("User {} joined project {} via invite link", userId, project.getId());

        return new InviteLinkJoinResult(ProjectSummary.of(project, membership.getMembershipRole()), true);
    }


    // Deliberately duplicated from ProjectService instead of made public there: a public
    // lookup by id without an access check would invite IDOR in a future caller.
    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project does not exist: " + projectId));
    }

    private Project findProjectByActiveInviteTokenOrThrow(String token) {
        Project project = projectRepository.findByInviteToken(token)
                .orElseThrow(() -> new InvalidInviteLinkException("Invite link not valid"));

        if (!project.hasActiveInviteToken(Instant.now())) {
            // Project id, never the token: the message ends up in the log.
            throw new ExpiredInviteLinkException("Invite link expired for project " + project.getId());
        }

        return project;
    }

}
