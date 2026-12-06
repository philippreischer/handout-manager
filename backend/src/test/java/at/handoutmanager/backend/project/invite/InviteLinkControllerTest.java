package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.common.GlobalExceptionHandler;
import at.handoutmanager.backend.common.ProjectAccessDeniedException;
import at.handoutmanager.backend.common.ProjectNotFoundException;
import at.handoutmanager.backend.project.ProjectController;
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

@WebMvcTest(InviteLinkController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class,
        JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class})
class InviteLinkControllerTest {

    private static final Long USER_ID = 1L;
    private static final Long PROJECT_ID = 2L;
    private static final String TOKEN = "q3V8nT0kenFromTheServiceMock_0123456789abc";
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-13T17:00:00Z");
    private static final String INVITE_LINK_URL = "/api/projects/" + PROJECT_ID + "/invite-link";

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

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(USER_ID, null, List.of());
    }
}
