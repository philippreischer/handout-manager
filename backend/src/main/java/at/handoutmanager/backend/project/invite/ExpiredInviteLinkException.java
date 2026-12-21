package at.handoutmanager.backend.project.invite;

public class ExpiredInviteLinkException extends RuntimeException {
    public ExpiredInviteLinkException(String message) {
        super(message);
    }
}
