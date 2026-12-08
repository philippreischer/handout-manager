package at.handoutmanager.backend.project;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectTest {

    private static final String PROJECT_NAME = "Curse of Strahd";
    private static final String INVITE_TOKEN = "invite-token";
    private static final Instant NOW = Instant.parse("2026-06-01T12:00:00Z");

    private Project sut;

    @BeforeEach
    void setUp() {
        sut = new Project(PROJECT_NAME, null, null);
    }

    //hasActiveInviteToken
    @Test
    void shouldNotBeActive_whenNoInviteTokenIsSet() {
        assertThat(sut.hasActiveInviteToken(NOW)).isFalse();
    }

    @Test
    void shouldBeActive_whenInviteTokenIsNotExpired() {
        sut.renewInviteToken(INVITE_TOKEN, NOW.plusSeconds(1));

        assertThat(sut.hasActiveInviteToken(NOW)).isTrue();
    }

    @Test
    void shouldNotBeActive_whenInviteTokenIsExpired() {
        sut.renewInviteToken(INVITE_TOKEN, NOW.minusSeconds(1));

        assertThat(sut.hasActiveInviteToken(NOW)).isFalse();
    }

    @Test
    void shouldNotBeActive_whenInviteTokenExpiresExactlyNow() {
        // isBefore is strict: at the moment of expiry the link is already gone. The
        // preview endpoint uses the same method, so both sides agree on that second.
        sut.renewInviteToken(INVITE_TOKEN, NOW);

        assertThat(sut.hasActiveInviteToken(NOW)).isFalse();
    }

    @Test
    void shouldNotBeActive_whenInviteTokenWasCleared() {
        sut.renewInviteToken(INVITE_TOKEN, NOW.plusSeconds(1));
        sut.clearInviteToken();

        assertThat(sut.hasActiveInviteToken(NOW)).isFalse();
    }
}
