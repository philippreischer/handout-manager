package at.handoutmanager.backend.project.invite;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "handout-manager.invite-link")
public class InviteLinkProperties {

    private Duration ttl = Duration.ofDays(7);

    public Duration getTtl() {
        return ttl;
    }

    public void setTtl(Duration ttl) {
        this.ttl = ttl;
    }
}
