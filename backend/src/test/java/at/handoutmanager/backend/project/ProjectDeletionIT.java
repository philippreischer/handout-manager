package at.handoutmanager.backend.project;

import at.handoutmanager.backend.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectDeletionIT extends AbstractIntegrationTest {

    private static final String GAME_MASTER_EMAIL = "gm@mustermann.com";
    private static final String PLAYER_EMAIL = "player@mustermann.com";
    private static final String PROJECT_NAME = "Curse of Strahd";

    @Test
    void shouldRemoveMembershipsButKeepUsers_whenProjectIsDeleted() {
        String gameMasterToken = registerAndLogin(GAME_MASTER_EMAIL, "Max");
        registerAndLogin(PLAYER_EMAIL, "Moritz");
        Long projectId = createProject(gameMasterToken, PROJECT_NAME);

        // There is no invitation yet (MVP step 3), so the membership is written directly.
        jdbcTemplate.update(
                "INSERT INTO membership (user_id, project_id, membership_role) VALUES (?, ?, 'PLAYER')",
                userIdOf(PLAYER_EMAIL), projectId);

        // Without this precondition, "zero afterwards" would also pass if the rows never existed.
        assertThat(countMembershipsOf(projectId)).isEqualTo(2);

        ResponseEntity<Void> delete = restTemplate.exchange("/api/projects/" + projectId,
                HttpMethod.DELETE, new HttpEntity<>(bearer(gameMasterToken)), Void.class);

        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        Integer remainingProjects = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM project WHERE id = ?", Integer.class, projectId);
        Integer remainingUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_account", Integer.class);

        assertThat(remainingProjects).isZero();
        assertThat(countMembershipsOf(projectId)).isZero();
        // The cascade runs from project to membership, never on to the users.
        assertThat(remainingUsers).isEqualTo(2);
    }

    private int countMembershipsOf(Long projectId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM membership WHERE project_id = ?", Integer.class, projectId);
    }
}
