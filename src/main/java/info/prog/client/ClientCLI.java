package info.prog.client;

import info.prog.serveur.enumeration.MessageFormat;
import info.prog.serveur.enumeration.ProtocolType;
import org.json.JSONObject;

import java.io.*;
import java.net.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client de chat en ligne de commande pour tester le serveur
 */
public class ClientCLI {
    private String serverAddress;
    private int serverPort;
    private ProtocolType protocol;
    private String username;
    private MessageFormat messageFormat; // Ajout du format de message

    private Socket tcpSocket;
    private DatagramSocket udpSocket;
    private BufferedReader in;
    private PrintWriter out;
    private Thread receiveThread;
    private AtomicBoolean running;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String COMMANDS_HELP = """
            Commandes disponibles:
              /help                 - Afficher cette aide
              /users                - Lister les utilisateurs connectés
              /pm <user> <message>  - Envoyer un message privé
              /broadcast <message>  - Diffuser un message à tous
              /exit                 - Quitter le chat
              /clear                - Effacer l'écran
              /status               - Afficher le statut de connexion
              /json                 - Basculer en mode JSON (défaut: texte)
            """;

    public ClientCLI(String serverAddress, int serverPort, ProtocolType protocol) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.protocol = protocol;
        this.messageFormat = MessageFormat.PLAIN_TEXT; // Format par défaut
        this.running = new AtomicBoolean(false);
    }

    public void start() {
        try {
            System.out.println("╔════════════════════════════════════════╗");
            System.out.println("║        CLIENT DE CHAT EN CMD           ║");
            System.out.println("║        MODE: " + messageFormat + "           ║");
            System.out.println("╚════════════════════════════════════════╝");

            Scanner scanner = new Scanner(System.in);

            // Demander le pseudo
            System.out.print("Entrez votre pseudo: ");
            this.username = scanner.nextLine().trim();
            if (username.isEmpty()) {
                username = "Anonyme" + (int)(Math.random() * 1000);
                System.out.println("Pseudo automatique: " + username);
            }

            // Configuration
            System.out.println("\nConfiguration de la connexion:");
            System.out.println("  Serveur: " + serverAddress);
            System.out.println("  Port: " + serverPort);
            System.out.println("  Protocole: " + protocol);
            System.out.println("  Format: " + messageFormat);

            // Établir la connexion
            if (connect()) {
                System.out.println("✅ Connecté au serveur!");
                System.out.println("\nTapez '/help' pour voir les commandes");
                System.out.println("Tapez '/json' pour basculer en mode JSON");
                System.out.println("════════════════════════════════════════");

                running.set(true);
                startReceiveThread();

                // Boucle principale pour envoyer des messages
                while (running.get()) {
                    System.out.print("[" + getCurrentTime() + "] " + username + " (" + messageFormat + ") > ");
                    String message = scanner.nextLine().trim();

                    if (message.isEmpty()) {
                        continue;
                    }

                    if (message.equalsIgnoreCase("/exit")) {
                        System.out.println("Déconnexion...");
                        break;
                    }

                    if (message.equalsIgnoreCase("/help")) {
                        System.out.println(COMMANDS_HELP);
                        continue;
                    }

                    if (message.equalsIgnoreCase("/clear")) {
                        clearScreen();
                        continue;
                    }

                    if (message.equalsIgnoreCase("/status")) {
                        System.out.println("Statut: Connecté à " + serverAddress + ":" + serverPort);
                        System.out.println("Protocole: " + protocol);
                        System.out.println("Format: " + messageFormat);
                        System.out.println("Pseudo: " + username);
                        continue;
                    }

                    if (message.equalsIgnoreCase("/json")) {
                        if (messageFormat == MessageFormat.JSON) {
                            messageFormat = MessageFormat.PLAIN_TEXT;
                            System.out.println("✅ Mode texte activé");
                        } else {
                            messageFormat = MessageFormat.JSON;
                            System.out.println("✅ Mode JSON activé");
                        }
                        continue;
                    }

                    // Traitement des autres commandes spéciales
                    if (message.startsWith("/")) {
                        processCommand(message);
                    } else {
                        // Message normal - envoyer selon le format
                        String formattedMessage = formatMessageForServer(message);
                        sendRawMessage(formattedMessage);
                    }
                }
            }

            disconnect();
            scanner.close();

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String formatMessageForServer(String messageContent) {
        switch (messageFormat) {
            case JSON:
                // Créer un objet JSON
                return String.format(
                        "{\"user\":\"%s\",\"command\":\"message\",\"content\":\"%s\",\"timestamp\":%d}",
                        username,
                        messageContent.replace("\"", "\\\""), // Échapper les guillemets
                        System.currentTimeMillis()
                );

            case PLAIN_TEXT:
            default:
                // Format texte simple
                return username + ": " + messageContent;
        }
    }

    private String formatCommandForServer(String command, String content) {
        switch (messageFormat) {
            case JSON:
                // Extraire la commande (sans le /)
                String cmd = command.substring(1);
                return String.format(
                        "{\"user\":\"%s\",\"command\":\"%s\",\"content\":\"%s\",\"timestamp\":%d}",
                        username,
                        cmd,
                        content != null ? content.replace("\"", "\\\"") : "",
                        System.currentTimeMillis()
                );

            case PLAIN_TEXT:
            default:
                // Format texte simple
                if (content != null && !content.isEmpty()) {
                    return command + " " + content;
                }
                return command;
        }
    }

    private boolean connect() {
        try {
            switch (protocol) {
                case TCP:
                    tcpSocket = new Socket(serverAddress, serverPort);
                    tcpSocket.setSoTimeout(5000);
                    in = new BufferedReader(new InputStreamReader(tcpSocket.getInputStream()));
                    out = new PrintWriter(tcpSocket.getOutputStream(), true);

                    // Envoyer un message d'identification au format JSON
                    String loginMsg;
                    if (messageFormat == MessageFormat.JSON) {
                        loginMsg = String.format(
                                "{\"user\":\"%s\",\"command\":\"login\",\"content\":\"connexion\",\"timestamp\":%d}",
                                username,
                                System.currentTimeMillis()
                        );
                    } else {
                        loginMsg = "/login " + username;
                    }
                    out.println(loginMsg);
                    break;

                case UDP:
                    udpSocket = new DatagramSocket();
                    udpSocket.setSoTimeout(5000);

                    // Envoyer un message d'identification
                    String loginMsgUdp;
                    if (messageFormat == MessageFormat.JSON) {
                        loginMsgUdp = String.format(
                                "{\"user\":\"%s\",\"command\":\"login\",\"content\":\"connexion\",\"timestamp\":%d}",
                                username,
                                System.currentTimeMillis()
                        );
                    } else {
                        loginMsgUdp = "/login " + username;
                    }
                    byte[] buffer = loginMsgUdp.getBytes();
                    InetAddress address = InetAddress.getByName(serverAddress);
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length, address, serverPort);
                    udpSocket.send(packet);
                    break;

                default:
                    System.err.println("Protocole non supporté: " + protocol);
                    return false;
            }

            return true;

        } catch (Exception e) {
            System.err.println("Échec de connexion: " + e.getMessage());
            return false;
        }
    }

    private void startReceiveThread() {
        receiveThread = new Thread(() -> {
            try {
                switch (protocol) {
                    case TCP:
                        while (running.get()) {
                            if (in != null && in.ready()) {
                                String response = in.readLine();
                                if (response != null) {
                                    displayMessage(response);
                                }
                            }
                            Thread.sleep(100);
                        }
                        break;

                    case UDP:
                        byte[] buffer = new byte[1024];
                        while (running.get()) {
                            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                            try {
                                udpSocket.receive(packet);
                                String response = new String(packet.getData(), 0, packet.getLength());
                                displayMessage(response);
                            } catch (SocketTimeoutException e) {
                                // Timeout normal pour vérifier si on doit continuer
                            }
                            Thread.sleep(100);
                        }
                        break;
                }
            } catch (Exception e) {
                if (running.get()) {
                    System.err.println("Erreur réception: " + e.getMessage());
                }
            }
        });

        receiveThread.setName("Receive-Thread");
        receiveThread.start();
    }

    private void sendRawMessage(String message) {
        try {
            switch (protocol) {
                case TCP:
                    if (out != null) {
                        out.println(message);
                    }
                    break;

                case UDP:
                    if (udpSocket != null) {
                        byte[] buffer = message.getBytes();
                        InetAddress address = InetAddress.getByName(serverAddress);
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, address, serverPort);
                        udpSocket.send(packet);
                    }
                    break;
            }
        } catch (Exception e) {
            System.err.println("Erreur envoi: " + e.getMessage());
        }
    }

    private void processCommand(String command) {
        String content = null;
        String cmd = command;

        // Extraire le contenu si présent
        if (command.contains(" ")) {
            String[] parts = command.split(" ", 2);
            cmd = parts[0];
            content = parts[1];
        }

        String formattedCommand = formatCommandForServer(cmd, content);
        sendRawMessage(formattedCommand);
    }

    private void displayMessage(String message) {
        System.out.print("\r");

        try {
            // Essayer de parser le message comme JSON
            if (message.trim().startsWith("{") && message.trim().endsWith("}")) {
                JSONObject json = new JSONObject(message);

                int statusCode = json.optInt("status", 200);
                String statusMsg = json.optString("statusMessage", "OK");

                String user = json.optString("user", "Server");
                String content = json.optString("message", json.optString("content", message));

                String statusColor;
                if (statusCode >= 200 && statusCode < 300) {
                    statusColor = "\u001B[32m"; // Vert pour succès
                } else if (statusCode >= 400 && statusCode < 500) {
                    statusColor = "\u001B[33m"; // Jaune pour erreur client
                } else if (statusCode >= 500) {
                    statusColor = "\u001B[31m"; // Rouge pour erreur serveur
                } else {
                    statusColor = "\u001B[36m"; // Cyan pour autres
                }

                String resetColor = "\u001B[0m";

                String display = "[" + getCurrentTime() + "] " +
                        statusColor + statusCode + " " + statusMsg + resetColor +
                        " | " + user + ": " + content;
                System.out.println(display);

            } else {
                // Message texte simple
                System.out.println("[" + getCurrentTime() + "] " + message);
            }
        } catch (Exception e) {
            System.out.println("[" + getCurrentTime() + "] " + message);
        }

        // Réafficher le prompt
        System.out.print("[" + getCurrentTime() + "] " + username + " (" + messageFormat + ") > ");
        System.out.flush();
    }

    private void disconnect() {
        running.set(false);

        try {
            // Envoyer message de déconnexion
            String logoutMsg;
            if (messageFormat == MessageFormat.JSON) {
                logoutMsg = String.format(
                        "{\"user\":\"%s\",\"command\":\"logout\",\"content\":\"déconnexion\",\"timestamp\":%d}",
                        username,
                        System.currentTimeMillis()
                );
            } else {
                logoutMsg = "/logout " + username;
            }
            sendRawMessage(logoutMsg);

            // Attendre que le thread de réception se termine
            if (receiveThread != null) {
                receiveThread.join(1000);
            }

            // Fermer les ressources
            if (in != null) in.close();
            if (out != null) out.close();
            if (tcpSocket != null && !tcpSocket.isClosed()) tcpSocket.close();
            if (udpSocket != null && !udpSocket.isClosed()) udpSocket.close();

            System.out.println("✅ Déconnecté du serveur");

        } catch (Exception e) {
            System.err.println("Erreur déconnexion: " + e.getMessage());
        }
    }

    private String getCurrentTime() {
        return LocalTime.now().format(TIME_FORMATTER);
    }

    private void clearScreen() {
        try {
            if (System.getProperty("os.name").contains("Windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            // Fallback simple
            for (int i = 0; i < 50; i++) {
                System.out.println();
            }
        }
    }

    /**
     * Méthode main pour lancer le client
     */
    public static void main(String[] args) {
        try {
            String serverAddress = "localhost";
            int serverPort = 8080;
            ProtocolType protocol = ProtocolType.TCP;
            boolean useJson = true;

            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "-h":
                    case "--help":
                        printHelp();
                        return;
                    case "-a":
                    case "--address":
                        if (i + 1 < args.length) {
                            serverAddress = args[++i];
                        }
                        break;
                    case "-p":
                    case "--port":
                        if (i + 1 < args.length) {
                            serverPort = Integer.parseInt(args[++i]);
                        }
                        break;
                    case "--tcp":
                        protocol = ProtocolType.TCP;
                        break;
                    case "--udp":
                        protocol = ProtocolType.UDP;
                        break;
                    case "--json":
                        useJson = true;
                        break;
                }
            }

            ClientCLI client = new ClientCLI(serverAddress, serverPort, protocol);
            if (useJson) {
                System.out.println("Utilisez la commande /json après connexion pour basculer en mode JSON");
            }
            client.start();

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
            printHelp();
        }
    }

    private static void printHelp() {
        System.out.println("""
            Client de Chat en Ligne de Commande
            Usage: java ClientCLI [options]
            
            Options:
              -h, --help           Afficher cette aide
              -a, --address ADDR   Adresse du serveur (défaut: 10.173.232.200)
              -p, --port PORT      Port du serveur (défaut: 9090)
              --tcp                Utiliser TCP (défaut)
              --udp                Utiliser UDP
              --json               Démarrer en mode JSON (sinon tapez /json après connexion)
              
            Exemples:
              java ClientCLI
              java ClientCLI -a 192.168.1.100 -p 9090
              java ClientCLI --udp -a localhost -p 9090
              java ClientCLI --json -a 10.173.232.200 -p 9090
            """);
    }
}