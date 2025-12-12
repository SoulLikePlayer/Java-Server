package info.prog.serveur;

import info.prog.serveur.enumeration.MessageFormat;
import info.prog.serveur.enumeration.ProtocolType;
import info.prog.serveur.exception.ServerException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Chargeur de configuration depuis un fichier JSON dans les ressources
 */
public class ConfigLoader {

    /**
     * Charge la configuration depuis un fichier JSON dans les ressources
     * @param resourcePath Chemin de la ressource (ex: "/info/prog/serveur/server-config.json")
     * @return ServerConfig configuré
     * @throws IOException Si le fichier n'est pas trouvé ou illisible
     * @throws ServerException Si la configuration est invalide
     */
    public static ServerConfig loadConfigFromResource(String resourcePath) throws IOException, ServerException {
        try (InputStream is = ConfigLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Fichier de configuration non trouvé: " + resourcePath);
            }

            String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            JSONObject json = new JSONObject(content);

            return parseConfig(json);
        }
    }

    /**
     * Charge la configuration depuis un fichier JSON externe
     */
    public static ServerConfig loadConfigFromFile(String filePath) throws IOException, ServerException {
        String content = Files.readString(Paths.get(filePath));
        JSONObject json = new JSONObject(content);
        return parseConfig(json);
    }

    /**
     * Parse un JSONObject en ServerConfig
     */
    private static ServerConfig parseConfig(JSONObject json) throws ServerException {
        ServerConfig config = new ServerConfig();

        if (json.has("hostname")) {
            config.setHostname(json.getString("hostname"));
        }

        if (json.has("port")) {
            int port = json.getInt("port");
            if (port < 1 || port > 65535) {
                throw new ServerException("Port invalide: " + port);
            }
            config.setPort(port);
        }

        if (json.has("protocol")) {
            String protocolStr = json.getString("protocol");
            try {
                ProtocolType protocol = ProtocolType.valueOf(protocolStr.toUpperCase());
                config.setProtocol(protocol);
            } catch (IllegalArgumentException e) {
                throw new ServerException("Protocole non supporté: " + protocolStr);
            }
        }

        if (json.has("messageFormat")) {
            String formatStr = json.getString("messageFormat");
            try {
                MessageFormat format = MessageFormat.valueOf(formatStr.toUpperCase());
                config.setMessageFormat(format);
            } catch (IllegalArgumentException e) {
                throw new ServerException("Format de message non supporté: " + formatStr);
            }
        }

        if (json.has("maxConnections")) {
            int maxConn = json.getInt("maxConnections");
            if (maxConn < 1) {
                throw new ServerException("Nombre de connexions max doit être positif");
            }
            config.setMaxConnections(maxConn);
        }

        if (json.has("timeout")) {
            config.setTimeout(json.getInt("timeout"));
        }

        if (json.has("verboseLogging")) {
            config.setVerboseLogging(json.getBoolean("verboseLogging"));
        }

        if (json.has("customHeader")) {
            config.setCustomHeader(json.getString("customHeader"));
        }

        return config;
    }

    /**
     * Sauvegarde une configuration par défaut pour référence
     */
    public static void saveDefaultConfig() {
        try {
            JSONObject defaultConfig = new JSONObject();
            defaultConfig.put("hostname", "localhost");
            defaultConfig.put("port", 9090);
            defaultConfig.put("protocol", "TCP");
            defaultConfig.put("messageFormat", "JSON");
            defaultConfig.put("maxConnections", 10);
            defaultConfig.put("timeout", 30000);
            defaultConfig.put("verboseLogging", true);
            defaultConfig.put("customHeader", "X-Server-Info: JavaServ/1.0");

            // Créer le dossier resources si nécessaire
            Path resourcesDir = Paths.get("src/main/resources/info/prog/serveur");
            Files.createDirectories(resourcesDir);

            // Sauvegarder le fichier
            Path configFile = resourcesDir.resolve("server-config.json");
            Files.writeString(configFile, defaultConfig.toString(2));

            System.out.println("📁 Fichier de configuration par défaut créé: " + configFile);

        } catch (IOException e) {
            System.err.println("⚠️ Impossible de créer le fichier de configuration par défaut: " + e.getMessage());
        }
    }
}