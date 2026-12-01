package exception;

public class DocuRadarException extends Exception {
    private static final long serialVersionUID = 1L;
    public DocuRadarException(String message) { super(message); }
    public DocuRadarException(String message, Throwable cause) { super(message, cause); }
}
