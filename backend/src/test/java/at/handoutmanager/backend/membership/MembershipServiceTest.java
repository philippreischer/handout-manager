package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.user.User;
import at.handoutmanager.backend.user.UserNotFoundException;
import at.handoutmanager.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.GameMasterMembershipException;
import at.handoutmanager.backend.common.MembershipNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final Long MEMBERSHIP_ID = 3L;
    private static final String NICK_NAME = "Strahd von Zarovich";
    private static final String BLANK_NICK_NAME = "   ";
    private static final String NICK_NAME_WITH_SURROUNDING_SPACES = "  Strahd von Zarovich  ";
    private static final Long BERT_ID = 11L;
    private static final Long ANTON_ID = 12L;
    private static final Long AERNI_ID = 13L;
    private static final String ZORA = "Zora";
    private static final String BERT = "Bert";
    private static final String ANTON = "Anton";
    private static final String XAVER = "Xaver";
    private static final String AERNI = "Ärni";

    @Mock
    private MembershipRepository membershipRepositoryMock;

    @Mock
    private UserRepository userRepositoryMock;

    @InjectMocks
    private MembershipService sut;

    @Captor
    private ArgumentCaptor<Membership> membershipCaptor;

    private User zora;
    private User bert;
    private User anton;
    private User aerni;
    private Membership zoraMembership;
    private Membership bertMembership;
    private Membership antonMembership;
    private Membership aerniMembership;

    @BeforeEach
    void setUp() {
        zora = userWithId(USER_ID, ZORA);
        bert = userWithId(BERT_ID, BERT);
        anton = userWithId(ANTON_ID, ANTON);
        aerni = userWithId(AERNI_ID, AERNI);

        zoraMembership = new Membership(USER_ID, PROJECT_ID, null, MembershipRole.GAME_MASTER);
        bertMembership = new Membership(BERT_ID, PROJECT_ID, null, MembershipRole.PLAYER);
        antonMembership = new Membership(ANTON_ID, PROJECT_ID, XAVER, MembershipRole.PLAYER);
        aerniMembership = new Membership(AERNI_ID, PROJECT_ID, null, MembershipRole.PLAYER);
    }

    @Test
    void shouldStoreNullNickName_whenNickNameIsNull() {
        sut.createMembership(USER_ID, PROJECT_ID, null, MembershipRole.GAME_MASTER);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isNull();
    }

    @Test
    void shouldStoreNullNickName_whenNickNameIsBlank() {
        sut.createMembership(USER_ID, PROJECT_ID, BLANK_NICK_NAME, MembershipRole.GAME_MASTER);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isNull();
    }

    @Test
    void shouldKeepNickNameUnchanged_whenNickNameHasSurroundingSpaces() {
        sut.createMembership(USER_ID, PROJECT_ID, NICK_NAME_WITH_SURROUNDING_SPACES, MembershipRole.GAME_MASTER);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isEqualTo(NICK_NAME_WITH_SURROUNDING_SPACES);
    }

    @Test
    void shouldAssignUserIdAndProjectId_whenMembershipIsCreated() {
        sut.createMembership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        Membership savedMembership = membershipCaptor.getValue();
        assertThat(savedMembership.getUserId()).isEqualTo(USER_ID);
        assertThat(savedMembership.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(savedMembership.getNickName()).isEqualTo(NICK_NAME);
        assertThat(savedMembership.getMembershipRole()).isEqualTo(MembershipRole.GAME_MASTER);
    }

    //findMembershipOrThrow
    @Test
    void shouldReturnMembership_whenUserIsMember() {
        Membership membership = new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.PLAYER);
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(membership));

        Membership result = sut.findMembershipOrThrow(USER_ID, PROJECT_ID);

        assertThat(result).isSameAs(membership);
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMember() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    //requireGameMaster
    @Test
    void shouldNotThrow_whenMembershipIsGameMaster() {
        Membership membership = new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER);

        assertThatCode(() -> sut.requireGameMaster(membership)).doesNotThrowAnyException();
    }

    @Test
    void shouldThrowAccessDenied_whenMembershipIsPlayer() {
        Membership membership = new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.PLAYER);

        assertThatThrownBy(() -> sut.requireGameMaster(membership))
                .isInstanceOf(ProjectAccessDeniedException.class);
    }

    //getMembershipsForProject
    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnMembershipList() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getMembershipsForProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(membershipRepositoryMock, never()).findByProjectId(any());
    }

    @Test
    void shouldSortGameMasterFirstAndPlayersByDisplayName_whenMembershipsAreListed() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByProjectId(PROJECT_ID))
                .thenReturn(List.of(bertMembership, zoraMembership, antonMembership, aerniMembership));
        when(userRepositoryMock.findAllById(any())).thenReturn(List.of(anton, aerni, zora, bert));

        List<MembershipSummary> result = sut.getMembershipsForProject(USER_ID, PROJECT_ID);

        assertThat(result).extracting(MembershipSummary::userName).containsExactly(ZORA, AERNI, BERT, ANTON);
    }

    @Test
    void shouldTakeUserNameFromUserAndNickNameFromMembership_whenMembershipsAreListed() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByProjectId(PROJECT_ID))
                .thenReturn(List.of(bertMembership, zoraMembership, antonMembership, aerniMembership));
        when(userRepositoryMock.findAllById(any())).thenReturn(List.of(anton, aerni, zora, bert));

        List<MembershipSummary> result = sut.getMembershipsForProject(USER_ID, PROJECT_ID);

        assertThat(result)
                .extracting(MembershipSummary::userName, MembershipSummary::nickName)
                .containsExactlyInAnyOrder(
                        tuple(ZORA, null),
                        tuple(BERT, null),
                        tuple(ANTON, XAVER),
                        tuple(AERNI, null));
    }

    @Test
    void shouldMarkOnlyOwnMembershipAsCurrentUser_whenMembershipsAreListed() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(BERT_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));
        when(membershipRepositoryMock.findByProjectId(PROJECT_ID))
                .thenReturn(List.of(bertMembership, zoraMembership, antonMembership, aerniMembership));
        when(userRepositoryMock.findAllById(any())).thenReturn(List.of(anton, aerni, zora, bert));

        List<MembershipSummary> result = sut.getMembershipsForProject(BERT_ID, PROJECT_ID);

        assertThat(result)
                .extracting(MembershipSummary::userName, MembershipSummary::isCurrentUser)
                .containsExactlyInAnyOrder(
                        tuple(ZORA, false),
                        tuple(BERT, true),
                        tuple(ANTON, false),
                        tuple(AERNI, false));
    }

    @Test
    void shouldLoadAllUsersInOneQuery_whenMembershipsAreListed() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByProjectId(PROJECT_ID))
                .thenReturn(List.of(bertMembership, zoraMembership, antonMembership, aerniMembership));
        when(userRepositoryMock.findAllById(any())).thenReturn(List.of(anton, aerni, zora, bert));

        sut.getMembershipsForProject(USER_ID, PROJECT_ID);

        verify(userRepositoryMock, times(1)).findAllById(any());
        verify(userRepositoryMock, never()).findById(any());
    }

    //updateMemberNickName
    @Test
    void shouldUpdateNickName_whenGameMasterChangesMemberNickName() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));
        when(userRepositoryMock.findById(BERT_ID)).thenReturn(Optional.of(bert));
        when(membershipRepositoryMock.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        MembershipSummary result = sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isEqualTo(NICK_NAME);
        assertThat(result.nickName()).isEqualTo(NICK_NAME);
        assertThat(result.userName()).isEqualTo(BERT);
        assertThat(result.isCurrentUser()).isFalse();
    }

    @Test
    void shouldStoreNullNickName_whenMemberNickNameIsBlank() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(antonMembership));
        when(userRepositoryMock.findById(ANTON_ID)).thenReturn(Optional.of(anton));
        when(membershipRepositoryMock.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, BLANK_NICK_NAME);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isNull();
    }

    @Test
    void shouldMarkAsCurrentUser_whenGameMasterChangesOwnNickName() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(userRepositoryMock.findById(USER_ID)).thenReturn(Optional.of(zora));
        when(membershipRepositoryMock.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        MembershipSummary result = sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME);

        assertThat(result.isCurrentUser()).isTrue();
    }

    @Test
    void shouldThrowProjectNotFound_whenCallerIsNotMemberOnNickNameUpdate() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(membershipRepositoryMock, never()).findByIdAndProjectId(any(), any());
        verify(membershipRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenCallerIsPlayerOnNickNameUpdate() {
        Membership callerAsPlayer = new Membership(USER_ID, PROJECT_ID, null, MembershipRole.PLAYER);
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(callerAsPlayer));

        assertThatThrownBy(() -> sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(membershipRepositoryMock, never()).findByIdAndProjectId(any(), any());
        verify(membershipRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowMembershipNotFound_whenMembershipIsNotInProjectOnNickNameUpdate() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME))
                .isInstanceOf(MembershipNotFoundException.class);

        verify(membershipRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowUserNotFound_whenUserOfMembershipIsMissing() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));
        when(userRepositoryMock.findById(BERT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateMemberNickName(USER_ID, PROJECT_ID, MEMBERSHIP_ID, NICK_NAME))
                .isInstanceOf(UserNotFoundException.class);

        verify(membershipRepositoryMock, never()).save(any());
    }

    //updateOwnNickName
    @Test
    void shouldUpdateOwnNickName_whenMemberChangesNickName() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(BERT_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));
        when(userRepositoryMock.findById(BERT_ID)).thenReturn(Optional.of(bert));
        when(membershipRepositoryMock.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        MembershipSummary result = sut.updateOwnNickName(BERT_ID, PROJECT_ID, NICK_NAME);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isEqualTo(NICK_NAME);
        assertThat(result.nickName()).isEqualTo(NICK_NAME);
        assertThat(result.userName()).isEqualTo(BERT);
        assertThat(result.isCurrentUser()).isTrue();
    }

    @Test
    void shouldStoreNullNickName_whenOwnNickNameIsBlank() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(ANTON_ID, PROJECT_ID)).thenReturn(Optional.of(antonMembership));
        when(userRepositoryMock.findById(ANTON_ID)).thenReturn(Optional.of(anton));
        when(membershipRepositoryMock.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        sut.updateOwnNickName(ANTON_ID, PROJECT_ID, BLANK_NICK_NAME);

        verify(membershipRepositoryMock).save(membershipCaptor.capture());
        assertThat(membershipCaptor.getValue().getNickName()).isNull();
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnOwnNickNameUpdate() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateOwnNickName(USER_ID, PROJECT_ID, NICK_NAME))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(membershipRepositoryMock, never()).save(any());
    }

    //removeMembership
    @Test
    void shouldDeleteMembership_whenGameMasterRemovesPlayer() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));

        sut.removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);

        verify(membershipRepositoryMock).delete(bertMembership);
    }

    @Test
    void shouldThrowProjectNotFound_whenCallerIsNotMemberOnRemove() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(membershipRepositoryMock, never()).findByIdAndProjectId(any(), any());
        verify(membershipRepositoryMock, never()).delete(any());
    }

    @Test
    void shouldThrowAccessDenied_whenCallerIsPlayerOnRemove() {
        Membership callerAsPlayer = new Membership(USER_ID, PROJECT_ID, null, MembershipRole.PLAYER);
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(callerAsPlayer));

        assertThatThrownBy(() -> sut.removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(membershipRepositoryMock, never()).findByIdAndProjectId(any(), any());
        verify(membershipRepositoryMock, never()).delete(any());
    }

    @Test
    void shouldThrowMembershipNotFound_whenMembershipIsNotInProject() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID))
                .isInstanceOf(MembershipNotFoundException.class);

        verify(membershipRepositoryMock, never()).delete(any());
    }

    @Test
    void shouldThrowGameMasterMembership_whenTargetIsGameMaster() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));
        when(membershipRepositoryMock.findByIdAndProjectId(MEMBERSHIP_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));

        assertThatThrownBy(() -> sut.removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID))
                .isInstanceOf(GameMasterMembershipException.class);

        verify(membershipRepositoryMock, never()).delete(any());
    }

    //leaveProject
    @Test
    void shouldDeleteMembership_whenPlayerLeavesProject() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(BERT_ID, PROJECT_ID)).thenReturn(Optional.of(bertMembership));

        sut.leaveProject(BERT_ID, PROJECT_ID);

        verify(membershipRepositoryMock).delete(bertMembership);
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnLeave() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.leaveProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(membershipRepositoryMock, never()).delete(any());
    }

    @Test
    void shouldThrowGameMasterMembership_whenGameMasterLeaves() {
        when(membershipRepositoryMock.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(zoraMembership));

        assertThatThrownBy(() -> sut.leaveProject(USER_ID, PROJECT_ID))
                .isInstanceOf(GameMasterMembershipException.class);

        verify(membershipRepositoryMock, never()).delete(any());
    }

    private User userWithId(Long id, String userName) {
        User user = new User(userName.toLowerCase() + "@example.com","hash", userName);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
