package com.speedshare;

public class App {
    public static void main(String[] args) {
        int port = 5000;

        // 1. Démarrer le serveur en arrière-plan
        new Thread(() -> {
            new FileServer().start(port);
        }).start();

        // 2. Attendre une seconde que le serveur soit prêt
        try { Thread.sleep(1000); } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 3. Envoyer un fichier
        System.out.println("CLIENT : Tentative d'envoi...");
        
        // Ajout du 4ème argument : une fonction lambda pour afficher la progression en console
        new FileClient().sendFile("localhost", port, "pom.xml", progress -> {
            if (progress == -1.0) {
                System.out.println("CLIENT : Le transfert a été REFUSÉ.");
            } else {
                System.out.printf("CLIENT : Progression : %.0f%%\n", progress * 100);
            }
        });

        try { Thread.sleep(2000); } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Fin du test.");
    }
}