package info.prog.serveur;

import info.prog.client.ClientConnection;
import info.prog.client.ClientHandler;
import info.prog.serveur.enumeration.ProtocolType;
import info.prog.serveur.exception.ServerException;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Serveur réseau personnalisable supportant multiples protocoles et connexions simultanées.
 * Gère les communications bidirectionnelles en LAN avec gestion thread-safe des clients.
 */
public class JavaServ {
    private static JavaServ INSTANCE;

    private ServerConfig config;
    private final AtomicBoolean isRunning;
    private final ConcurrentMap<String, ClientConnection> connectedClients;
    private final List<ClientHandler> clientHandlers;
    private final List<ClientThread> clientThreads;

    private Thread serverThread;
    private ServerSocket serverSocket;
    private DatagramSocket udpSocket;

    private JavaServ() {
        this.config = new ServerConfig();
        this.isRunning = new AtomicBoolean(false);
        this.connectedClients = new ConcurrentHashMap<>();
        this.clientHandlers = new CopyOnWriteArrayList<>();
        this.clientThreads = new CopyOnWriteArrayList<>();
    }

    private JavaServ(ServerConfig config) {
        this.config = config;
        this.isRunning = new AtomicBoolean(false);
        this.connectedClients = new ConcurrentHashMap<>();
        this.clientHandlers = new CopyOnWriteArrayList<>();
        this.clientThreads = new CopyOnWriteArrayList<>();
    }

    public static JavaServ getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new JavaServ();
        }
        return INSTANCE;
    }

    public static JavaServ getInstance(ServerConfig config) {
        if (INSTANCE == null) {
            INSTANCE = new JavaServ(config);
        } else {
            INSTANCE.setConfig(config);
        }
        return INSTANCE;
    }

    /**
     * Démarre le serveur avec la configuration actuelle
     * @throws ServerException Si le serveur ne peut pas démarrer
     */
    public void start() throws ServerException {
        if (isRunning.get()) {
            throw new ServerException("Serveur déjà en cours d'exécution");
        }

        isRunning.set(true);
        System.out.println("Démarrage du serveur: " + config);

        serverThread = new Thread(this::runServer, "Server-Main-Thread");
        serverThread.start();

        System.out.println("Serveur actif sur " + config.getHostname() + ":" + config.getPort());
    }

    /**
     * Point d'entrée principal du serveur selon le protocole configuré
     */
    private void runServer() {
        try {
            switch (config.getProtocol()) {
                case TCP:    startTCPServer(); break;
                case UDP:    startUDPServer(); break;
                case HTTP:   startHTTPServer(); break;
                case WEBSOCKET: startWebSocketServer(); break;
                default: throw new ServerException("Protocole non supporté: " + config.getProtocol());
            }
        } catch (Exception e) {
            System.err.println("Erreur démarrage serveur: " + e.getMessage());
            isRunning.set(false);
        }
    }

    private void startTCPServer() throws IOException {
        serverSocket = new ServerSocket(config.getPort(), 50, InetAddress.getByName("0.0.0.0"));
        System.out.println("Serveur TCP actif sur toutes les interfaces - En attente de connexions...");
        System.out.println("Adresse IP locale: " + InetAddress.getLocalHost().getHostAddress());
        System.out.println("Port: " + config.getPort());

        while (isRunning.get()) {
            try {
                Socket clientSocket = serverSocket.accept();

                if (connectedClients.size() >= config.getMaxConnections()) {
                    clientSocket.close();
                    System.out.println("Connexion refusée: capacité maximale atteinte");
                    continue;
                }

                ClientThread clientThread = new ClientThread(clientSocket);
                clientThreads.add(clientThread);
                clientThread.start();

            } catch (SocketException e) {
                if (isRunning.get()) System.err.println("Erreur socket: " + e.getMessage());
            }
        }
    }

    private void startUDPServer() throws IOException {
        udpSocket = new DatagramSocket(config.getPort(), InetAddress.getByName(config.getHostname()));
        System.out.println("Serveur UDP actif - En écoute...");

        byte[] buffer = new byte[1024];

        while (isRunning.get()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udpSocket.receive(packet);
                processUDPPacket(packet);
            } catch (SocketException e) {
                if (isRunning.get()) System.err.println("Erreur socket UDP: " + e.getMessage());
            }
        }
    }

    private void processUDPPacket(DatagramPacket packet) {
        String message = new String(packet.getData(), 0, packet.getLength());
        String clientAddress = packet.getAddress().getHostAddress() + ":" + packet.getPort();

        ClientConnection client = getOrCreateUDPClient(clientAddress, packet.getAddress(), packet.getPort());
        notifyMessageReceived(client, message);
    }

    private ClientConnection getOrCreateUDPClient(String address, InetAddress ip, int port) {
        ClientConnection client = connectedClients.get(address);
        if (client == null) {
            client = new ClientConnection(address);
            client.setClientInfo("UDP Client " + address);
            connectedClients.put(address, client);
            notifyClientConnected(client);
        }
        return client;
    }

    private void startHTTPServer() throws IOException {
        startTCPServer();
    }

    private void startWebSocketServer() throws IOException {
        startTCPServer();
    }

    /**
     * Thread dédié à la gestion d'un client TCP
     */
    private class ClientThread extends Thread {
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private ClientConnection clientConnection;

        public ClientThread(Socket socket) {
            this.socket = socket;
            setName("ClientThread-" + socket.getInetAddress().getHostAddress());
        }

        @Override
        public void run() {
            try {
                initializeStreams();
                setupClientConnection();
                processClientMessages();
            } catch (IOException e) {
                System.err.println("Erreur client: " + e.getMessage());
            } finally {
                cleanupClient();
            }
        }

        private void initializeStreams() throws IOException {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
        }

        private void setupClientConnection() {
            String clientAddress = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
            clientConnection = new ClientConnection(clientAddress);
            clientConnection.setClientInfo("TCP Client " + clientAddress);
            connectedClients.put(clientConnection.getId(), clientConnection);
            notifyClientConnected(clientConnection);
            System.out.println("Nouveau client: " + clientAddress);
        }

        private void processClientMessages() throws IOException {
            String message;
            while (isRunning.get() && (message = in.readLine()) != null) {
                notifyMessageReceived(clientConnection, message);
            }
        }

        private void cleanupClient() {
            if (clientConnection != null) {
                connectedClients.remove(clientConnection.getId());
                notifyClientDisconnected(clientConnection, "Déconnexion");
                System.out.println("Client déconnecté: " + clientConnection.getAddress());
            }

            closeResources();
            clientThreads.remove(this);
        }

        private void closeResources() {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException e) {
                System.err.println("Erreur nettoyage ressources: " + e.getMessage());
            }
        }

        public boolean sendMessage(String message) {
            if (out != null) {
                out.println(message);
                return true;
            }
            return false;
        }
    }

    public boolean sendMessage(ClientConnection client, String message) {
        if (!connectedClients.containsKey(client.getId())) {
            System.err.println("Client non connecté: " + client.getId());
            return false;
        }

        if (config.getProtocol() == ProtocolType.UDP) {
            return sendUDPMessage(client, message);
        }

        for (ClientThread thread : clientThreads) {
            if (thread.clientConnection.getId().equals(client.getId())) {
                return thread.sendMessage(message);
            }
        }

        return false;
    }

    private boolean sendUDPMessage(ClientConnection client, String message) {
        try {
            String[] parts = client.getAddress().split(":");
            InetAddress address = InetAddress.getByName(parts[0]);
            int port = Integer.parseInt(parts[1]);

            byte[] data = message.getBytes();
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            udpSocket.send(packet);
            return true;
        } catch (Exception e) {
            System.err.println("Erreur envoi UDP: " + e.getMessage());
            return false;
        }
    }

    public void stop() {
        if (!isRunning.get()) {
            System.out.println("Serveur non actif");
            return;
        }

        isRunning.set(false);
        closeServerSockets();
        disconnectAllClients();
        System.out.println("Serveur arrêté");
    }

    private void closeServerSockets() {
        try {
            if (serverSocket != null) serverSocket.close();
            if (udpSocket != null) udpSocket.close();
        } catch (IOException e) {
            System.err.println("Erreur fermeture sockets: " + e.getMessage());
        }
    }

    private void disconnectAllClients() {
        clientThreads.forEach(Thread::interrupt);
        clientThreads.clear();

        new ArrayList<>(connectedClients.values()).forEach(client ->
                disconnectClient(client, "Arrêt serveur")
        );
    }

    public void disconnectClient(ClientConnection client, String reason) {
        if (connectedClients.remove(client.getId()) != null) {
            notifyClientDisconnected(client, reason);
            System.out.println("Client déconnecté: " + client.getId() + " - " + reason);
        }
    }

    public void restart() throws ServerException {
        stop();
        try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        start();
    }

    public int broadcastMessage(String message) {
        int count = 0;
        for (ClientConnection client : connectedClients.values()) {
            if (sendMessage(client, message)) count++;
        }
        return count;
    }

    // Méthodes de notification aux handlers
    private void notifyClientConnected(ClientConnection client) {
        clientHandlers.forEach(handler -> handler.onClientConnected(client));
    }

    private void notifyMessageReceived(ClientConnection client, String message) {
        clientHandlers.forEach(handler -> handler.onMessageReceived(client, message));
    }

    private void notifyClientDisconnected(ClientConnection client, String reason) {
        clientHandlers.forEach(handler -> handler.onClientDisconnected(client, reason));
    }

    // Gestionnaires clients
    public void addClientHandler(ClientHandler handler) {
        clientHandlers.add(handler);
    }

    public void removeClientHandler(ClientHandler handler) {
        clientHandlers.remove(handler);
    }

    // Getters
    public ServerConfig getConfig() { return config; }
    public boolean isRunning() { return isRunning.get(); }
    public List<ClientConnection> getConnectedClients() { return new ArrayList<>(connectedClients.values()); }
    public int getConnectedClientsCount() { return connectedClients.size(); }

    public void setConfig(ServerConfig config) {
        if (isRunning.get()) {
            System.out.println("Configuration non modifiable pendant l'exécution");
            return;
        }
        this.config = config;
    }

    public void displayStatus() {
        System.out.println("Statut serveur:");
        System.out.println(" - Actif: " + isRunning.get());
        System.out.println(" - Clients: " + connectedClients.size() + "/" + config.getMaxConnections());
        if (isRunning.get()) System.out.println(" - Config: " + config);
    }
}