
package com.server.ttt;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class TttApplication {

    public static void main(String[] args) {

        int port = 8080;

        try (ServerSocket server = new ServerSocket(port)) {

            System.out.println("Servidor iniciado!");
            System.out.println("Escutando na porta: " + port);

            while (true) {
                Socket client = server.accept();

                System.out.println("Cliente conectado!");
                System.out.println("IP: " + client.getInetAddress());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
