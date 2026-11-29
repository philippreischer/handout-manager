package at.handoutmanager.backend.project;

import at.handoutmanager.backend.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectFlowIT extends AbstractIntegrationTest {

    private static final String EMAIL = "gm@mustermann.com";
    private static final String USER_NAME = "Max";
    private static final String PROJECT_NAME = "Curse of Strahd";
    private static final String NEW_PROJECT_NAME = "House of Lament";
    private static final String GAME_SYSTEM = "Dungeons & Dragons 5e";
    private static final String NEW_GAME_SYSTEM = "Call of Cthulhu 7e";
    private static final String DESCRIPTION = "A barony lost in fog.";
    private static final String NEW_DESCRIPTION = "Arkham, 1923.\n\nA professor has gone missing.\nHis last letter speaks of a book.";
    private static final String NICK_NAME = "Strahd von Zarovich";

    @Test
    void shouldRunTheWholeProjectLifecycle_forItsGameMaster() {
        String token = registerAndLogin(EMAIL, USER_NAME);

        // create
        ResponseEntity<ProjectResponse> created = restTemplate.postForEntity("/api/projects",
                new HttpEntity<>(Map.of("name", PROJECT_NAME, "gameSystem", GAME_SYSTEM,
                        "description", DESCRIPTION, "nickName", NICK_NAME), bearer(token)),
                ProjectResponse.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long projectId = created.getBody().id();
        assertThat(created.getBody())
                .isEqualTo(new ProjectResponse(projectId, PROJECT_NAME, GAME_SYSTEM, DESCRIPTION, "GAME_MASTER"));

        // overview
        ResponseEntity<ProjectResponse[]> overview = restTemplate.exchange("/api/projects",
                HttpMethod.GET, new HttpEntity<>(bearer(token)), ProjectResponse[].class);

        assertThat(overview.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(overview.getBody()).extracting(ProjectResponse::id).containsExactly(projectId);

        // rename
        ResponseEntity<ProjectResponse> renamed = restTemplate.exchange("/api/projects/" + projectId + "/name",
                HttpMethod.PATCH, new HttpEntity<>(Map.of("name", NEW_PROJECT_NAME), bearer(token)),
                ProjectResponse.class);

        assertThat(renamed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(renamed.getBody().name()).isEqualTo(NEW_PROJECT_NAME);

        // game system
        ResponseEntity<ProjectResponse> withGameSystem = restTemplate.exchange(
                "/api/projects/" + projectId + "/game-system", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("gameSystem", NEW_GAME_SYSTEM), bearer(token)), ProjectResponse.class);

        assertThat(withGameSystem.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(withGameSystem.getBody().gameSystem()).isEqualTo(NEW_GAME_SYSTEM);

        // description with paragraphs
        ResponseEntity<ProjectResponse> withDescription = restTemplate.exchange(
                "/api/projects/" + projectId + "/description", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("description", NEW_DESCRIPTION), bearer(token)), ProjectResponse.class);

        assertThat(withDescription.getStatusCode()).isEqualTo(HttpStatus.OK);

        // a fresh read proves what was stored, not only what the update echoed back
        ResponseEntity<ProjectResponse> detail = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.GET, new HttpEntity<>(bearer(token)), ProjectResponse.class);

        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(detail.getBody()).isEqualTo(new ProjectResponse(projectId, NEW_PROJECT_NAME,
                NEW_GAME_SYSTEM, NEW_DESCRIPTION, "GAME_MASTER"));

        // delete
        ResponseEntity<Void> deleted = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.DELETE, new HttpEntity<>(bearer(token)), Void.class);

        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> afterDelete = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.GET, new HttpEntity<>(bearer(token)), String.class);
        ResponseEntity<ProjectResponse[]> overviewAfterDelete = restTemplate.exchange("/api/projects",
                HttpMethod.GET, new HttpEntity<>(bearer(token)), ProjectResponse[].class);

        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(overviewAfterDelete.getBody()).isEmpty();
    }

    @Test
    void shouldStoreNullInTheDatabase_whenDetailsAreBlank() {
        String token = registerAndLogin(EMAIL, USER_NAME);

        ResponseEntity<ProjectResponse> created = restTemplate.postForEntity("/api/projects",
                new HttpEntity<>(Map.of("name", PROJECT_NAME, "gameSystem", "   ", "description", "  \n  "),
                        bearer(token)),
                ProjectResponse.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long projectId = created.getBody().id();

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT game_system, description FROM project WHERE id = ?", projectId);

        assertThat(row.get("game_system")).isNull();
        assertThat(row.get("description")).isNull();
    }
}
