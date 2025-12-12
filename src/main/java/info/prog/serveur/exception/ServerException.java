package info.prog.serveur.exception;

/**
 * Exception pour les erreurs du serveur
 */
public class ServerException extends Exception {
    public ServerException(String message) {
        super(message);
    }

    public ServerException(String message, Throwable cause) {
        super(message, cause);
    }
}