package at.handoutmanager.backend.project;

import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.membership.Membership;
import at.handoutmanager.backend.membership.MembershipRole;
import at.handoutmanager.backend.membership.MembershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final Long SECOND_PROJECT_ID = 3L;
    private static final String PROJECT_NAME = "Curse of Strahd";
    private static final String NEW_PROJECT_NAME = "House of Lament";
    private static final String SECOND_PROJECT_NAME = "Tomb of Annihilation";
    private static final String GAME_SYSTEM = "Dungeons & Dragons 5e";
    private static final String NEW_GAME_SYSTEM = "Call of Cthulhu 7e";
    private static final String BLANK_GAME_SYSTEM = "   ";
    private static final String DESCRIPTION = "A barony lost in fog.";
    private static final String BLANK_DESCRIPTION = "   ";
    private static final String NEW_DESCRIPTION = "Arkham, 1923. A professor has gone missing.";
    private static final String NICK_NAME = "Strahd von Zarovich";

    @Mock
    private ProjectRepository projectRepositoryMock;

    @Mock
    private MembershipService membershipServiceMock;

    @InjectMocks
    private ProjectService sut;

    @Captor
    private ArgumentCaptor<Project> projectCaptor;

    private Project savedProject;
    private Membership gameMasterMembership;
    private Membership playerMembership;

    @BeforeEach
    void setUp() {
        savedProject = new Project(PROJECT_NAME, GAME_SYSTEM, DESCRIPTION);
        ReflectionTestUtils.setField(savedProject, "id", PROJECT_ID);
        gameMasterMembership = new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER);
        playerMembership = new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.PLAYER);
    }

    //createProject
    @Test
    void shouldSaveProjectWithGivenName_whenProjectIsCreated() {
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.createProject(USER_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, NICK_NAME);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getName()).isEqualTo(PROJECT_NAME);
    }

    @Test
    void shouldSaveGameSystemAndDescription_whenProjectIsCreated() {
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.createProject(USER_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, NICK_NAME);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getGameSystem()).isEqualTo(GAME_SYSTEM);
        assertThat(projectCaptor.getValue().getDescription()).isEqualTo(DESCRIPTION);
    }

    @Test
    void shouldStoreNullGameSystemAndDescription_whenTheyAreBlank() {
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.createProject(USER_ID, PROJECT_NAME, BLANK_GAME_SYSTEM, BLANK_DESCRIPTION, NICK_NAME);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getGameSystem()).isNull();
        assertThat(projectCaptor.getValue().getDescription()).isNull();
    }

    @Test
    void shouldCreateGameMasterMembership_whenProjectIsCreated() {
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.createProject(USER_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, NICK_NAME);

        verify(membershipServiceMock).createMembership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER);
    }

    @Test
    void shouldReturnSummary_whenProjectIsCreated() {
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        ProjectSummary result = sut.createProject(USER_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, NICK_NAME);

        assertThat(result).isEqualTo(new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, MembershipRole.GAME_MASTER));
    }

    //getProjectsForUser
    @Test
    void shouldReturnSummariesWithNameFromProjectAndRoleFromMembership_whenUserHasProjects() {
        Project secondProject = projectWithId(SECOND_PROJECT_ID, SECOND_PROJECT_NAME, GAME_SYSTEM, DESCRIPTION);
        when(membershipServiceMock.getMembershipsByUserId(USER_ID)).thenReturn(List.of(
                new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER),
                new Membership(USER_ID, SECOND_PROJECT_ID, NICK_NAME, MembershipRole.PLAYER)));
        when(projectRepositoryMock.findAllById(List.of(PROJECT_ID, SECOND_PROJECT_ID)))
                .thenReturn(List.of(secondProject, savedProject));

        List<ProjectSummary> result = sut.getProjectsForUser(USER_ID);

        assertThat(result).containsExactly(
                new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, MembershipRole.GAME_MASTER),
                new ProjectSummary(SECOND_PROJECT_ID, SECOND_PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, MembershipRole.PLAYER));
    }

    @Test
    void shouldReturnEmptyList_whenUserHasNoMemberships() {
        List<ProjectSummary> result = sut.getProjectsForUser(USER_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void shouldLoadAllProjectsInOneQuery_whenUserHasSeveralProjects() {
        Project secondProject = projectWithId(SECOND_PROJECT_ID, SECOND_PROJECT_NAME, GAME_SYSTEM, DESCRIPTION);
        when(membershipServiceMock.getMembershipsByUserId(USER_ID)).thenReturn(List.of(
                new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER),
                new Membership(USER_ID, SECOND_PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER)));
        when(projectRepositoryMock.findAllById(List.of(PROJECT_ID, SECOND_PROJECT_ID)))
                .thenReturn(List.of(savedProject, secondProject));

        sut.getProjectsForUser(USER_ID);

        verify(projectRepositoryMock, times(1)).findAllById(any());
        verify(projectRepositoryMock, never()).findById(any());
    }

    //getProject
    @Test
    void shouldReturnSummaryWithRoleFromMembership_whenUserIsMember() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));

        ProjectSummary result = sut.getProject(USER_ID, PROJECT_ID);

        assertThat(result).isEqualTo(new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, MembershipRole.PLAYER));
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMember() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.getProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).findById(any());
    }

    @Test
    void shouldThrowProjectNotFound_whenProjectDoesNotExist() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    //renameProject
    @Test
    void shouldReturnSummaryWithNewName_whenUserIsOwner(){
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        ProjectSummary result = sut.renameProject(USER_ID, PROJECT_ID, NEW_PROJECT_NAME);

        assertThat(result).isEqualTo(new ProjectSummary(PROJECT_ID, NEW_PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, MembershipRole.GAME_MASTER));
        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getName()).isEqualTo(NEW_PROJECT_NAME);
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnRename(){
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.renameProject(USER_ID, PROJECT_ID, NEW_PROJECT_NAME))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMaster(){
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.renameProject(USER_ID, PROJECT_ID, NEW_PROJECT_NAME))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    //updateGameSystem
    @Test
    void shouldUpdateGameSystem_whenUserIsOwner() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        ProjectSummary result = sut.updateGameSystem(USER_ID, PROJECT_ID, NEW_GAME_SYSTEM);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getGameSystem()).isEqualTo(NEW_GAME_SYSTEM);
        assertThat(result).isEqualTo(new ProjectSummary(PROJECT_ID, PROJECT_NAME, NEW_GAME_SYSTEM, DESCRIPTION, MembershipRole.GAME_MASTER));
    }

    @Test
    void shouldStoreNullGameSystem_whenUpdateIsBlank() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.updateGameSystem(USER_ID, PROJECT_ID, BLANK_GAME_SYSTEM);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getGameSystem()).isNull();
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnGameSystemUpdate() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.updateGameSystem(USER_ID, PROJECT_ID, NEW_GAME_SYSTEM))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnGameSystemUpdate() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.updateGameSystem(USER_ID, PROJECT_ID, NEW_GAME_SYSTEM))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    //updateDescription
    @Test
    void shouldUpdateDescription_whenUserIsOwner() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        ProjectSummary result = sut.updateDescription(USER_ID, PROJECT_ID, NEW_DESCRIPTION);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getDescription()).isEqualTo(NEW_DESCRIPTION);
        assertThat(result).isEqualTo(new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, NEW_DESCRIPTION, MembershipRole.GAME_MASTER));
    }

    @Test
    void shouldStoreNullDescription_whenUpdateIsBlank() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));
        when(projectRepositoryMock.save(any(Project.class))).thenReturn(savedProject);

        sut.updateDescription(USER_ID, PROJECT_ID, BLANK_DESCRIPTION);

        verify(projectRepositoryMock).save(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getDescription()).isNull();
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnDescriptionUpdate() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.updateDescription(USER_ID, PROJECT_ID, NEW_DESCRIPTION))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnDescriptionUpdate() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.updateDescription(USER_ID, PROJECT_ID, NEW_DESCRIPTION))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).save(any());
    }

    //deleteProject
    @Test
    void shouldDeleteProject_whenUserIsOwner() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(gameMasterMembership);
        when(projectRepositoryMock.findById(PROJECT_ID)).thenReturn(Optional.of(savedProject));

        sut.deleteProject(USER_ID, PROJECT_ID);

        verify(projectRepositoryMock).delete(savedProject);
    }

    @Test
    void shouldThrowProjectNotFound_whenUserIsNotMemberOnDelete() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        assertThatThrownBy(() -> sut.deleteProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(projectRepositoryMock, never()).delete(any());
    }

    @Test
    void shouldThrowAccessDenied_whenUserIsNotGameMasterOnDelete() {
        when(membershipServiceMock.findMembershipOrThrow(USER_ID, PROJECT_ID)).thenReturn(playerMembership);
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(membershipServiceMock).requireGameMaster(playerMembership);

        assertThatThrownBy(() -> sut.deleteProject(USER_ID, PROJECT_ID))
                .isInstanceOf(ProjectAccessDeniedException.class);

        verify(projectRepositoryMock, never()).delete(any());
    }

    //deleteProjectsOwnedBy
    @Test
    void shouldDeleteOnlyGameMasterProjects_whenUserHasMixedRoles() {
        when(membershipServiceMock.getMembershipsByUserId(USER_ID)).thenReturn(List.of(
                new Membership(USER_ID, PROJECT_ID, NICK_NAME, MembershipRole.GAME_MASTER),
                new Membership(USER_ID, SECOND_PROJECT_ID, NICK_NAME, MembershipRole.PLAYER)));

        sut.deleteProjectsOwnedBy(USER_ID);

        verify(projectRepositoryMock).deleteAllByIdInBatch(List.of(PROJECT_ID));
    }

    private Project projectWithId(Long id, String name, String gameSystem, String description) {
        Project project = new Project(name, gameSystem, description);
        ReflectionTestUtils.setField(project, "id", id);
        return project;
    }
}
