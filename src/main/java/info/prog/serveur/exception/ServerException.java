package info.prog.serveur;

/**
 * Exception personnalisée pour les erreurs du serveur
 */
public class ServerException extends Exception {
    public ServerException(String message) {
        super(message);
    }

    public ServerException(String message, Throwable cause) {
        super(message, cause);
    }
}