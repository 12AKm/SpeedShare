package com.speedshare;

import java.io.*;
import java.net.*;
import java.util.function.Consumer;

public class FileClient {
    public void sendFile(String host, int port, String filePath, Consumer<Double> onProgress) {
        File file = new File(filePath);
        long fileSize = file.length();
        
        // On utilise un bloc try-with-resources pour fermer proprement les flux
        try (Socket socket = new Socket(host, port);
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             DataInputStream dis = new DataInputStream(socket.getInputStream()); // Nouveau : pour lire la réponse
             FileInputStream fis = new FileInputStream(file)) {

            // 1. Envoyer l'intention (Nom et Taille)
            dos.writeUTF(file.getName());
            dos.writeLong(fileSize);
            dos.flush(); // On s'assure que les infos partent tout de suite

            // 2. Attendre l'autorisation du serveur (Bloquant)
            System.out.println("CLIENT : Attente de l'autorisation du destinataire...");
            boolean accepted = dis.readBoolean(); 

            if (accepted) {
                System.out.println("CLIENT : Autorisation reçue, début de l'envoi.");
                byte[] buffer = new byte[4096];
                int read;
                long totalSent = 0;

                while ((read = fis.read(buffer)) != -1) {
                    dos.write(buffer, 0, read);
                    totalSent += read;
                    
                    // Mise à jour de la barre de progression
                    double progress = (double) totalSent / fileSize;
                    if (onProgress != null) {
                        onProgress.accept(progress);
                    }
                }
                System.out.println("CLIENT : Transfert terminé avec succès.");
            } else {
                System.out.println("CLIENT : Le transfert a été refusé par le destinataire.");
                // Optionnel : on peut informer l'UI ici aussi via un autre callback
                if (onProgress != null) onProgress.accept(-1.0); // Code spécial pour "Refusé"
            }

        } catch (IOException e) {
            System.err.println("CLIENT : Erreur lors de la connexion - " + e.getMessage());
        }
    }
}