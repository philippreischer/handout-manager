package at.handoutmanager.backend.project.invite;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class InviteLinkController {

    private final InviteLinkService inviteLinkService;

    public InviteLinkController(InviteLinkService inviteLinkService) {
        this.inviteLinkService = inviteLinkService;
    }

    @PostMapping("/projects/{projectId}/invite-link")
    public ResponseEntity<InviteLinkResponseDTO> createInviteLink(@AuthenticationPrincipal Long userId,
                                                                  @PathVariable Long projectId){
        InviteLinkSummary link = inviteLinkService.createInviteLink(userId, projectId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(InviteLinkResponseDTO.from(link));
    }
}
