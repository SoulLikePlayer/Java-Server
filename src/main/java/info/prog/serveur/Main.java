package info.prog.serveur;

import info.prog.client.ClientConnection;
import info.prog.client.ClientHandler;
import info.prog.enumeration.MessageFormat;
import info.prog.enumeration.ProtocolType;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class Main {
    public static void main(String[] args) {
        try {
            String localIp = getLocalIpAddress();
            System.out.println("Adresse IP locale: " + localIp);

            ServerConfig config;
            try {
                config = ConfigLoader.loadConfigFromResource("/info/prog/serveur/server-config.json");
                System.out.println("✅ Configuration chargée depuis server-config.json");
            } catch (Exception e) {
                System.err.println("❌ Erreur lors du chargement de la configuration: " + e.getMessage());
                System.out.println("🔄 Utilisation de la configuration par défaut");
                config = new ServerConfig();
                config.setHostname(localIp);
                config.setPort(9090);
                config.setProtocol(ProtocolType.TCP);
                config.setMessageFormat(MessageFormat.JSON);
                config.setMaxConnections(10);
                config.setVerboseLogging(true);

                ConfigLoader.saveDefaultConfig();
            }

            if ("localhost".equals(config.getHostname()) || "127.0.0.1".equals(config.getHostname())) {
                config.setHostname(localIp);
            }

            JavaServ server = JavaServ.getInstance(config);

            server.addClientHandler(new ClientHandler() {
                @Override
                public void onClientConnected(ClientConnection client) {
                    System.out.println("✅ Nouveau client connecté: " + client.getAddress() +
                            " - ID: " + client.getId());

                    String welcomeMsg = "Bienvenue sur le serveur! Vous êtes connecté avec l'ID: " + client.getId();
                    server.sendMessage(client, welcomeMsg);
                }

                @Override
                public void onMessageReceived(ClientConnection client, String message) {
                    System.out.println("📩 Message reçu de " + client.getAddress() + ": " + message);

                    String response = "Serveur a reçu: " + message;
                    server.sendMessage(client, response);

                    if (message.startsWith("/broadcast ")) {
                        String broadcastMsg = "📢 [" + client.getAddress() + "]: " +
                                message.substring(11);
                        server.broadcastMessage(broadcastMsg);
                    }
                }

                @Override
                public void onClientDisconnected(ClientConnection client, String reason) {
                    System.out.println("❌ Client déconnecté: " + client.getAddress() +
                            " - Raison: " + reason);

                    String disconnectMsg = "ℹ️ Client " + client.getAddress() + " s'est déconnecté";
                    server.broadcastMessage(disconnectMsg);
                }

                @Override
                public void onError(ClientConnection client, Exception exception) {
                    System.err.println("❌ Erreur avec le client " + client.getAddress() +
                            ": " + exception.getMessage());
                }
            });

            System.out.println("🚀 Démarrage du serveur " + server.getConfig().getProtocol().getFullName() +
                    " sur " + config.getHostname() + ":" + config.getPort());
            server.start();

            System.out.println("\n====================================");
            System.out.println("SERVEUR " + config.getProtocol() + " DÉMARRÉ AVEC SUCCÈS");
            System.out.println("Adresse: " + config.getHostname());
            System.out.println("Port: " + config.getPort());
            System.out.println("Protocole: " + config.getProtocol().getFullName());
            System.out.println("Format: " + config.getMessageFormat());
            System.out.println("Clients max: " + config.getMaxConnections());
            System.out.println("Timeout: " + config.getTimeout() + "ms");
            System.out.println("Logging verbose: " + config.isVerboseLogging());
            System.out.println("En attente de connexions clients...");
            System.out.println("====================================\n");

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n🛑 Arrêt du serveur en cours...");
                server.stop();
                System.out.println("Serveur arrêté proprement.");
            }));

            while (server.isRunning()) {
                Thread.sleep(5000);

                if (server.getConnectedClientsCount() > 0) {
                    System.out.println("📊 Statut: " + server.getConnectedClientsCount() +
                            " client(s) connecté(s)");
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur lors du démarrage du serveur: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Méthode pour obtenir l'adresse IP locale de la machine
     */
    private static String getLocalIpAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            System.err.println("Impossible d'obtenir l'adresse IP locale: " + e.getMessage());
            return "127.0.0.1";
        }
    }
}