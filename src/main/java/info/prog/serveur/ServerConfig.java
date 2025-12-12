package info.prog.serveur;

import info.prog.serveur.enumeration.MessageFormat;
import info.prog.serveur.enumeration.ProtocolType;

/**
 * Classe de configuration pour le serveur factice
 * Permet de personnaliser tous les paramètres du serveur
 */
public class ServerConfig {
    private String hostname;
    private int port;
    private ProtocolType protocol;
    private MessageFormat messageFormat;
    private int maxConnections;
    private int timeout;
    private boolean verboseLogging;
    private String customHeader;

    /**
     *Constructeur avec paramètres par défaut
    */
    public ServerConfig() {
        this.hostname = "localhost";
        this.port = 8080;
        this.protocol = ProtocolType.TCP;
        this.messageFormat = MessageFormat.JSON;
        this.maxConnections = 10;
        this.timeout = 30000; // 30 secondes
        this.verboseLogging = false;
        this.customHeader = "";
    }

    /**
     * Constructeur avec paramètre personnalisé
     * @param hostname
     * @param port le port d'écoute du serveur
     * @param protocol le type de protocol employer
     * @param messageFormat le type de message (JSON, XML, etc...)
     * @param maxConnections le nombre de connection maximum autoriser
     * @param timeout
     * @param verboseLogging
     * @param customHeader
     */
    public ServerConfig(String hostname, int port, ProtocolType protocol,
                        MessageFormat messageFormat, int maxConnections,
                        int timeout, boolean verboseLogging, String customHeader) {
        this.hostname = hostname;
        this.port = port;
        this.protocol = protocol;
        this.messageFormat = messageFormat;
        this.maxConnections = maxConnections;
        this.timeout = timeout;
        this.verboseLogging = verboseLogging;
        this.customHeader = customHeader;
    }

    // Getters et Setters
    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public ProtocolType getProtocol() {
        return protocol;
    }

    public void setProtocol(ProtocolType protocol) {
        this.protocol = protocol;
    }

    public MessageFormat getMessageFormat() {
        return messageFormat;
    }

    public void setMessageFormat(MessageFormat messageFormat) {
        this.messageFormat = messageFormat;
    }

    public int getMaxConnections() {
        return maxConnections;
    }

    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public boolean isVerboseLogging() {
        return verboseLogging;
    }

    public void setVerboseLogging(boolean verboseLogging) {
        this.verboseLogging = verboseLogging;
    }

    public String getCustomHeader() {
        return customHeader;
    }

    public void setCustomHeader(String customHeader) {
        this.customHeader = customHeader;
    }

    @Override
    public String toString() {
        return "ServerConfig{" +
                "hostname='" + hostname + '\'' +
                ", port=" + port +
                ", protocol=" + protocol +
                ", messageFormat=" + messageFormat +
                ", maxConnections=" + maxConnections +
                ", timeout=" + timeout +
                ", verboseLogging=" + verboseLogging +
                ", customHeader='" + customHeader + '\'' +
                '}';
    }
}