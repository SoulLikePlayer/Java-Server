package info.prog.serveur.message;

import info.prog.serveur.enumeration.HttpStatusCode;

import java.util.HashMap;
import java.util.Map;

/**
 * Classe représentant un message structuré
 */
public class StructuredMessage {
    private String user;
    private String command;
    private String content;
    private Map<String, Object> metadata;
    private long timestamp;
    private HttpStatusCode status;

    public StructuredMessage() {
        this.metadata = new HashMap<>();
        this.timestamp = System.currentTimeMillis();
        this.status = HttpStatusCode.OK;
    }

    public StructuredMessage(String user, String content) {
        this();
        this.user = user;
        this.content = content;
    }

    public StructuredMessage(String user, String command, String content) {
        this(user, content);
        this.command = command;
    }

    public StructuredMessage(String user, String command, String content, HttpStatusCode status) {
        this(user, command, content);
        this.status = status;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public void setStatus(HttpStatusCode status) {
        this.status = status;
    }

    public void addMetadata(String key, Object value) {
        this.metadata.put(key, value);
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Convertit le message en format texte simple (pour compatibilité)
     */
    public String toPlainText() {
        if (command != null && !command.isEmpty()) {
            if (command.equals("message")) {
                return user + ": " + content;
            } else {
                return "/" + command + " " + content;
            }
        }
        return user + ": " + content;
    }

    public boolean isSuccess() {
        return status != null && status.isSuccess();
    }

    public boolean isError() {
        return status != null && status.isError();
    }

    @Override
    public String toString() {
        return "StructuredMessage{" +
                "user='" + user + '\'' +
                ", command='" + command + '\'' +
                ", content='" + content + '\'' +
                ", status=" + status +
                ", timestamp=" + timestamp +
                '}';
    }
}