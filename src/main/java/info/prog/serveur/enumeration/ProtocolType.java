package info.prog.serveur.enumeration;

/**
 * Enumération des types de protocole supportés par le serveur
 */
public enum ProtocolType {
    TCP("Transmission Control Protocol", "Fiabilité et ordre des paquets"),
    UDP("User Datagram Protocol", "Rapidité mais sans garantie de livraison"),
    HTTP("Hypertext Transfer Protocol", "Protocole web standard"),
    WEBSOCKET("WebSocket Protocol", "Communication full-duplex sur une seule connexion TCP");

    private final String fullName;
    private final String description;

    ProtocolType(String fullName, String description) {
        this.fullName = fullName;
        this.description = description;
    }

    public String getFullName() {
        return fullName;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name() + " (" + fullName + ")";
    }
}