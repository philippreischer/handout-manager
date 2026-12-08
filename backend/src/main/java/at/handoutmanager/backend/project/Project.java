package at.handoutmanager.backend.project;

import at.handoutmanager.backend.common.Auditable;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "project")

public class Project extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "game_system", length = 255)
    private String gameSystem;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "invite_token", length = 43)
    private String inviteToken;

    @Column(name = "invite_token_expires_at")
    private Instant inviteTokenExpiresAt;

    protected Project(){}

    public Project(String name, String gameSystem, String description) {
        this.name = name;
        this.gameSystem = gameSystem;
        this.description = description;
    }

    public void renewInviteToken(String inviteToken, Instant expiresAt){
        this.inviteToken = inviteToken;
        this.inviteTokenExpiresAt = expiresAt;
    }

    public boolean hasActiveInviteToken(Instant now){
       return inviteToken != null && now.isBefore(this.inviteTokenExpiresAt);
    }

    public void clearInviteToken(){
        this.inviteToken = null;
        this.inviteTokenExpiresAt = null;
    }

    public Long getId() {
        return id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getGameSystem() {
        return gameSystem;
    }

    public void setGameSystem(String gameSystem) {
        this.gameSystem = gameSystem;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getInviteToken() {
        return inviteToken;
    }

    public Instant getInviteTokenExpiresAt() {
        return inviteTokenExpiresAt;
    }
}
