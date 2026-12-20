package at.handoutmanager.backend.membership;

import at.handoutmanager.backend.project.ProjectResponseDTO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping("/{projectId}/memberships")
    public ResponseEntity<List<MembershipResponseDTO>> getMemberships(@AuthenticationPrincipal Long userId,
                                                                      @PathVariable Long projectId){
        List<MembershipResponseDTO> memberships = membershipService.getMembershipsForProject(userId, projectId).stream()
                .map(MembershipResponseDTO::from)
                .toList();
        return ResponseEntity.ok(memberships);
    }

    @PatchMapping("/{projectId}/memberships/{membershipId}/nickname")
    public ResponseEntity<MembershipResponseDTO> updateMemberNickName(@AuthenticationPrincipal Long userId,
                                                                      @PathVariable Long projectId,
                                                                      @PathVariable Long membershipId,
                                                                      @Valid @RequestBody MembershipNickNameRequestDTO request){
        MembershipSummary summary = membershipService.updateMemberNickName(userId, projectId, membershipId, request.nickName());
        return ResponseEntity.ok(MembershipResponseDTO.from(summary));
    }

    @PatchMapping("/{projectId}/memberships/me/nickname")
    public ResponseEntity<MembershipResponseDTO> updateOwnNickName(@AuthenticationPrincipal Long userId,
                                                                      @PathVariable Long projectId,
                                                                      @Valid @RequestBody MembershipNickNameRequestDTO request){
        MembershipSummary summary = membershipService.updateOwnNickName(userId, projectId, request.nickName());
        return ResponseEntity.ok(MembershipResponseDTO.from(summary));
    }

    @DeleteMapping("/{projectId}/memberships/{membershipId}")
    public ResponseEntity<Void> removeMembership(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long projectId,
                                                 @PathVariable Long membershipId){
        membershipService.removeMembership(userId, projectId, membershipId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{projectId}/memberships/me")
    public ResponseEntity<Void> leaveProject(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long projectId){
        membershipService.leaveProject(userId, projectId);
        return ResponseEntity.noContent().build();
    }
}
