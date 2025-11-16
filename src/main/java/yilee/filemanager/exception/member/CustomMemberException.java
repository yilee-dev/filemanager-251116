package yilee.filemanager.exception.member;

public class CustomMemberException extends RuntimeException {
    public CustomMemberException(String message) {
        super(message);
    }

    public CustomMemberException(String message, Throwable cause) {
        super(message, cause);
    }
}
