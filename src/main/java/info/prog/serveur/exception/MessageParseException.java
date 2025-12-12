package info.prog.serveur.exception;

/**
 * Exception pour les erreurs de parsing de message
 */
public class MessageParseException extends Exception {
    public MessageParseException(String message) {
        super(message);
    }

    public MessageParseException(String message, Throwable cause) {
        super(message, cause);
    }
}