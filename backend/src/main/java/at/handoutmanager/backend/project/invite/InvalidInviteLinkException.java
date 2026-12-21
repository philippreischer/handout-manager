package at.handoutmanager.backend.project.invite;

public class InvalidInviteLinkException extends RuntimeException {
    public InvalidInviteLinkException(String message) {
        super(message);
    }
}
