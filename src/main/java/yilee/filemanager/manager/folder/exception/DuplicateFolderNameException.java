package yilee.filemanager.manager.folder.exception;

public class DuplicateFolderNameException extends RuntimeException {
    public DuplicateFolderNameException() {
        super();
    }

    public DuplicateFolderNameException(String message) {
        super(message);
    }

    public DuplicateFolderNameException(String message, Throwable cause) {
        super(message, cause);
    }

    public DuplicateFolderNameException(Throwable cause) {
        super(cause);
    }

    protected DuplicateFolderNameException(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }
}
