package makanq.exception;

/**
 * Thrown by AIHelper when the AI service cannot be used: config.txt or the
 * API key is missing, there is no internet connection, the request times out,
 * or the reply cannot be read. The caller catches it, shows a fallback
 * message and the rest of the program keeps working.
 */
public class AIServiceException extends Exception {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
