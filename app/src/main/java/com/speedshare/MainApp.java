package com.speedshare;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;

public class MainApp extends Application {
    private ListView<String> deviceList = new ListView<>();
    private DiscoveryService discoveryService = new DiscoveryService();
    private ProgressBar progressBar = new ProgressBar(0); // Nouvelle barre !

    @Override
    public void start(Stage primaryStage) {
        
        primaryStage.setTitle("SpeedShare - Transfert avec progression");

        Label titleLabel = new Label("Appareils détectés :");
        progressBar.setPrefWidth(350);
        progressBar.setStyle("-fx-accent: #27ae60;"); // Une jolie couleur verte

        Button sendButton = new Button("📤 Envoyer le fichier");
        Button receiveButton = new Button("📥 Me rendre visible");
        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(120);

        VBox layout = new VBox(15, titleLabel, deviceList, progressBar, sendButton, receiveButton, logArea);
        layout.setPadding(new Insets(20));
        layout.setAlignment(Pos.CENTER);

        // --- LOGIQUE ---

        discoveryService.listenForServers(ip -> {
            Platform.runLater(() -> {
                if (!deviceList.getItems().contains(ip)) deviceList.getItems().add(ip);
            });
        });

        receiveButton.setOnAction(e -> {
            discoveryService.announcePresence();
            
            // On crée une NOUVELLE instance à chaque clic pour être sûr
            Thread serverThread = new Thread(() -> {
                try {
                    new FileServer().start(5000);
                } catch (Exception ex) {
                    Platform.runLater(() -> logArea.appendText("[ERREUR] Port déjà utilisé ?\n"));
                }
            });
            serverThread.setDaemon(true); // Ferme le thread automatiquement si l'app s'arrête
            serverThread.start();
            
            logArea.appendText("[INFO] Mode réception activé.\n");
            receiveButton.setDisable(true);
        });

        sendButton.setOnAction(e -> {
            String selectedItem = deviceList.getSelectionModel().getSelectedItem();
            if (selectedItem == null) return;

            // Extraction de l'IP entre les parenthèses
            String targetIP = selectedItem.substring(selectedItem.indexOf("(") + 1, selectedItem.indexOf(")"));

            FileChooser fileChooser = new FileChooser();
            File file = fileChooser.showOpenDialog(primaryStage);
            
            if (file != null) {
                logArea.appendText("[CLIENT] Envoi vers " + targetIP + "...\n");
                new Thread(() -> {
                    // On passe le calcul de progression à la barre
                    new FileClient().sendFile(targetIP, 5000, file.getAbsolutePath(), p -> {
                        Platform.runLater(() -> progressBar.setProgress(p));
                    });
                    Platform.runLater(() -> logArea.appendText("[SUCCÈS] Transfert fini.\n"));
                }).start();
            }
        });

        primaryStage.setOnCloseRequest(event -> {
            System.out.println("Fermeture en cours...");
            System.exit(0); // Tue proprement tous les threads (serveur, discovery, etc.)
        });

        primaryStage.setScene(new Scene(layout, 400, 550));
        primaryStage.show();
    }

    public static void main(String[] args) { launch(args); }
}