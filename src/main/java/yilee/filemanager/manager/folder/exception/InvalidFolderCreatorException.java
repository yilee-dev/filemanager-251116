package yilee.filemanager.manager.folder.exception;

public class InvalidFolderCreatorException extends RuntimeException {
    public InvalidFolderCreatorException(String message) {
        super(message);
    }

    public InvalidFolderCreatorException(String message, Throwable cause) {
        super(message, cause);
    }
}
