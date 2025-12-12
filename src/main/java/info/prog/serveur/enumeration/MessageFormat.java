package info.prog.serveur.enumeration;

/**
 * Enumération des formats de message supportés par le serveur
 */
public enum MessageFormat {
    JSON("JavaScript Object Notation", "application/json", "Format léger d'échange de données"),
    XML("eXtensible Markup Language", "application/xml", "Format de balisage extensible"),
    PLAIN_TEXT("Plain Text", "text/plain", "Texte simple sans formatage"),
    BINARY("Binary Data", "application/octet-stream", "Données binaires brutes"),
    PROTOBUF("Protocol Buffers", "application/x-protobuf", "Format de sérialisation structuré de Google");

    private final String fullName;
    private final String mimeType;
    private final String description;

    MessageFormat(String fullName, String mimeType, String description) {
        this.fullName = fullName;
        this.mimeType = mimeType;
        this.description = description;
    }

    public String getFullName() {
        return fullName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Vérifie si le format nécessite un parsing spécial
     */
    public boolean isStructured() {
        return this == JSON || this == XML || this == PROTOBUF;
    }

    /**
     * Vérifie si le format est textuel
     */
    public boolean isTextual() {
        return this == JSON || this == XML || this == PLAIN_TEXT;
    }

    @Override
    public String toString() {
        return name() + " (" + fullName + ")";
    }
}