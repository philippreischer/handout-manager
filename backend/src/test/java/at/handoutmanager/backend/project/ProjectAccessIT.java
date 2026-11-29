package at.handoutmanager.backend.project;

import at.handoutmanager.backend.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectAccessIT extends AbstractIntegrationTest {

    private static final String GAME_MASTER_EMAIL = "gm@mustermann.com";
    private static final String OTHER_EMAIL = "other@mustermann.com";
    private static final String PROJECT_NAME = "Curse of Strahd";
    private static final String NEW_PROJECT_NAME = "House of Lament";

    // Status, title and detail only. ProblemDetail also carries "instance", the requested
    // path, which necessarily differs and only echoes what the client sent.
    record ProblemResponse(int status, String title, String detail) {}

    @Test
    void shouldAnswerForeignAndUnknownProjectsIdentically() {
        String gameMasterToken = registerAndLogin(GAME_MASTER_EMAIL, "Max");
        String strangerToken = registerAndLogin(OTHER_EMAIL, "Moritz");
        Long projectId = createProject(gameMasterToken, PROJECT_NAME);
        Long unknownId = projectId + 1000;

        ResponseEntity<ProblemResponse> foreign = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.GET, new HttpEntity<>(bearer(strangerToken)), ProblemResponse.class);
        ResponseEntity<ProblemResponse> unknown = restTemplate.exchange("/api/projects/" + unknownId,
                HttpMethod.GET, new HttpEntity<>(bearer(strangerToken)), ProblemResponse.class);

        assertThat(foreign.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(foreign.getBody()).isEqualTo(unknown.getBody());

        // Not a member, so 404 even for an action that needs the game master role:
        // a 403 here would confirm that the project exists.
        ResponseEntity<String> rename = restTemplate.exchange("/api/projects/" + projectId + "/name",
                HttpMethod.PATCH, new HttpEntity<>(Map.of("name", NEW_PROJECT_NAME), bearer(strangerToken)),
                String.class);

        assertThat(rename.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldLetAPlayerReadButNotChangeTheProject() {
        String gameMasterToken = registerAndLogin(GAME_MASTER_EMAIL, "Max");
        String playerToken = registerAndLogin(OTHER_EMAIL, "Moritz");
        Long projectId = createProject(gameMasterToken, PROJECT_NAME);

        // There is no invitation yet (MVP step 3), so the membership is written directly.
        jdbcTemplate.update(
                "INSERT INTO membership (user_id, project_id, membership_role) VALUES (?, ?, 'PLAYER')",
                userIdOf(OTHER_EMAIL), projectId);

        ResponseEntity<ProjectResponse[]> overview = restTemplate.exchange("/api/projects",
                HttpMethod.GET, new HttpEntity<>(bearer(playerToken)), ProjectResponse[].class);
        ResponseEntity<ProjectResponse> detail = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.GET, new HttpEntity<>(bearer(playerToken)), ProjectResponse.class);

        assertThat(overview.getBody()).extracting(ProjectResponse::membershipRole).containsExactly("PLAYER");
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(detail.getBody().membershipRole()).isEqualTo("PLAYER");

        ResponseEntity<String> rename = restTemplate.exchange("/api/projects/" + projectId + "/name",
                HttpMethod.PATCH, new HttpEntity<>(Map.of("name", NEW_PROJECT_NAME), bearer(playerToken)),
                String.class);
        ResponseEntity<String> delete = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.DELETE, new HttpEntity<>(bearer(playerToken)), String.class);

        assertThat(rename.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // A 403 that still changed something would be the worst outcome: check the stored state.
        String storedName = jdbcTemplate.queryForObject("SELECT name FROM project WHERE id = ?",
                String.class, projectId);

        assertThat(storedName).isEqualTo(PROJECT_NAME);
    }
}
