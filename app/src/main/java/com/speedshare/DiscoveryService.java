package com.speedshare;

import java.net.*;
import java.util.function.Consumer;

public class DiscoveryService {
    private static final String MULTICAST_GROUP = "230.0.0.1";
    private static final int PORT = 4446;
    private boolean running = true;

    // Envoie un signal pour dire "Je suis un serveur SpeedShare"
    public void announcePresence() {
        new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket()) {
                // On récupère le nom du PC pour un affichage plus convivial
                String computerName = InetAddress.getLocalHost().getHostName();
                String message = "SPEEDSHARE_SERVER|" + computerName;
                
                byte[] buffer = message.getBytes();
                InetAddress group = InetAddress.getByName(MULTICAST_GROUP);

                System.out.println("[DISCOVERY] Annonce de présence lancée sous le nom : " + computerName);

                while (running) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length, group, PORT);
                    socket.send(packet);
                    Thread.sleep(3000); // Annonce toutes les 3 secondes
                }
            } catch (Exception e) {
                System.err.println("[ERREUR ANNONCE] " + e.getMessage());
            }
        }).start();
    }

    // Écoute les autres serveurs sur le réseau
    public void listenForServers(Consumer<String> onServerFound) {
        new Thread(() -> {
            try (MulticastSocket socket = new MulticastSocket(PORT)) {
                InetAddress group = InetAddress.getByName(MULTICAST_GROUP);
                
                // --- CORRECTION LIGNE SOULIGNÉE EN ROUGE ---
                // Nouvelle méthode pour rejoindre un groupe (Java 17+)
                InetSocketAddress groupAddress = new InetSocketAddress(group, PORT);
                // On récupère l'interface réseau par défaut
                NetworkInterface netIf = NetworkInterface.getByInetAddress(InetAddress.getLocalHost());
                
                // Si l'interface locale ne fonctionne pas, on laisse le système choisir (null)
                socket.joinGroup(groupAddress, netIf);
                // -------------------------------------------

                byte[] buffer = new byte[256];
                System.out.println("[DISCOVERY] Écoute des autres appareils sur le réseau...");

                while (running) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    
                    String received = new String(packet.getData(), 0, packet.getLength());
                    
                    if (received.startsWith("SPEEDSHARE_SERVER|")) {
                        // On découpe le message pour extraire le nom
                        String[] parts = received.split("\\|");
                        if (parts.length > 1) {
                            String serverName = parts[1];
                            String serverIP = packet.getAddress().getHostAddress();
                            
                            // On renvoie le format "Nom (IP)" à l'interface graphique
                            onServerFound.accept(serverName + " (" + serverIP + ")");
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("[ERREUR ÉCOUTE] " + e.getMessage());
            }
        }).start();
    }

    public void stop() {
        this.running = false;
    }
}