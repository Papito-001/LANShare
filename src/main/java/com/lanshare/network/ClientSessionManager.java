
package com.lanshare.network;

import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientSessionManager {

    private final String host;
    private final int port;

    private Socket socket;
    private ClientConnection connection;

    private final AtomicBoolean connected = new AtomicBoolean(false);

    public ClientSessionManager(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public synchronized void connect() throws IOException {

        if (connected.get()) {
            return;
        }

        socket = new Socket(host, port);
        connection = new ClientConnection(socket);

        connected.set(true);

        System.out.println("Connected to LANShare Classroom server.");
    }

    public synchronized NetworkMessage sendRequest(
            NetworkMessage request) throws IOException {

        if (!connected.get() || connection == null) {
            throw new IOException("Not connected to the classroom server.");
        }

        connection.send(request);

        return connection.receive();
    }

    public synchronized void disconnect() {

        connected.set(false);

        if (connection != null) {
            connection.close();
            connection = null;
        }

        socket = null;

        System.out.println("Disconnected from LANShare Classroom server.");
    }

    public boolean isConnected() {
        return connected.get()
                && connection != null
                && connection.isConnected();
    }
}
