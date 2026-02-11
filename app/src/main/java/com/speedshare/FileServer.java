package com.speedshare;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.io.*;
import java.net.*;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileServer {

    public void start(int port) {
        // Le Try-with-resources garantit que le ServerSocket se ferme si on quitte
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            // Optionnel : permet de réutiliser le port immédiatement après un crash
            serverSocket.setReuseAddress(true);
            
            System.out.println("[SERVEUR] En attente sur le port " + port + "...");

            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Socket socket = serverSocket.accept();
                    System.out.println("[SERVEUR] Connexion reçue de : " + socket.getInetAddress());

                    DataInputStream dis = new DataInputStream(socket.getInputStream());
                    DataOutputStream dos = new DataOutputStream(socket.getOutputStream());

                    // 1. Lecture des infos du fichier
                    String fileName = dis.readUTF();
                    long fileSize = dis.readLong();

                    CountDownLatch latch = new CountDownLatch(1);
                    AtomicBoolean accepted = new AtomicBoolean(false);

                    // 2. Demande d'autorisation (Interface Graphique)
                    Platform.runLater(() -> {
                        try {
                            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                            alert.setTitle("SpeedShare - Demande entrante");
                            alert.setHeaderText("Nouveau fichier détecté");
                            alert.setContentText("Voulez-vous accepter '" + fileName + "' ?\n(Taille: " + (fileSize / 1024) + " Ko)");

                            // FORCE la fenêtre au premier plan
                            Stage stage = (Stage) alert.getDialogPane().getScene().getWindow();
                            stage.setAlwaysOnTop(true);
                            stage.requestFocus();

                            Optional<ButtonType> result = alert.showAndWait();
                            if (result.isPresent() && result.get() == ButtonType.OK) {
                                accepted.set(true);
                            }
                        } catch (Exception e) {
                            System.err.println("[ERREUR UI] Impossible d'afficher l'alerte : " + e.getMessage());
                        } finally {
                            latch.countDown(); // Libère le serveur quoi qu'il arrive
                        }
                    });

                    // Attente de la réponse utilisateur
                    latch.await();

                    // 3. Réponse au client
                    dos.writeBoolean(accepted.get());
                    dos.flush();

                    if (accepted.get()) {
                        System.out.println("[SERVEUR] Réception en cours...");
                        File file = new File("recu_" + fileName);
                        
                        try (FileOutputStream fos = new FileOutputStream(file)) {
                            byte[] buffer = new byte[8192];
                            int read;
                            long remaining = fileSize;
                            while (remaining > 0 && (read = dis.read(buffer, 0, (int) Math.min(buffer.length, remaining))) != -1) {
                                fos.write(buffer, 0, read);
                                remaining -= read;
                            }
                        }
                        System.out.println("[SUCCÈS] Fichier enregistré : " + file.getName());
                    } else {
                        System.out.println("[INFO] Transfert refusé.");
                    }

                    socket.close();

                } catch (Exception e) {
                    System.err.println("[ERREUR SESSION] " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[ERREUR CRITIQUE] Le serveur n'a pas pu démarrer : " + e.getMessage());
        }
    }
}