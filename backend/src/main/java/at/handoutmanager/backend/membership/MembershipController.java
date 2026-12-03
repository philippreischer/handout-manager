package at.handoutmanager.backend.membership;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
