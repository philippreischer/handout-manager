package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.membership.Membership;
import at.handoutmanager.backend.membership.MembershipRole;
import at.handoutmanager.backend.membership.MembershipService;
import at.handoutmanager.backend.project.Project;
import at.handoutmanager.backend.project.ProjectRepository;
import at.handoutmanager.backend.project.ProjectSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InviteLinkServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final String PROJECT_NAME = "Curse of Strahd";
    // Deliberately not the default of 7 days: a hard-coded lifetime in the service
    // would still pass a test that uses the default.
    private static final Duration TTL = Duration.ofHours(1);
    private static final String OLD_TOKEN = "old-token";
    private static final Instant OLD_EXPIRES_AT = Instant.parse("2026-01-01T00:00:00Z");
    private static final String ACTIVE_TOKEN = "active-token";
    private static final Instant ACTIVE_EXPIRES_AT = Instant.parse("2099-01-01T00:00:00Z");
    private static final String GAME_SYSTEM = "D&D 5e";
    private static final String NICK_NAME = "Van Richten";

    @Mock
    private MembershipService membershipServiceMock;

    @Mock
    private ProjectRepository projectRepositoryMock;

    @Captor
    private ArgumentCaptor<Project> projectCaptor;

    private InviteLinkService sut;
    private Project project;
    private Membership gameMasterMembership;
    private Membership playerMembership;

    @BeforeEach
    void setUp() {
        // A real data holder, not a mock - so @InjectMocks is out and sut is built by hand.
        InviteLinkProperties inviteLinkProperties = new InviteLinkProperties();
        inviteLinkProperties.setTtl(TTL);
        sut = new InviteLinkService(inviteLinkProperties, membershipServiceMock, projectRepositoryMock);

        project = new Project(PROJECT_NAME, GAME_SYSTEM, null);
        ReflectionTestUtils.setField(project, "id", PROJECT_ID);
        gameMasterMembership = new Membership(USER_ID, PROJECT_ID, null, MembershipRole.GAME_MASTER);
        playerMembership = new Membership(USER_ID, PROJECT_ID, null, MembershipRole.PLAYER);
    }

    //createInviteLink
    @Test
    void shouldStoreAndReturnNewToken_whenGameMasterCreatesInviteLink() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectRepositoryMock.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InviteLinkSummary result = sut.createInviteLink(USER_ID, PROJECT_ID);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        Project savedProject = projectCaptor.getValue();
        assertThat(savedProject.getInviteToken()).hasSize(43);
        assertThat(result.token()).isEqualTo(savedProject.getInviteToken());
        assertThat(result.expiresAt()).isEqualTo(savedProject.getInviteTokenExpiresAt());
    }

    @Test
    void shouldSetExpiryFromConfiguredTtl_whenInviteLinkIsCreated() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectRepositoryMock.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Instant before = Instant.now();
        InviteLinkSummary result = sut.createInviteLink(USER_ID, PROJECT_ID);
        Instant after = Instant.now();

        assertThat(result.expiresAt()).isBetween(before.plus(TTL), after.plus(TTL));
    }

    @Test
    void shouldReplaceExistingToken_whenInviteLinkIsRenewed() {
        project.renewInviteToken(OLD_TOKEN, OLD_EXPIRES_AT);
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectRepositoryMock.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        sut.createInviteLink(USER_ID, PROJECT_ID);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getInviteToken()).isNotEqualTo(OLD_TOKEN);
        assertThat(projectCaptor.getValue().getInviteTokenExpiresAt()).isAfter(OLD_EXPIRES_AT);
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnInviteLinkCreation() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.createInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).findById(any());
        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnInviteLinkCreation() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.createInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowProjectNotFound_whenProjectDoesNotExistOnInviteLinkCreation() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.createInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    //getInviteLink
    @Test
    void shouldReturnInviteLink_whenGameMasterRequestsActiveLink() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        InviteLinkSummary result = sut.getInviteLink(USER_ID, PROJECT_ID);

        assertThat(result).isEqualTo(new InviteLinkSummary(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT));
    }

    @Test
    void shouldReturnEmptyInviteLink_whenNoInviteTokenIsSet() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        InviteLinkSummary result = sut.getInviteLink(USER_ID, PROJECT_ID);

        assertThat(result).isEqualTo(new InviteLinkSummary(null, null));
    }

    @Test
    void shouldReturnEmptyInviteLink_whenInviteTokenIsExpired() {
        project.renewInviteToken(OLD_TOKEN, OLD_EXPIRES_AT);
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        InviteLinkSummary result = sut.getInviteLink(USER_ID, PROJECT_ID);

        assertThat(result).isEqualTo(new InviteLinkSummary(null, null));
        // A GET has no side effects: the expired token stays until a cleanup job removes it.
        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnInviteLinkRequest() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.getInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).findById(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnInviteLinkRequest() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.getInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).findById(any());
    }

    @Test
    void shouldThrowProjectNotFound_whenProjectDoesNotExistOnInviteLinkRequest() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    //deleteInviteLink
    @Test
    void shouldClearInviteTokenAndSave_whenGameMasterDeletesInviteLink() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        sut.deleteInviteLink(USER_ID, PROJECT_ID);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getInviteToken()).isNull();
        assertThat(projectCaptor.getValue().getInviteTokenExpiresAt()).isNull();
    }

    @Test
    void shouldNotFail_whenNoInviteLinkExistsOnDeletion() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        assertThatCode(() -> sut.deleteInviteLink(USER_ID, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnInviteLinkDeletion() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.deleteInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnInviteLinkDeletion() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.deleteInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowProjectNotFound_whenProjectDoesNotExistOnInviteLinkDeletion() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteInviteLink(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    //getInvitePreview
    @Test
    void shouldReturnPreview_whenInviteLinkIsActive() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.of(project));
        when(membershipServiceMock.findMembership(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        InvitePreviewSummary result = sut.getInvitePreview(USER_ID, ACTIVE_TOKEN);

        assertThat(result).isEqualTo(new InvitePreviewSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, false));
        // The token is the access here, not a membership: no 404 for non-members.
        verify(membershipServiceMock, never()).findMembershipOrThrow(any(), any());
    }

    @Test
    void shouldMarkAsMember_whenUserIsAlreadyMemberOnPreview() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.of(project));
        when(membershipServiceMock.findMembership(USER_ID, PROJECT_ID)).thenReturn(Optional.of(playerMembership));

        InvitePreviewSummary result = sut.getInvitePreview(USER_ID, ACTIVE_TOKEN);

        assertThat(result.isMember()).isTrue();
    }

    @Test
    void shouldThrowInvalidInviteLink_whenTokenIsUnknownOnPreview() {
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getInvitePreview(USER_ID, ACTIVE_TOKEN))
                .isInstanceOf(InvalidInviteLinkException.class);

        verify(membershipServiceMock, never()).findMembership(any(), any());
    }

    @Test
    void shouldThrowExpiredInviteLink_whenInviteLinkIsExpiredOnPreview() {
        project.renewInviteToken(OLD_TOKEN, OLD_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(OLD_TOKEN)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> sut.getInvitePreview(USER_ID, OLD_TOKEN))
                .isInstanceOf(ExpiredInviteLinkException.class);

        verify(membershipServiceMock, never()).findMembership(any(), any());
    }

    //joinProject
    @Test
    void shouldCreatePlayerMembership_whenUserJoinsViaActiveLink() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.of(project));
        when(membershipServiceMock.findMembership(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());
        when(membershipServiceMock.createMembership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.PLAYER))
                .thenReturn(playerMembership);

        InviteLinkJoinResult result = sut.joinProject(USER_ID, ACTIVE_TOKEN, NICK_NAME);

        verify(membershipServiceMock).createMembership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.PLAYER);
        assertThat(result.isNewMembership()).isTrue();
        assertThat(result.project())
                .isEqualTo(new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, null, MembershipRole.PLAYER));
    }

    @Test
    void shouldNotCreateMembership_whenUserIsAlreadyPlayer() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.of(project));
        when(membershipServiceMock.findMembership(USER_ID, PROJECT_ID)).thenReturn(Optional.of(playerMembership));

        InviteLinkJoinResult result = sut.joinProject(USER_ID, ACTIVE_TOKEN, NICK_NAME);

        verify(membershipServiceMock, never()).createMembership(any(), any(), any(), any());
        assertThat(result.isNewMembership()).isFalse();
        assertThat(result.project().membershipRole()).isEqualTo(MembershipRole.PLAYER);
    }

    @Test
    void shouldKeepGameMasterRole_whenGameMasterOpensOwnLink() {
        project.renewInviteToken(ACTIVE_TOKEN, ACTIVE_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.of(project));
        when(membershipServiceMock.findMembership(USER_ID, PROJECT_ID)).thenReturn(Optional.of(gameMasterMembership));

        InviteLinkJoinResult result = sut.joinProject(USER_ID, ACTIVE_TOKEN, NICK_NAME);

        verify(membershipServiceMock, never()).createMembership(any(), any(), any(), any());
        assertThat(result.isNewMembership()).isFalse();
        assertThat(result.project().membershipRole()).isEqualTo(MembershipRole.GAME_MASTER);
    }

    @Test
    void shouldThrowInvalidInviteLink_whenTokenIsUnknownOnJoin() {
        when(projectRepositoryMock.findByInviteToken(ACTIVE_TOKEN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.joinProject(USER_ID, ACTIVE_TOKEN, NICK_NAME))
                .isInstanceOf(InvalidInviteLinkException.class);

        verify(membershipServiceMock, never()).createMembership(any(), any(), any(), any());
    }

    @Test
    void shouldThrowExpiredInviteLink_whenInviteLinkIsExpiredOnJoin() {
        project.renewInviteToken(OLD_TOKEN, OLD_EXPIRES_AT);
        when(projectRepositoryMock.findByInviteToken(OLD_TOKEN)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> sut.joinProject(USER_ID, OLD_TOKEN, NICK_NAME))
                .isInstanceOf(ExpiredInviteLinkException.class);

        verify(membershipServiceMock, never()).createMembership(any(), any(), any(), any());
    }
}
