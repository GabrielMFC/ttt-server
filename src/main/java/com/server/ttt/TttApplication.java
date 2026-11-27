package com.server.ttt;

import com.server.ttt.game.GameBoard;
import com.server.ttt.game.GameEngine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TttApplication {

    private static final int PORT = 8080;
    private static final Object GAME_LOCK = new Object();

    private static final ClientHandler[] players = new ClientHandler[2];

    private static final GameEngine engine =
        new GameEngine(new GameBoard());

    public static void main(String[] args) {

        try (ServerSocket server = new ServerSocket(PORT)) {

            System.out.println("Servidor iniciado!");
            System.out.println("Escutando na porta: " + PORT);

            while (true) {
                Socket socket = server.accept();

                ClientHandler handler = new ClientHandler(socket);

                Thread thread = new Thread(handler);
                thread.setName("GameClient-Handler");
                thread.start();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void register(ClientHandler client) {

        synchronized (GAME_LOCK) {

            if (players[0] == null) {
                players[0] = client;
                client.player = GameBoard.CIRCLE;

            } else if (players[1] == null) {
                players[1] = client;
                client.player = GameBoard.X;

            } else {
                client.send("FULL");
                client.close();
                return;
            }

            client.registered = true;

            client.send("WELCOME|" + client.player);

            System.out.println(
                "Jogador conectado: " + client.player
            );

            if (players[0] != null && players[1] != null) {
                broadcast("START");
                broadcastState();
            } else {
                client.send("WAITING");
            }
        }
    }

    private static void handleMessage(
            ClientHandler client,
            String message
    ) {

        synchronized (GAME_LOCK) {

            if (!client.registered) {
                return;
            }

            if (message.startsWith("MOVE|")) {

                if (players[0] == null || players[1] == null) {
                    client.send("ERROR|WAITING_FOR_PLAYER");
                    return;
                }

                String[] parts = message.split("\\|");

                if (parts.length != 3) {
                    client.send("ERROR|INVALID_MOVE_FORMAT");
                    return;
                }

                try {
                    int row = Integer.parseInt(parts[1]);
                    int col = Integer.parseInt(parts[2]);

                    if (client.player != engine.getCurrentPlayer()) {
                        client.send("ERROR|NOT_YOUR_TURN");
                        return;
                    }

                    if (!engine.play(row, col)) {
                        client.send("ERROR|INVALID_MOVE");
                        return;
                    }

                    broadcastState();

                } catch (NumberFormatException e) {
                    client.send("ERROR|INVALID_COORDINATES");
                }

            } else if ("RESTART".equals(message)) {

                if (!engine.isGameOver()) {
                    client.send("ERROR|GAME_NOT_OVER");
                    return;
                }

                engine.restart();
                broadcastState();

            } else {
                client.send("ERROR|UNKNOWN_COMMAND");
            }
        }
    }

    private static void broadcast(String message) {
        for (ClientHandler player : players) {
            if (player != null) {
                player.send(message);
            }
        }
    }

    private static void broadcastState() {

        GameBoard board = engine.getBoard();

        StringBuilder cells = new StringBuilder();

        for (int row = 0; row < GameBoard.SIZE; row++) {
            for (int col = 0; col < GameBoard.SIZE; col++) {

                if (cells.length() > 0) {
                    cells.append(",");
                }

                cells.append(board.getCell(row, col));
            }
        }

        String message = "STATE|"
            + engine.getCurrentPlayer() + "|"
            + engine.getWinner() + "|"
            + engine.isGameOver() + "|"
            + cells;

        broadcast(message);
    }

    private static void disconnect(ClientHandler client) {

        synchronized (GAME_LOCK) {

            if (!client.registered) {
                return;
            }

            client.registered = false;

            System.out.println(
                "Jogador " + client.player + " desconectado."
            );

            if (players[0] == client) {
                players[0] = null;
            }

            if (players[1] == client) {
                players[1] = null;
            }

            engine.restart();

            if (players[0] == null && players[1] != null) {
                players[0] = players[1];
                players[1] = null;

                players[0].player = GameBoard.CIRCLE;
                players[0].send("WELCOME|" + GameBoard.CIRCLE);
            }

            broadcast("WAITING");
        }
    }

    private static class ClientHandler implements Runnable {

        private final Socket socket;

        private PrintWriter writer;

        private volatile int player = 0;
        private volatile boolean registered = false;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {

            try (
                socket;
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                    )
                )
            ) {

                writer = new PrintWriter(
                    socket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8
                );

                register(this);

                if (!registered) {
                    return;
                }

                String message;

                while ((message = reader.readLine()) != null) {
                    handleMessage(this, message);
                }

            } catch (IOException e) {
                System.err.println(
                    "Conexão encerrada: " + e.getMessage()
                );
            } finally {
                disconnect(this);
            }
        }

        synchronized void send(String message) {
            if (writer != null) {
                writer.println(message);
            }
        }

        void close() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
