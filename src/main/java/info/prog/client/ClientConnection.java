package info.prog.client;

import java.util.UUID;

/**
 * Classe représentant une connexion client avec le serveur
 */
public class ClientConnection {
    private final String id;
    private final String address;
    private final long connectionTime;
    private boolean isAuthenticated;
    private String clientInfo;

    public ClientConnection(String address) {
        this.id = UUID.randomUUID().toString();
        this.address = address;
        this.connectionTime = System.currentTimeMillis();
        this.isAuthenticated = false;
        this.clientInfo = "Unknown";
    }

    public String getId() {
        return id;
    }

    public String getAddress() {
        return address;
    }

    public long getConnectionTime() {
        return connectionTime;
    }

    public long getConnectionDuration() {
        return System.currentTimeMillis() - connectionTime;
    }

    public boolean isAuthenticated() {
        return isAuthenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        isAuthenticated = authenticated;
    }

    public String getClientInfo() {
        return clientInfo;
    }

    public void setClientInfo(String clientInfo) {
        this.clientInfo = clientInfo;
    }

    @Override
    public String toString() {
        return "ClientConnection{" +
                "id='" + id + '\'' +
                ", address='" + address + '\'' +
                ", connectionTime=" + connectionTime +
                ", isAuthenticated=" + isAuthenticated +
                ", clientInfo='" + clientInfo + '\'' +
                '}';
    }
}