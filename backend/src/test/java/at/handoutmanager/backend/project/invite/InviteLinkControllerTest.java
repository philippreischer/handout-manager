package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.common.GlobalExceptionHandler;
import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.membership.MembershipRole;
import at.handoutmanager.backend.project.ProjectSummary;
import at.handoutmanager.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(InviteLinkController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class,
        JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class})
class InviteLinkControllerTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final String TOKEN = "q3V8nT0kenFromTheServiceMock_0123456789abc";
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-13T17:00:00Z");
    private static final String INVITE_LINK_URL = "/api/projects/" + PROJECT_ID + "/invite-link";
    private static final String ACCESS_DENIED_TITLE = "Access denied";
    private static final String PROJECT_NAME = "Curse of Strahd";
    private static final String GAME_SYSTEM = "D&D 5e";
    private static final String NICK_NAME = "Van Richten";
    private static final String PREVIEW_URL = "/api/invite-links/" + TOKEN;
    private static final String JOIN_URL = PREVIEW_URL + "/memberships";
    private static final String JOIN_BODY = "{\"nickName\": \"" + NICK_NAME + "\"}";
    private static final ProjectSummary JOINED_PROJECT =
            new ProjectSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, null, MembershipRole.PLAYER);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InviteLinkService inviteLinkServiceMock;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private JwtProperties jwtProperties;

    @MockitoBean
    private CorsProperties corsProperties;


    //createInviteLink
    @Test
    void shouldReturn201WithTokenAndExpiry_whenGameMasterCreatesInviteLink() throws Exception {
        when(inviteLinkServiceMock.createInviteLink(USER_ID, PROJECT_ID))
                .thenReturn(new InviteLinkSummary(TOKEN, EXPIRES_AT));

        mockMvc.perform(post(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value(TOKEN))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-13T17:00:00Z"));
    }

    @Test
    void shouldReturn404_whenUserIsNotMemberOnInviteLinkCreation() throws Exception {
        when(inviteLinkServiceMock.createInviteLink(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        mockMvc.perform(post(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn403_whenUserIsNotGameMasterOnInviteLinkCreation() throws Exception {
        when(inviteLinkServiceMock.createInviteLink(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectAccessDeniedException("not game master"));

        mockMvc.perform(post(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isForbidden());
        // TODO: add the title assertion from the 403 test in ProjectControllerTest
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForInviteLinkCreation() throws Exception {
        mockMvc.perform(post(INVITE_LINK_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteLinkServiceMock);
    }

    //getInviteLink
    @Test
    void shouldReturnInviteLink_whenGameMasterRequestsIt() throws Exception {
        when(inviteLinkServiceMock.getInviteLink(USER_ID, PROJECT_ID))
                .thenReturn(new InviteLinkSummary(TOKEN, EXPIRES_AT));

        mockMvc.perform(get(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(TOKEN))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-13T17:00:00Z"));
    }

    @Test
    void shouldReturnNullFields_whenNoActiveInviteLinkExists() throws Exception {
        when(inviteLinkServiceMock.getInviteLink(USER_ID, PROJECT_ID))
                .thenReturn(new InviteLinkSummary(null, null));

        mockMvc.perform(get(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(nullValue()))
                .andExpect(jsonPath("$.expiresAt").value(nullValue()));
    }

    @Test
    void shouldReturn404_whenUserIsNotMemberOnInviteLinkRequest() throws Exception {
        when(inviteLinkServiceMock.getInviteLink(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectNotFoundException("no membership"));

        mockMvc.perform(get(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn403_whenUserIsNotGameMasterOnInviteLinkRequest() throws Exception {
        when(inviteLinkServiceMock.getInviteLink(USER_ID, PROJECT_ID))
                .thenThrow(new ProjectAccessDeniedException("not game master"));

        mockMvc.perform(get(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value(ACCESS_DENIED_TITLE));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForInviteLinkRequest() throws Exception {
        mockMvc.perform(get(INVITE_LINK_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteLinkServiceMock);
    }

    //deleteInviteLink
    @Test
    void shouldReturn204_whenGameMasterDeletesInviteLink() throws Exception {
        mockMvc.perform(delete(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNoContent());

        verify(inviteLinkServiceMock).deleteInviteLink(USER_ID, PROJECT_ID);
    }

    @Test
    void shouldReturn404_whenUserIsNotMemberOnInviteLinkDeletion() throws Exception {
        doThrow(new ProjectNotFoundException("no membership"))
                .when(inviteLinkServiceMock).deleteInviteLink(USER_ID, PROJECT_ID);

        mockMvc.perform(delete(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Project not found"));
    }

    @Test
    void shouldReturn403_whenUserIsNotGameMasterOnInviteLinkDeletion() throws Exception {
        doThrow(new ProjectAccessDeniedException("not game master"))
                .when(inviteLinkServiceMock).deleteInviteLink(USER_ID, PROJECT_ID);

        mockMvc.perform(delete(INVITE_LINK_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value(ACCESS_DENIED_TITLE));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForInviteLinkDeletion() throws Exception {
        mockMvc.perform(delete(INVITE_LINK_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteLinkServiceMock);
    }

    //getInvitePreview
    @Test
    void shouldReturnPreviewWithFieldsOnTheWire_whenInviteLinkIsActive() throws Exception {
        when(inviteLinkServiceMock.getInvitePreview(USER_ID, TOKEN))
                .thenReturn(new InvitePreviewSummary(PROJECT_ID, PROJECT_NAME, GAME_SYSTEM, false));

        mockMvc.perform(get(PREVIEW_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(PROJECT_ID))
                .andExpect(jsonPath("$.projectName").value(PROJECT_NAME))
                .andExpect(jsonPath("$.gameSystem").value(GAME_SYSTEM))
                .andExpect(jsonPath("$.isMember").value(false));
    }

    @Test
    void shouldReturn404_whenInviteLinkIsUnknownOnPreview() throws Exception {
        when(inviteLinkServiceMock.getInvitePreview(USER_ID, TOKEN))
                .thenThrow(new InvalidInviteLinkException("unknown token"));

        mockMvc.perform(get(PREVIEW_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Invite link not valid"));
    }

    @Test
    void shouldReturn410_whenInviteLinkIsExpiredOnPreview() throws Exception {
        when(inviteLinkServiceMock.getInvitePreview(USER_ID, TOKEN))
                .thenThrow(new ExpiredInviteLinkException("expired for project 2"));

        mockMvc.perform(get(PREVIEW_URL).with(authentication(authenticatedUser())))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.title").value("Invite link expired"));
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForPreview() throws Exception {
        mockMvc.perform(get(PREVIEW_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteLinkServiceMock);
    }

    //joinProject
    @Test
    void shouldReturn201_whenUserJoinsAsNewMember() throws Exception {
        when(inviteLinkServiceMock.joinProject(USER_ID, TOKEN, NICK_NAME))
                .thenReturn(new InviteLinkJoinResult(JOINED_PROJECT, true));

        mockMvc.perform(post(JOIN_URL).with(authentication(authenticatedUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOIN_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(PROJECT_ID))
                .andExpect(jsonPath("$.name").value(PROJECT_NAME))
                .andExpect(jsonPath("$.membershipRole").value("PLAYER"));
    }

    @Test
    void shouldReturn200_whenUserIsAlreadyMemberOnJoin() throws Exception {
        when(inviteLinkServiceMock.joinProject(USER_ID, TOKEN, NICK_NAME))
                .thenReturn(new InviteLinkJoinResult(JOINED_PROJECT, false));

        mockMvc.perform(post(JOIN_URL).with(authentication(authenticatedUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOIN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PROJECT_ID));
    }

    @Test
    void shouldReturn404_whenInviteLinkIsUnknownOnJoin() throws Exception {
        when(inviteLinkServiceMock.joinProject(USER_ID, TOKEN, NICK_NAME))
                .thenThrow(new InvalidInviteLinkException("unknown token"));

        mockMvc.perform(post(JOIN_URL).with(authentication(authenticatedUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOIN_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Invite link not valid"));
    }

    @Test
    void shouldReturn410_whenInviteLinkIsExpiredOnJoin() throws Exception {
        when(inviteLinkServiceMock.joinProject(USER_ID, TOKEN, NICK_NAME))
                .thenThrow(new ExpiredInviteLinkException("expired for project 2"));

        mockMvc.perform(post(JOIN_URL).with(authentication(authenticatedUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOIN_BODY))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.title").value("Invite link expired"));
    }

    @Test
    void shouldReturn400_whenNickNameIsTooLongOnJoin() throws Exception {
        String tooLongBody = "{\"nickName\": \"" + "a".repeat(256) + "\"}";

        mockMvc.perform(post(JOIN_URL).with(authentication(authenticatedUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooLongBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nickName").value("Nickname must not exceed 255 characters"));

        verifyNoInteractions(inviteLinkServiceMock);
    }

    @Test
    void shouldReturn401_whenNoTokenIsSentForJoin() throws Exception {
        mockMvc.perform(post(JOIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOIN_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteLinkServiceMock);
    }
    private UsernamePasswordAuthenticationToken authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(USER_ID, null, List.of());
    }
}
