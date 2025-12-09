package info.prog.client;

import info.prog.enumeration.MessageFormat;
import info.prog.enumeration.ProtocolType;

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
            """;

    public ClientCLI(String serverAddress, int serverPort, ProtocolType protocol) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.protocol = protocol;
        this.running = new AtomicBoolean(false);
    }

    public void start() {
        try {
            System.out.println("╔════════════════════════════════════════╗");
            System.out.println("║        CLIENT DE CHAT EN CMD           ║");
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

            // Établir la connexion
            if (connect()) {
                System.out.println("✅ Connecté au serveur!");
                System.out.println("\nTapez '/help' pour voir les commandes");
                System.out.println("════════════════════════════════════════");

                running.set(true);
                startReceiveThread();

                // Boucle principale pour envoyer des messages
                while (running.get()) {
                    System.out.print("[" + getCurrentTime() + "] " + username + " > ");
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
                        System.out.println("Pseudo: " + username);
                        continue;
                    }

                    // Traitement des autres commandes spéciales
                    if (message.startsWith("/")) {
                        processCommand(message);
                    } else {
                        // Message normal
                        sendMessage(username + ": " + message);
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

    private boolean connect() {
        try {
            switch (protocol) {
                case TCP:
                    tcpSocket = new Socket(serverAddress, serverPort);
                    tcpSocket.setSoTimeout(5000);
                    in = new BufferedReader(new InputStreamReader(tcpSocket.getInputStream()));
                    out = new PrintWriter(tcpSocket.getOutputStream(), true);

                    // Envoyer un message d'identification
                    out.println("/login " + username);
                    break;

                case UDP:
                    udpSocket = new DatagramSocket();
                    udpSocket.setSoTimeout(5000);

                    // Envoyer un message d'identification
                    String loginMsg = "/login " + username;
                    byte[] buffer = loginMsg.getBytes();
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

    private void sendMessage(String message) {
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
        if (command.equalsIgnoreCase("/users")) {
            sendMessage("/list");
        } else if (command.startsWith("/pm ")) {
            sendMessage(command);
        } else if (command.startsWith("/broadcast ")) {
            sendMessage(command);
        } else {
            System.out.println("Commande non reconnue. Tapez /help pour l'aide.");
        }
    }

    private void displayMessage(String message) {
        // Sauvegarder la position du curseur
        System.out.print("\r");

        // Afficher le message avec formatage
        String time = getCurrentTime();
        if (message.contains("ℹ") || message.contains("s'est déconnecté") || message.contains("connecté")) {
            System.out.println("[" + time + "] ℹ " + message);
        } else if (message.contains(username + ":")) {
            // C'est notre propre message qui nous revient
            System.out.println("[" + time + "] " + message);
        } else {
            System.out.println("[" + time + "] " + message);
        }

        // Réafficher le prompt
        System.out.print("[" + getCurrentTime() + "] " + username + " > ");
        System.out.flush();
    }

    private void disconnect() {
        running.set(false);

        try {
            // Envoyer message de déconnexion
            sendMessage("/logout " + username);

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
            String serverAddress = "10.173.232.200";
            int serverPort = 9090;
            ProtocolType protocol = ProtocolType.TCP;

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
                }
            }

            // Créer et démarrer le client
            ClientCLI client = new ClientCLI(serverAddress, serverPort, protocol);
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
              -a, --address ADDR   Adresse du serveur (défaut: localhost)
              -p, --port PORT      Port du serveur (défaut: 9090)
              --tcp                Utiliser TCP (défaut)
              --udp                Utiliser UDP
              
            Exemples:
              java ClientCLI
              java ClientCLI -a 192.168.1.100 -p 9090
              java ClientCLI --udp -a localhost -p 9090
            """);
    }
}