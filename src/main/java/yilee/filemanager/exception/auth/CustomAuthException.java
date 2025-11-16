package yilee.filemanager.exception.auth;

public class CustomAuthException extends RuntimeException {
    public CustomAuthException(String message) {
        super(message);
    }

    public CustomAuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
