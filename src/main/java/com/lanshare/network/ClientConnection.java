
package com.lanshare.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientConnection implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream input;
    private final DataOutputStream output;
    private final NetworkMessageCodec codec;

    private final AtomicBoolean connected = new AtomicBoolean(true);

    public ClientConnection(Socket socket) throws IOException {

        this.socket = socket;
        this.input = new DataInputStream(socket.getInputStream());
        this.output = new DataOutputStream(socket.getOutputStream());
        this.codec = new NetworkMessageCodec();
    }

    public NetworkMessage receive() throws IOException {

        if (!connected.get()) {
            throw new IOException("Connection is closed.");
        }

        return codec.readMessage(input);
    }

    public synchronized void send(NetworkMessage message)
            throws IOException {

        if (!connected.get()) {
            throw new IOException("Connection is closed.");
        }

        codec.writeMessage(output, message);
    }

    public boolean isConnected() {
        return connected.get()
                && !socket.isClosed()
                && socket.isConnected();
    }

    public String getRemoteAddress() {
        return socket.getRemoteSocketAddress().toString();
    }

    @Override
    public void close() {

        if (connected.compareAndSet(true, false)) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Connection is already being closed.
            }
        }
    }
}
