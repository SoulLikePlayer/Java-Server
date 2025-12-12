package info.prog.serveur.ui;

import info.prog.client.ClientConnection;
import info.prog.client.ClientHandler;
import info.prog.serveur.*;
import info.prog.serveur.enumeration.*;
import info.prog.serveur.exception.MessageParseException;
import info.prog.serveur.exception.ServerException;
import info.prog.serveur.message.MessageParser;
import info.prog.serveur.message.StructuredMessage;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.io.*;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Contrôleur principal pour l'interface utilisateur du serveur
 * Contient toute la logique de gestion du serveur
 */
public class ServerController {
    // Composants de configuration
    @FXML private Label serverStatusLabel;
    @FXML private TextField hostnameField;
    @FXML private TextField portField;
    @FXML private ComboBox<String> protocolComboBox;
    @FXML private ComboBox<String> formatComboBox;
    @FXML private Spinner<Integer> maxConnectionsSpinner;
    @FXML private Spinner<Integer> timeoutSpinner;
    @FXML private CheckBox verboseLoggingCheck;
    @FXML private TextArea customHeaderArea;
    @FXML private Button saveConfigBtn;
    @FXML private Button loadConfigBtn;
    @FXML private Button resetConfigBtn;

    // Contrôles du serveur
    @FXML private Button startServerBtn;
    @FXML private Button stopServerBtn;
    @FXML private Button restartServerBtn;
    @FXML private Label connectionsCountLabel;
    @FXML private Label messagesCountLabel;
    @FXML private Label uptimeLabel;

    // Gestion des clients
    @FXML private TableView<ClientConnection> clientsTable;
    @FXML private TableColumn<ClientConnection, String> clientIdColumn;
    @FXML private TableColumn<ClientConnection, String> clientAddressColumn;
    @FXML private TableColumn<ClientConnection, String> clientUserColumn;
    @FXML private TableColumn<ClientConnection, String> clientUptimeColumn;
    @FXML private TableColumn<ClientConnection, String> clientAuthColumn;
    @FXML private Button disconnectClientBtn;
    @FXML private TextArea broadcastMessageArea;
    @FXML private Button broadcastBtn;

    // Logs
    @FXML private ComboBox<String> logLevelCombo;
    @FXML private TableView<LogEntry> logsTable;
    @FXML private TableColumn<LogEntry, String> logTimeColumn;
    @FXML private TableColumn<LogEntry, String> logTypeColumn;
    @FXML private TableColumn<LogEntry, String> logMessageColumn;
    @FXML private Button clearLogsBtn;
    @FXML private Button exportLogsBtn;

    // Statistiques
    @FXML private LineChart<String, Number> connectionsChart;
    @FXML private LineChart<String, Number> messagesChart;
    @FXML private Label totalConnectionsLabel;
    @FXML private Label totalMessagesLabel;
    @FXML private Label peakConnectionsLabel;
    @FXML private Label avgResponseTimeLabel;
    @FXML private Button refreshStatsBtn;

    // Console
    @FXML private TextArea consoleArea;
    @FXML private TextField commandField;
    @FXML private Button sendCommandBtn;

    // Instance du serveur
    private JavaServ server;
    private ServerConfig currentConfig;
    private ObservableList<ClientConnection> connectedClients;
    private ObservableList<LogEntry> logs;

    // Statistiques
    private AtomicInteger totalConnections;
    private AtomicInteger totalMessages;
    private AtomicInteger peakConnections;
    private long serverStartTime;
    private boolean isServerRunning;

    // Graphiques
    private XYChart.Series<String, Number> connectionsSeries;
    private XYChart.Series<String, Number> messagesSeries;

    // Couleurs pour les logs
    private Map<String, Color> logColors = new HashMap<>();

    // Formateurs de date
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Classe interne pour les entrées de log
    private static class LogEntry {
        private final SimpleStringProperty time;
        private final SimpleStringProperty type;
        private final SimpleStringProperty message;
        private final String logLevel;

        public LogEntry(String time, String type, String message, String logLevel) {
            this.time = new SimpleStringProperty(time);
            this.type = new SimpleStringProperty(type);
            this.message = new SimpleStringProperty(message);
            this.logLevel = logLevel;
        }

        public String getTime() { return time.get(); }
        public String getType() { return type.get(); }
        public String getMessage() { return message.get(); }
        public String getLogLevel() { return logLevel; }
    }

    @FXML
    public void initialize() {
        logToConsole("Système", "Initialisation du contrôleur serveur...");

        initializeLogColors();

        connectedClients = FXCollections.observableArrayList();
        logs = FXCollections.observableArrayList();

        totalConnections = new AtomicInteger(0);
        totalMessages = new AtomicInteger(0);
        peakConnections = new AtomicInteger(0);

        try {
            loadConfiguration();
            setupConfigurationControls();
            setupClientsTable();
            setupLogsTable();
            setupCharts();
            setupConsole();

            logToConsole("Système", "Contrôleur initialisé avec succès");
            logToConsole("Configuration", "Serveur prêt à démarrer");

        } catch (Exception e) {
            logToConsole("ERREUR", "Erreur d'initialisation: " + e.getMessage());
            showAlert("Erreur", "Erreur d'initialisation: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void initializeLogColors() {
        logColors.put("INFO", Color.GREEN);
        logColors.put("WARN", Color.ORANGE);
        logColors.put("ERROR", Color.RED);
        logColors.put("DEBUG", Color.BLUE);
        logColors.put("SYSTEM", Color.PURPLE);
        logColors.put("Configuration", Color.DARKBLUE);
        logColors.put("Connexion", Color.DARKGREEN);
        logColors.put("Déconnexion", Color.DARKRED);
        logColors.put("Message", Color.DARKCYAN);
        logColors.put("Diffusion", Color.DARKMAGENTA);
        logColors.put("Administration", Color.DARKGOLDENROD);
    }

    private void loadConfiguration() {
        try {
            String localIp = getLocalIpAddress();

            try {
                currentConfig = ConfigLoader.loadConfigFromResource("/info/prog/serveur/server-config.json");
                logToConsole("Configuration", "Configuration chargée depuis server-config.json");
            } catch (Exception e) {
                logToConsole("Configuration", "Configuration par défaut utilisée: " + e.getMessage());
                currentConfig = new ServerConfig();
                currentConfig.setHostname(localIp);
                currentConfig.setPort(9090);
                currentConfig.setProtocol(ProtocolType.TCP);
                currentConfig.setMessageFormat(MessageFormat.JSON);
                currentConfig.setMaxConnections(10);
                currentConfig.setTimeout(30000);
                currentConfig.setVerboseLogging(true);
                currentConfig.setCustomHeader("X-Server-Info: JavaServ/1.0");

                ConfigLoader.saveDefaultConfig();
            }

            server = JavaServ.getInstance(currentConfig);

            server.addClientHandler(createClientHandler());

        } catch (Exception e) {
            logToConsole("ERREUR", "Erreur de chargement de la configuration: " + e.getMessage());
            currentConfig = new ServerConfig();
            currentConfig.setHostname("localhost");
            currentConfig.setPort(9090);
            server = JavaServ.getInstance(currentConfig);
        }
    }

    private void setupConfigurationControls() {
        protocolComboBox.getItems().addAll("TCP", "UDP", "HTTP", "WEBSOCKET");
        formatComboBox.getItems().addAll("JSON", "XML", "PLAIN_TEXT", "BINARY", "PROTOBUF");
        logLevelCombo.getItems().addAll("ALL", "INFO", "WARN", "ERROR", "DEBUG");
        logLevelCombo.setValue("INFO");

        maxConnectionsSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, currentConfig.getMaxConnections())
        );
        timeoutSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1000, 60000, currentConfig.getTimeout(), 1000)
        );

        updateConfigurationDisplay();
    }

    private void setupClientsTable() {
        clientIdColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getId()));
        clientAddressColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getAddress()));
        clientUserColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getClientInfo()));
        clientUptimeColumn.setCellValueFactory(cellData -> {
            long duration = cellData.getValue().getConnectionDuration();
            String formatted = formatDuration(duration);
            return new SimpleStringProperty(formatted);
        });
        clientAuthColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().isAuthenticated() ? "Oui" : "Non"));

        clientAuthColumn.setCellFactory(column -> new TableCell<ClientConnection, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item);
                    Circle circle = new Circle(6);
                    circle.setFill("Oui".equals(item) ? Color.GREEN : Color.RED);
                    setGraphic(circle);
                }
            }
        });

        clientsTable.setItems(connectedClients);
    }

    private void setupLogsTable() {
        logTimeColumn.setCellValueFactory(cellData -> cellData.getValue().time);
        logTypeColumn.setCellValueFactory(cellData -> cellData.getValue().type);
        logMessageColumn.setCellValueFactory(cellData -> cellData.getValue().message);

        logTypeColumn.setCellFactory(column -> new TableCell<LogEntry, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    Color color = logColors.getOrDefault(item, Color.BLACK);
                    setTextFill(color);
                }
            }
        });

        logsTable.setItems(logs);
    }

    private void setupCharts() {
        connectionsSeries = new XYChart.Series<>();
        connectionsSeries.setName("Connexions actives");
        connectionsChart.getData().add(connectionsSeries);

        messagesSeries = new XYChart.Series<>();
        messagesSeries.setName("Messages/min");
        messagesChart.getData().add(messagesSeries);
    }

    private void setupConsole() {
        consoleArea.setWrapText(true);
        logToConsole("Système", "Interface serveur initialisée. Prêt à démarrer.");
        logToConsole("Système", "Adresse IP locale: " + getLocalIpAddress());
    }

    private ClientHandler createClientHandler() {
        return new ClientHandler() {
            @Override
            public void onClientConnected(ClientConnection client) {
                Platform.runLater(() -> {
                    connectedClients.add(client);
                    totalConnections.incrementAndGet();

                    int currentCount = connectedClients.size();
                    if (currentCount > peakConnections.get()) {
                        peakConnections.set(currentCount);
                        updatePeakConnectionsDisplay();
                    }

                    updateConnectionsCount();
                    addConnectionToChart();

                    String welcomeMsg = "Bienvenue sur le serveur! Vous êtes connecté avec l'ID: " + client.getId();
                    server.sendMessage(client, welcomeMsg);

                    logToConsole("Connexion", "Nouveau client connecté: " + client.getAddress());
                });
            }

            @Override
            public void onMessageReceived(ClientConnection client, String message) {
                Platform.runLater(() -> {
                    totalMessages.incrementAndGet();
                    messagesCountLabel.setText(String.valueOf(totalMessages.get()));
                    totalMessagesLabel.setText(String.valueOf(totalMessages.get()));
                    addMessageToChart();

                    processIncomingMessage(client, message);
                });
            }

            @Override
            public void onClientDisconnected(ClientConnection client, String reason) {
                Platform.runLater(() -> {
                    connectedClients.remove(client);
                    updateConnectionsCount();
                    addConnectionToChart();
                    logToConsole("Déconnexion", client.getAddress() + " - " + reason);

                    String disconnectMsg = "Client " + client.getAddress() + " s'est déconnecté";
                    server.broadcastMessage(disconnectMsg);
                });
            }

            @Override
            public void onError(ClientConnection client, Exception exception) {
                Platform.runLater(() -> {
                    logToConsole("ERREUR", client.getAddress() + " - " + exception.getMessage());
                });
            }
        };
    }

    private void processIncomingMessage(ClientConnection client, String rawMessage) {
        try {
            StructuredMessage message = MessageParser.parseMessage(rawMessage, currentConfig.getMessageFormat());

            if (currentConfig.isVerboseLogging()) {
                logToConsole("Message", message.getUser() + ": " + message.getContent());
            }

            StructuredMessage responseMsg = null;

            if ("message".equals(message.getCommand())) {
                responseMsg = new StructuredMessage(
                        "Server",
                        "response",
                        "Message reçu",
                        HttpStatusCode.OK
                );

                String broadcastMsg = MessageParser.formatMessage(
                        new StructuredMessage(message.getUser(), "message", message.getContent(), HttpStatusCode.OK),
                        currentConfig.getMessageFormat()
                );

                for (ClientConnection otherClient : server.getConnectedClients()) {
                    if (!otherClient.getId().equals(client.getId())) {
                        server.sendMessage(otherClient, broadcastMsg);
                    }
                }

            } else if ("login".equals(message.getCommand())) {
                if (server.getConnectedClientsCount() >= currentConfig.getMaxConnections()) {
                    responseMsg = new StructuredMessage(
                            "Server",
                            "error",
                            "Nombre maximum de connexions atteint",
                            HttpStatusCode.TOO_MANY_REQUESTS
                    );
                } else {
                    client.setClientInfo(message.getUser());
                    client.setAuthenticated(true);
                    responseMsg = new StructuredMessage(
                            "Server",
                            "response",
                            "Authentification réussie",
                            HttpStatusCode.CREATED
                    );
                }

            } else if ("broadcast".equals(message.getCommand())) {
                if (message.getContent() == null || message.getContent().trim().isEmpty()) {
                    responseMsg = new StructuredMessage(
                            "Server",
                            "error",
                            "Message vide",
                            HttpStatusCode.BAD_REQUEST
                    );
                } else {
                    responseMsg = new StructuredMessage(
                            "Server",
                            "response",
                            "Message diffusé à tous les utilisateurs",
                            HttpStatusCode.ACCEPTED
                    );

                    String broadcastMsg = MessageParser.formatMessage(
                            new StructuredMessage(message.getUser(), "message",
                                    "[BROADCAST] " + message.getContent(), HttpStatusCode.OK),
                            currentConfig.getMessageFormat()
                    );
                    server.broadcastMessage(broadcastMsg);
                }

            } else if ("pm".equals(message.getCommand())) {
                String[] parts = message.getContent().split(" ", 2);
                if (parts.length == 2) {
                    String targetUser = parts[0];
                    String privateMsg = parts[1];

                    boolean found = false;
                    for (ClientConnection target : server.getConnectedClients()) {
                        if (target.getClientInfo().equals(targetUser)) {
                            responseMsg = new StructuredMessage(
                                    "Server",
                                    "response",
                                    "Message privé envoyé à " + targetUser,
                                    HttpStatusCode.OK
                            );

                            String pmMsg = MessageParser.formatMessage(
                                    new StructuredMessage(message.getUser(), "pm",
                                            "[PRIVÉ] " + privateMsg, HttpStatusCode.OK),
                                    currentConfig.getMessageFormat()
                            );
                            server.sendMessage(target, pmMsg);
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        responseMsg = new StructuredMessage(
                                "Server",
                                "error",
                                "Utilisateur " + targetUser + " non trouvé",
                                HttpStatusCode.NOT_FOUND
                        );
                    }
                } else {
                    responseMsg = new StructuredMessage(
                            "Server",
                            "error",
                            "Format incorrect: /pm user message",
                            HttpStatusCode.BAD_REQUEST
                    );
                }

            } else if ("users".equals(message.getCommand())) {
                StringBuilder userList = new StringBuilder("Utilisateurs connectés:\n");
                for (ClientConnection connectedClient : server.getConnectedClients()) {
                    userList.append(" - ").append(connectedClient.getClientInfo())
                            .append(" (").append(connectedClient.getAddress()).append(")\n");
                }

                responseMsg = new StructuredMessage(
                        "Server",
                        "response",
                        userList.toString(),
                        HttpStatusCode.OK
                );

            } else if ("logout".equals(message.getCommand())) {
                responseMsg = new StructuredMessage(
                        "Server",
                        "response",
                        "Déconnexion réussie",
                        HttpStatusCode.OK
                );
                server.disconnectClient(client, "Déconnexion utilisateur");

            } else {
                responseMsg = new StructuredMessage(
                        "Server",
                        "error",
                        "Commande non implémentée: " + message.getCommand(),
                        HttpStatusCode.NOT_IMPLEMENTED
                );
            }

            String formattedResponse = MessageParser.formatMessage(responseMsg, currentConfig.getMessageFormat());
            server.sendMessage(client, formattedResponse);

        } catch (MessageParseException e) {
            try {
                StructuredMessage errorMsg = new StructuredMessage(
                        "Server",
                        "error",
                        "Format de message non supporté: " + e.getMessage(),
                        HttpStatusCode.BAD_REQUEST
                );
                errorMsg.addMetadata("expectedFormat", currentConfig.getMessageFormat().toString());

                String formattedError = MessageParser.formatMessage(errorMsg, currentConfig.getMessageFormat());
                server.sendMessage(client, formattedError);
            } catch (MessageParseException e2) {
                server.sendMessage(client, "400 Bad Request: Format de message invalide");
            }
        }
    }


    @FXML
    private void handleSaveConfig(ActionEvent event) {
        try {
            ServerConfig config = new ServerConfig();

            config.setHostname(hostnameField.getText());
            config.setPort(Integer.parseInt(portField.getText()));

            ProtocolType protocol = ProtocolType.valueOf(protocolComboBox.getValue());
            config.setProtocol(protocol);

            MessageFormat format = MessageFormat.valueOf(formatComboBox.getValue());
            config.setMessageFormat(format);

            config.setMaxConnections(maxConnectionsSpinner.getValue());
            config.setTimeout(timeoutSpinner.getValue());
            config.setVerboseLogging(verboseLoggingCheck.isSelected());
            config.setCustomHeader(customHeaderArea.getText());

            server.setConfig(config);
            currentConfig = config;

            logToConsole("Configuration", "Configuration sauvegardée avec succès");
            showAlert("Succès", "Configuration sauvegardée", Alert.AlertType.INFORMATION);

        } catch (Exception e) {
            logToConsole("ERREUR", "Erreur de configuration: " + e.getMessage());
            showAlert("Erreur", "Configuration invalide: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleLoadConfig(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Charger la configuration");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers JSON", "*.json")
        );

        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try {
                ServerConfig config = ConfigLoader.loadConfigFromFile(file.getAbsolutePath());
                server.setConfig(config);
                currentConfig = config;
                updateConfigurationDisplay();
                logToConsole("Configuration", "Configuration chargée depuis: " + file.getAbsolutePath());
                showAlert("Succès", "Configuration chargée avec succès", Alert.AlertType.INFORMATION);
            } catch (Exception e) {
                logToConsole("ERREUR", "Erreur de chargement: " + e.getMessage());
                showAlert("Erreur", "Erreur de chargement: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    private void handleResetConfig(ActionEvent event) {
        try {
            hostnameField.setText(getLocalIpAddress());
            portField.setText("9090");
            protocolComboBox.setValue("TCP");
            formatComboBox.setValue("JSON");
            maxConnectionsSpinner.getValueFactory().setValue(10);
            timeoutSpinner.getValueFactory().setValue(30000);
            verboseLoggingCheck.setSelected(true);
            customHeaderArea.setText("X-Server-Info: JavaServ/1.0");

            logToConsole("Configuration", "Configuration réinitialisée aux valeurs par défaut");
        } catch (Exception e) {
            logToConsole("ERREUR", "Erreur de réinitialisation: " + e.getMessage());
        }
    }

    @FXML
    private void handleStartServer(ActionEvent event) {
        if (isServerRunning) {
            showAlert("Information", "Serveur déjà en cours d'exécution", Alert.AlertType.INFORMATION);
            return;
        }

        Thread serverThread = new Thread(() -> {
            try {
                Platform.runLater(() -> {
                    logToConsole("Configuration", "Démarrage du serveur avec:");
                    logToConsole("Configuration", "  Hostname: " + currentConfig.getHostname());
                    logToConsole("Configuration", "  Port: " + currentConfig.getPort());
                    logToConsole("Configuration", "  Protocole: " + currentConfig.getProtocol());
                });

                server.start();
                isServerRunning = true;
                serverStartTime = System.currentTimeMillis();

                Platform.runLater(() -> {
                    updateServerStatus(true);
                    startUptimeTimer();
                    logToConsole("Système", "✅ Serveur démarré avec succès sur " +
                            currentConfig.getHostname() + ":" + currentConfig.getPort());
                    logToConsole("Système", "Protocole: " + currentConfig.getProtocol().getFullName());
                    logToConsole("Système", "Format: " + currentConfig.getMessageFormat());
                    logToConsole("Système", "En attente de connexions clients...");
                });

            } catch (ServerException e) {
                Platform.runLater(() -> {
                    logToConsole("ERREUR", "❌ Erreur de démarrage: " + e.getMessage());
                    showAlert("Erreur", "Erreur de démarrage: " + e.getMessage(), Alert.AlertType.ERROR);
                    isServerRunning = false;
                    updateServerStatus(false);
                });
            }
        });

        serverThread.setDaemon(true);
        serverThread.setName("Server-Start-Thread");
        serverThread.start();
    }

    @FXML
    private void handleStopServer(ActionEvent event) {
        if (!isServerRunning) {
            showAlert("Information", "Serveur non démarré", Alert.AlertType.INFORMATION);
            return;
        }

        server.stop();
        isServerRunning = false;

        updateServerStatus(false);
        logToConsole("Système", "🛑 Serveur arrêté");
    }

    @FXML
    private void handleRestartServer(ActionEvent event) {
        if (!isServerRunning) {
            showAlert("Information", "Serveur non démarré", Alert.AlertType.INFORMATION);
            return;
        }

        try {
            server.restart();
            serverStartTime = System.currentTimeMillis();

            logToConsole("Système", "🔄 Serveur redémarré");

        } catch (ServerException e) {
            logToConsole("ERREUR", "Erreur de redémarrage: " + e.getMessage());
            showAlert("Erreur", "Erreur de redémarrage: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleDisconnectClient(ActionEvent event) {
        ClientConnection selected = clientsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            server.disconnectClient(selected, "Déconnexion par l'administrateur");
            logToConsole("Administration", "Client déconnecté: " + selected.getAddress());
        } else {
            showAlert("Information", "Aucun client sélectionné", Alert.AlertType.WARNING);
        }
    }

    @FXML
    private void handleBroadcast(ActionEvent event) {
        String message = broadcastMessageArea.getText().trim();
        if (message.isEmpty()) {
            showAlert("Information", "Veuillez entrer un message", Alert.AlertType.WARNING);
            return;
        }

        int sentCount = server.broadcastMessage(message);
        broadcastMessageArea.clear();

        logToConsole("Diffusion", "Message diffusé à " + sentCount + " client(s)");
        showAlert("Succès", "Message diffusé à " + sentCount + " client(s)", Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleClearLogs(ActionEvent event) {
        logs.clear();
        logToConsole("Système", "Logs effacés");
    }

    @FXML
    private void handleExportLogs(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Exporter les logs");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers texte", "*.txt")
        );
        fileChooser.setInitialFileName("server-logs-" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt");

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try (PrintWriter writer = new PrintWriter(file)) {
                for (LogEntry log : logs) {
                    writer.println(log.getTime() + " [" + log.getType() + "] " + log.getMessage());
                }
                logToConsole("Système", "Logs exportés vers: " + file.getAbsolutePath());
                showAlert("Succès", "Logs exportés avec succès", Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                logToConsole("ERREUR", "Erreur d'export: " + e.getMessage());
                showAlert("Erreur", "Erreur d'export: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    private void handleRefreshStats(ActionEvent event) {
        updateStatisticsDisplay();
        logToConsole("Système", "Statistiques actualisées");
    }

    @FXML
    private void handleSendCommand(ActionEvent event) {
        String command = commandField.getText().trim();
        if (command.isEmpty()) {
            return;
        }

        processConsoleCommand(command);
        commandField.clear();
    }


    private void updateConfigurationDisplay() {
        Platform.runLater(() -> {
            hostnameField.setText(currentConfig.getHostname());
            portField.setText(String.valueOf(currentConfig.getPort()));
            protocolComboBox.setValue(currentConfig.getProtocol().name());
            formatComboBox.setValue(currentConfig.getMessageFormat().name());
            maxConnectionsSpinner.getValueFactory().setValue(currentConfig.getMaxConnections());
            timeoutSpinner.getValueFactory().setValue(currentConfig.getTimeout());
            verboseLoggingCheck.setSelected(currentConfig.isVerboseLogging());
            customHeaderArea.setText(currentConfig.getCustomHeader());
        });
    }

    private void updateServerStatus(boolean running) {
        Platform.runLater(() -> {
            if (running) {
                serverStatusLabel.setText("EN COURS");
                serverStatusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");

                startServerBtn.setDisable(true);
                stopServerBtn.setDisable(false);
                restartServerBtn.setDisable(false);
            } else {
                serverStatusLabel.setText("ARRÊTÉ");
                serverStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");

                startServerBtn.setDisable(false);
                stopServerBtn.setDisable(true);
                restartServerBtn.setDisable(true);
            }
        });
    }

    private void updateConnectionsCount() {
        Platform.runLater(() -> {
            int count = connectedClients.size();
            connectionsCountLabel.setText(String.valueOf(count));
        });
    }

    private void updatePeakConnectionsDisplay() {
        Platform.runLater(() -> {
            peakConnectionsLabel.setText(String.valueOf(peakConnections.get()));
        });
    }

    private void updateStatisticsDisplay() {
        Platform.runLater(() -> {
            totalConnectionsLabel.setText(String.valueOf(totalConnections.get()));
            totalMessagesLabel.setText(String.valueOf(totalMessages.get()));
            peakConnectionsLabel.setText(String.valueOf(peakConnections.get()));
        });
    }

    private void startUptimeTimer() {
        Thread uptimeThread = new Thread(() -> {
            while (isServerRunning) {
                Platform.runLater(() -> {
                    long uptime = System.currentTimeMillis() - serverStartTime;
                    uptimeLabel.setText(formatDuration(uptime));
                });

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        uptimeThread.setDaemon(true);
        uptimeThread.start();
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;

        seconds %= 60;
        minutes %= 60;

        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private void addConnectionToChart() {
        Platform.runLater(() -> {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            int count = connectedClients.size();

            if (connectionsSeries.getData().size() > 50) {
                connectionsSeries.getData().remove(0);
            }

            connectionsSeries.getData().add(new XYChart.Data<>(time, count));
        });
    }

    private void addMessageToChart() {
        Platform.runLater(() -> {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

            if (messagesSeries.getData().size() > 50) {
                messagesSeries.getData().remove(0);
            }

            int lastValue = messagesSeries.getData().isEmpty() ? 0 :
                    messagesSeries.getData().get(messagesSeries.getData().size() - 1).getYValue().intValue();

            messagesSeries.getData().add(new XYChart.Data<>(time, lastValue + 1));
        });
    }

    private void logToConsole(String type, String message) {
        Platform.runLater(() -> {
            String timestamp = LocalDateTime.now().format(DATE_TIME_FORMATTER);
            LogEntry log = new LogEntry(timestamp, type, message, "INFO");
            logs.add(log);

            if (logs.size() > 1000) {
                logs.remove(0, 100);
            }

            consoleArea.appendText("[" + timestamp + "] [" + type + "] " + message + "\n");
            consoleArea.setScrollTop(Double.MAX_VALUE);
        });
    }

    private void processConsoleCommand(String command) {
        logToConsole("Commande", "> " + command);

        switch (command.toLowerCase()) {
            case "help":
                showConsoleHelp();
                break;
            case "status":
                showServerStatus();
                break;
            case "clients":
                showConnectedClients();
                break;
            case "clear":
                consoleArea.clear();
                break;
            case "config":
                showCurrentConfig();
                break;
            case "stats":
                showStatistics();
                break;
            case "start":
                handleStartServer(null);
                break;
            case "stop":
                handleStopServer(null);
                break;
            case "restart":
                handleRestartServer(null);
                break;
            default:
                logToConsole("ERREUR", "Commande inconnue: " + command);
                showConsoleHelp();
        }
    }

    private void showConsoleHelp() {
        String help = """
            Commandes disponibles:
              help     - Afficher cette aide
              status   - Afficher le statut du serveur
              clients  - Lister les clients connectés
              config   - Afficher la configuration actuelle
              stats    - Afficher les statistiques
              start    - Démarrer le serveur
              stop     - Arrêter le serveur
              restart  - Redémarrer le serveur
              clear    - Effacer la console
            """;
        logToConsole("Aide", help);
    }

    private void showServerStatus() {
        String status = "Statut serveur:\n" +
                "  En cours: " + isServerRunning + "\n" +
                "  Clients: " + connectedClients.size() + "\n" +
                "  Messages: " + totalMessages.get() + "\n" +
                "  Uptime: " + (isServerRunning ? formatDuration(System.currentTimeMillis() - serverStartTime) : "00:00:00");
        logToConsole("Statut", status);
    }

    private void showConnectedClients() {
        if (connectedClients.isEmpty()) {
            logToConsole("Clients", "Aucun client connecté");
            return;
        }

        StringBuilder sb = new StringBuilder("Clients connectés (" + connectedClients.size() + "):\n");
        for (ClientConnection client : connectedClients) {
            sb.append("  - ").append(client.getClientInfo())
                    .append(" (").append(client.getAddress()).append(") - ")
                    .append(client.isAuthenticated() ? "Authentifié" : "Non authentifié")
                    .append("\n");
        }
        logToConsole("Clients", sb.toString());
    }

    private void showCurrentConfig() {
        String config = "Configuration actuelle:\n" +
                "  Hostname: " + currentConfig.getHostname() + "\n" +
                "  Port: " + currentConfig.getPort() + "\n" +
                "  Protocole: " + currentConfig.getProtocol() + "\n" +
                "  Format: " + currentConfig.getMessageFormat() + "\n" +
                "  Connexions max: " + currentConfig.getMaxConnections() + "\n" +
                "  Timeout: " + currentConfig.getTimeout() + "ms\n" +
                "  Logging verbeux: " + currentConfig.isVerboseLogging();
        logToConsole("Configuration", config);
    }

    private void showStatistics() {
        String stats = "Statistiques:\n" +
                "  Connexions totales: " + totalConnections.get() + "\n" +
                "  Messages totaux: " + totalMessages.get() + "\n" +
                "  Pic de connexions: " + peakConnections.get() + "\n" +
                "  Uptime: " + (isServerRunning ? formatDuration(System.currentTimeMillis() - serverStartTime) : "00:00:00");
        logToConsole("Statistiques", stats);
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private String getLocalIpAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return "127.0.0.1";
        }
    }
}