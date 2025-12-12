package info.prog.serveur.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Enumeration;
import java.util.Objects;

public class MainApp extends Application {

    public void start(Stage primaryStage) throws Exception {
        System.out.println("Trying to load FXML...");

        URL url = getClass().getResource("/info/prog/serveur/ui/ServerUI.fxml");
        if (url == null) {
            System.err.println("FXML not found at: /info/prog/serveur/ui/ServerUI.fxml");

            System.err.println("Trying alternative paths...");
            System.err.println("Path 1: " + getClass().getResource("ServerUI.fxml"));
            System.err.println("Path 2: " + getClass().getResource("/ServerUI.fxml"));
            System.err.println("Path 3: " + getClass().getResource("ui/ServerUI.fxml"));
            System.err.println("Path 4: " + getClass().getResource("/ui/ServerUI.fxml"));

            System.err.println("Available resources in package:");
            try {
                Enumeration<URL> resources = getClass().getClassLoader().getResources("info/prog/serveur/ui/");
                while (resources.hasMoreElements()) {
                    System.err.println("Found: " + resources.nextElement());
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            throw new RuntimeException("FXML file not found");
        }

        Parent root = FXMLLoader.load(url);
        primaryStage.setTitle("JavaServ - Serveur de Chat");
        primaryStage.setScene(new Scene(root, 1000, 700));
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}