package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.common.GlobalExceptionHandler;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.common.GameMasterMembershipException;
import at.handoutmanager.backend.common.MembershipNotFoundException;
import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.List;
import static org.hamcrest.Matchers.nullValue;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@WebMvcTest(MembershipController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class,
        JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class})
class MembershipControllerTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final Long MEMBERSHIP_ID = 3L;
    private static final Long GAME_MASTER_MEMBERSHIP_ID = 10L;
    private static final Long PLAYER_MEMBERSHIP_ID = 11L;
    private static final String GAME_MASTER_NAME = "Zora";
    private static final String GAME_MASTER_NICK_NAME = "Madam Eva";
    private static final String PLAYER_NAME = "Bert";
    private static final String MEMBERSHIPS_URL = "/api/projects/" + PROJECT_ID + "/memberships";

    private static final MembershipSummary GAME_MASTER_SUMMARY = new MembershipSummary(
            GAME_MASTER_MEMBERSHIP_ID, GAME_MASTER_NAME, GAME_MASTER_NICK_NAME, MembershipRole.GAME_MASTER, true);
    private static final MembershipSummary PLAYER_SUMMARY = new MembershipSummary(
            PLAYER_MEMBERSHIP_ID, PLAYER_NAME, null, MembershipRole.PLAYER, false);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private JwtProperties jwtProperties;

    @MockitoBean
    private CorsProperties corsProperties;

    @MockitoBean
    private MembershipService membershipServiceMock;

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(USER_ID, null, List.of());
    }

    //getMemberships
    @Test
    void shouldReturnMembershipsWithFieldsOnTheWire_whenUserIsMember() throws Exception {
        when(membershipServiceMock.getMembershipsForProject(USER_ID, PROJECT_ID))
                .thenReturn(List.of(GAME_MASTER_SUMMARY, PLAYER_SUMMARY));

        mockMvc.perform(get(MEMBERSHIPS_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(GAME_MASTER_MEMBERSHIP_ID))
                .andExpect(jsonPath("$[0].userName").value(GAME_MASTER_NAME))
                .andExpect(jsonPath("$[0].nickName").value(GAME_MASTER_NICK_NAME))
                .andExpect(jsonPath("$[0].membershipRole").value("GAME_MASTER"))
                .andExpect(jsonPath("$[0].isCurrentUser").value(true))
                .andExpect(jsonPath("$[1].id").value(PLAYER_MEMBERSHIP_ID))
                .andExpect(jsonPath("$[1].userName").value(PLAYER_NAME))
                .andExpect(jsonPath("$[1].nickName").value(nullValue()))
                .andExpect(jsonPath("$[1].membershipRole").value("PLAYER"))
                .andExpect(jsonPath("$[1].isCurrentUser").value(false));
    }

    @Test
    void shouldReturn404_whenUserIsNotMemberOnMembershipList() throws Exception {
        when(membershipServiceMock.getMembershipsForProject(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        mockMvc.perform(get(MEMBERSHIPS_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForMembershipList() throws Exception {
        mockMvc.perform(get(MEMBERSHIPS_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(membershipServiceMock);
    }

    //removeMembership
    @Test
    void shouldReturn204_whenMembershipIsRemoved() throws Exception {
        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isNoContent());

        verify(membershipServiceMock).removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);
    }

    @Test
    void shouldReturn404_whenProjectIsNotFoundOnRemove() throws Exception {
        doThrow(new ProjectNotFoundException("No membership found"))
                .when(membershipServiceMock).removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn403_whenCallerIsNotGameMasterOnRemove() throws Exception {
        doThrow(new ProjectAccessDeniedException("userId: 1, projectId: 2"))
                .when(membershipServiceMock).removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Access denied"));
    }

    @Test
    void shouldReturn404_whenMembershipIsNotFound() throws Exception {
        doThrow(new MembershipNotFoundException("membershipId: 3, projectId: 2"))
                .when(membershipServiceMock).removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Membership not found"));
    }

    @Test
    void shouldReturn409_whenTargetIsGameMaster() throws Exception {
        doThrow(new GameMasterMembershipException("userId: 1, projectId: 2"))
                .when(membershipServiceMock).removeMembership(USER_ID, PROJECT_ID, MEMBERSHIP_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Game master membership cannot be removed"));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForRemove() throws Exception {
        mockMvc.perform(delete("/api/projects/{projectId}/memberships/{membershipId}", PROJECT_ID, MEMBERSHIP_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(membershipServiceMock);
    }

    //leaveProject
    @Test
    void shouldReturn204_whenUserLeavesProject() throws Exception {
        mockMvc.perform(delete("/api/projects/{projectId}/memberships/me", PROJECT_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isNoContent());

        verify(membershipServiceMock).leaveProject(USER_ID, PROJECT_ID);
    }

    @Test
    void shouldReturn404_whenProjectIsNotFoundOnLeave() throws Exception {
        doThrow(new ProjectNotFoundException("No membership found"))
                .when(membershipServiceMock).leaveProject(USER_ID, PROJECT_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/me", PROJECT_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn409_whenGameMasterLeaves() throws Exception {
        doThrow(new GameMasterMembershipException("userId: 1, projectId: 2"))
                .when(membershipServiceMock).leaveProject(USER_ID, PROJECT_ID);

        mockMvc.perform(delete("/api/projects/{projectId}/memberships/me", PROJECT_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Game master membership cannot be removed"));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForLeave() throws Exception {
        mockMvc.perform(delete("/api/projects/{projectId}/memberships/me", PROJECT_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(membershipServiceMock);
    }
}
