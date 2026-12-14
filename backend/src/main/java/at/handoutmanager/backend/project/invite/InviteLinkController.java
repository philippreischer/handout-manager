package at.handoutmanager.backend.project.invite;

import at.handoutmanager.backend.project.ProjectResponseDTO;
import jakarta.validation.Valid;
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

    @GetMapping("/projects/{projectId}/invite-link")
    public ResponseEntity<InviteLinkResponseDTO> getInviteLink(@AuthenticationPrincipal Long userId,
                                                               @PathVariable Long projectId){
        InviteLinkSummary link = inviteLinkService.getInviteLink(userId, projectId);

        return ResponseEntity.ok(InviteLinkResponseDTO.from(link));
    }

    @DeleteMapping("/projects/{projectId}/invite-link")
    public ResponseEntity<Void> deleteInviteLink(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long projectId){
        inviteLinkService.deleteInviteLink(userId, projectId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/invite-links/{token}")
    public ResponseEntity<InvitePreviewResponseDTO> getInvitePreview(@AuthenticationPrincipal Long userId,
                                                                     @PathVariable String token){
        InvitePreviewSummary preview = inviteLinkService.getInvitePreview(userId, token);

        return ResponseEntity.ok(InvitePreviewResponseDTO.from(preview));
    }

    @PostMapping("/invite-links/{token}/memberships")
    public ResponseEntity<ProjectResponseDTO> joinProject(@AuthenticationPrincipal Long userId,
                                                          @PathVariable String token,
                                                          @Valid @RequestBody InviteLinkJoinRequestDTO request) {
        InviteLinkJoinResult result = inviteLinkService.joinProject(userId, token, request.nickName());

        HttpStatus status = result.isNewMembership() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ProjectResponseDTO.from(result.project()));
    }
}
