package at.handoutmanager.backend.common;

import at.handoutmanager.backend.auth.InvalidCredentialsException;
import at.handoutmanager.backend.auth.InvalidPasswordResetTokenException;
import at.handoutmanager.backend.membership.GameMasterMembershipException;
import at.handoutmanager.backend.membership.MembershipNotFoundException;
import at.handoutmanager.backend.project.invite.ExpiredInviteLinkException;
import at.handoutmanager.backend.project.invite.InvalidInviteLinkException;
import at.handoutmanager.backend.security.InvalidRefreshTokenException;
import at.handoutmanager.backend.user.EmailAlreadyExistsException;
import at.handoutmanager.backend.user.PasswordMismatchException;
import at.handoutmanager.backend.user.UserNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ProblemDetail handleEmailAlreadyExists(EmailAlreadyExistsException ex) {
        log.warn("Registration rejected: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Registration failed.");
        problem.setTitle("Registration failed");
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        log.warn("Validation failed: {}", ex.getMessage());

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request validation failed.");
        problem.setTitle("Validation failed");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Login failed.");
        problem.setTitle("Login failed");
        return problem;
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException ex) {
        log.warn("Refresh failed: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Refresh failed.");
        problem.setTitle("Refresh failed");
        return problem;
    }

    @ExceptionHandler(MissingRequestCookieException.class)
    public ProblemDetail handleMissingRequestCookie(MissingRequestCookieException ex) {
        log.warn("Refresh failed: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Refresh failed.");
        problem.setTitle("Refresh failed");
        return problem;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail handleNoResourceFound(NoResourceFoundException ex) {
        log.debug("No handler for {}", ex.getResourcePath());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "The requested resource does not exist.");
        problem.setTitle("Not found");
        return problem;
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        log.warn("User lookup failed: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "User not found.");
        problem.setTitle("Not found");
        return problem;
    }

    @ExceptionHandler(PasswordMismatchException.class)
    public ProblemDetail handlePasswordMismatch(PasswordMismatchException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                "Current password is incorrect.");
        problem.setTitle("Forbidden");
        return problem;
    }

    @ExceptionHandler(InvalidPasswordResetTokenException.class)
    public ProblemDetail handleInvalidPasswordResetToken(InvalidPasswordResetTokenException e) {
        log.warn("Invalid password reset token: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Invalid reset link");
        problem.setDetail("This link is no longer valid. Request a new one.");
        return problem;
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    public ProblemDetail handleProjectNotFound(ProjectNotFoundException e){
        log.warn("Project not found: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Project not found");
        return problem;
    }

    @ExceptionHandler(ProjectAccessDeniedException.class)
    public ProblemDetail handleProjectAccessDenied(ProjectAccessDeniedException e){
        log.warn("Access denied: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problem.setTitle("Access denied");
        return problem;
    }

    @ExceptionHandler(InvalidInviteLinkException.class)
    public ProblemDetail handleInvalidInviteLink(InvalidInviteLinkException e){
        log.warn("Invite link not valid: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Invite link not valid");
        return problem;
    }

    @ExceptionHandler(ExpiredInviteLinkException.class)
    public ProblemDetail handleExpiredInviteLink(ExpiredInviteLinkException e){
        log.warn("Invite link expired: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.GONE);
        problem.setTitle("Invite link expired");
        return problem;
    }

    @ExceptionHandler(MembershipNotFoundException.class)
    public ProblemDetail handleMembershipNotFound(MembershipNotFoundException e){
        log.warn("Membership not found: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Membership not found");
        return problem;
    }

    @ExceptionHandler(GameMasterMembershipException.class)
    public ProblemDetail handleGameMasterMembership(GameMasterMembershipException e){
        log.warn("Game master membership conflict: {}", e.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Game master membership cannot be removed");
        return problem;
    }
}
