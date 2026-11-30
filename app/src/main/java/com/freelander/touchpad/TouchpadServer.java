package com.freelander.touchpad;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/** Small TCP server on the tablet. The Windows PC connects through adb forward. */
public final class TouchpadServer {
    public static final int PORT = 8766;

    public interface StatusListener {
        void onStatus(String message, boolean connected);
    }

    private final StatusListener listener;
    private volatile boolean running;
    private volatile ServerSocket serverSocket;
    private volatile Socket clientSocket;
    private BufferedWriter clientWriter;
    private Thread serverThread;

    public TouchpadServer(StatusListener listener) {
        this.listener = listener;
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        serverThread = new Thread(new Runnable() {
            @Override
            public void run() {
                runServer();
            }
        }, "Touchpad-TCP-Server");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    private void runServer() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress("127.0.0.1", PORT));
            notifyStatus("Ожидаем подключение с ПК", false);

            while (running) {
                Socket socket = null;
                try {
                    socket = serverSocket.accept();
                    socket.setTcpNoDelay(true);
                    socket.setKeepAlive(true);
                    BufferedWriter writer = new BufferedWriter(
                            new OutputStreamWriter(socket.getOutputStream(), "UTF-8"));
                    synchronized (this) {
                        clientSocket = socket;
                        clientWriter = writer;
                    }
                    notifyStatus("Подключено к ПК", true);

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(socket.getInputStream(), "UTF-8"));
                    String line;
                    while (running && (line = reader.readLine()) != null) {
                        if ("PING".equals(line)) {
                            sendLine("PONG");
                        }
                    }
                } catch (IOException e) {
                    if (running) {
                        // The client may have closed the connection. Return to accept().
                    }
                } finally {
                    synchronized (this) {
                        if (clientSocket == socket) {
                            clientSocket = null;
                            clientWriter = null;
                        }
                    }
                    closeQuietly(socket);
                    if (running) notifyStatus("Ожидаем подключение с ПК", false);
                }
            }
        } catch (IOException e) {
            if (running) notifyStatus("Ошибка сервера: " + e.getMessage(), false);
        } finally {
            closeQuietly(serverSocket);
            serverSocket = null;
        }
    }

    public void move(int dx, int dy) {
        if (dx == 0 && dy == 0) return;
        sendLine("M " + dx + " " + dy);
    }

    public void scroll(int delta) {
        if (delta == 0) return;
        sendLine("S " + delta);
    }

    public void button(int button, boolean down) {
        sendLine("B " + button + " " + (down ? 1 : 0));
    }

    /** Ctrl + mouse wheel: positive delta zooms in, negative zooms out. */
    public void zoom(int delta) {
        if (delta == 0) return;
        sendLine("Z " + delta);
    }

    /** Browser/document navigation: true = back, false = forward. */
    public void navigateBack(boolean back) {
        sendLine("N " + (back ? "BACK" : "FORWARD"));
    }

    /** Switch the active tab: true = next, false = previous. */
    public void switchTab(boolean next) {
        sendLine("T " + (next ? "NEXT" : "PREV"));
    }

    private synchronized void sendLine(String line) {
        if (clientWriter == null) return;
        try {
            clientWriter.write(line);
            clientWriter.newLine();
            clientWriter.flush();
        } catch (IOException e) {
            Socket oldSocket = clientSocket;
            clientSocket = null;
            clientWriter = null;
            closeQuietly(oldSocket);
            if (running) notifyStatus("Соединение потеряно, ждём переподключения", false);
        }
    }

    private void notifyStatus(final String message, final boolean connected) {
        if (listener != null) listener.onStatus(message, connected);
    }

    public synchronized void stop() {
        running = false;
        closeQuietly(clientSocket);
        closeQuietly(serverSocket);
        clientSocket = null;
        clientWriter = null;
        serverSocket = null;
    }

    private static void closeQuietly(Socket socket) {
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }

    private static void closeQuietly(ServerSocket socket) {
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }
}
