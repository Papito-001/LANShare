
package com.lanshare.network;

import com.lanshare.services.AuthenticationService;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClassroomServer {

    private final int port;
    private final AuthenticationService authenticationService;
    private final RequestDispatcher requestDispatcher;

    private final ExecutorService clientPool =
            Executors.newCachedThreadPool();

    private ServerSocket serverSocket;
    private volatile boolean running;

    public ClassroomServer(
            int port,
            AuthenticationService authenticationService,
            RequestDispatcher requestDispatcher) {

        this.port = port;
        this.authenticationService = authenticationService;
        this.requestDispatcher = requestDispatcher;
    }

    public void start() throws IOException {

        if (running) {
            return;
        }

        serverSocket = new ServerSocket(port);
        running = true;

        System.out.println(
                "LANShare Classroom server started on port " + port
        );

        try {
            while (running) {
                Socket socket = serverSocket.accept();

                ClientConnection connection =
                        new ClientConnection(socket);

                ClientHandler handler = new ClientHandler(
                        connection,
                        authenticationService,
                        requestDispatcher
                );

                clientPool.execute(handler);
            }

        } finally {
            stop();
        }
    }

    public synchronized void stop() {

        running = false;

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException exception) {
            System.err.println(
                    "Error closing server socket: "
                            + exception.getMessage()
            );
        }

        clientPool.shutdownNow();

        System.out.println("LANShare Classroom server stopped.");
    }

    public boolean isRunning() {
        return running;
    }
}
