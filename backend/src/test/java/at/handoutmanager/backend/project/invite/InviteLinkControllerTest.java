package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.common.GlobalExceptionHandler;
import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(USER_ID, null, List.of());
    }
}
