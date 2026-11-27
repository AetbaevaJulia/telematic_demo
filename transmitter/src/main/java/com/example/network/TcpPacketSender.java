package com.example.network;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TcpPacketSender implements AutoCloseable {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int SO_TIMEOUT_MS = 5000;

    private final Config recipient;
    private Socket socket;
    private BufferedOutputStream out;

    public TcpPacketSender(Config recipient) {
        this.recipient = recipient;
    }

    public synchronized void sendPackets(List<String> packets) throws IOException {
        if (packets == null || packets.isEmpty()) {
            return;
        }

        ensureConnected();

        try {
            for (String packet : packets) {
                out.write(packet.getBytes(StandardCharsets.UTF_8));
            }
            out.flush();
        } catch (IOException e) {
            closeQuietly();
            ensureConnected();
            for (String packet : packets) {
                out.write(packet.getBytes(StandardCharsets.UTF_8));
            }
            out.flush();
        }
    }

    private void ensureConnected() throws IOException {
        if (socket != null && socket.isConnected() && !socket.isClosed()) {
            return;
        }
        closeQuietly();

        Socket newSocket = new Socket();
        newSocket.setKeepAlive(true);
        newSocket.setTcpNoDelay(true);
        newSocket.setSoTimeout(SO_TIMEOUT_MS);
        newSocket.connect(new InetSocketAddress(recipient.host(), recipient.port()), CONNECT_TIMEOUT_MS);

        this.socket = newSocket;
        this.out = new BufferedOutputStream(newSocket.getOutputStream());
    }

    private void closeQuietly() {
        if (out != null) {
            try {
                out.close();
            } catch (IOException ignored) {
            }
            out = null;
        }
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            socket = null;
        }
    }

    @Override
    public synchronized void close() {
        closeQuietly();
    }
}