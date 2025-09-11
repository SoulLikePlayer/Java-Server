package info.prog.client;

/**
 * Interface pour les gestionnaires de clients
 * Définit les méthodes à implémenter pour gérer les communications avec les clients
 */
public interface ClientHandler {
    /**
     * Méthode appelée lorsqu'un nouveau client se connecte
     * @param client La connexion client
     */
    void onClientConnected(ClientConnection client);

    /**
     * Méthode appelée lorsqu'un client envoie un message
     * @param client La connexion client
     * @param message Le message reçu
     */
    void onMessageReceived(ClientConnection client, String message);

    /**
     * Méthode appelée lorsqu'un client se déconnecte
     * @param client La connexion client
     * @param reason La raison de la déconnexion
     */
    void onClientDisconnected(ClientConnection client, String reason);

    /**
     * Méthode appelée lorsqu'une erreur survient avec un client
     * @param client La connexion client
     * @param exception L'exception survenue
     */
    void onError(ClientConnection client, Exception exception);

    /**
     * Méthode pour envoyer un message à un client
     * @param client La connexion client
     * @param message Le message à envoyer
     * @return true si l'envoi a réussi, false sinon
     */
    default boolean sendMessage(ClientConnection client, String message){
        return false;
    }

    /**
     * Méthode pour déconnecter un client
     * @param client La connexion client
     * @param reason La raison de la déconnexion
     */
    default void disconnectClient(ClientConnection client, String reason){};
}