package com.example.website_maytinh.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/** TCP server: one bounded worker task per connection; no HTTP/session state shared. */
public final class StockTcpServer implements AutoCloseable {
    private final ServerSocket listener;
    private final ThreadPoolExecutor workers;
    private final Set<Socket> connections = ConcurrentHashMap.newKeySet();
    private final Function<String, String> lookup;
    private final Thread acceptThread;
    private volatile boolean running;

    public StockTcpServer(int port, Function<String, String> lookup) throws IOException {
        this.lookup = lookup;
        listener = new ServerSocket();
        // Internal TCP service: never expose inventory on all network interfaces.
        try {
            listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 32);
        } catch (IOException error) {
            listener.close();
            throw error;
        }
        AtomicInteger ids = new AtomicInteger();
        workers = new ThreadPoolExecutor(4, 4, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(16), task -> {
                    Thread thread = new Thread(task, "stock-worker-" + ids.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                }, new ThreadPoolExecutor.AbortPolicy());
        acceptThread = new Thread(this::acceptLoop, "stock-tcp-accept");
        acceptThread.setDaemon(true);
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        acceptThread.start();
    }

    public int port() { return listener.getLocalPort(); }
    public boolean isRunning() { return running; }
    public int workerCount() { return workers.getMaximumPoolSize(); }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = listener.accept();
                socket.setSoTimeout(3000);
                connections.add(socket);
                try {
                    workers.execute(() -> handle(socket)); // Runnable, chapter 4
                } catch (RejectedExecutionException full) {
                    connections.remove(socket);
                    socket.close(); // bounded admission; client receives connection failure
                }
            } catch (IOException error) {
                if (running) System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "TCP accept failed", error);
            }
        }
    }

    private void handle(Socket socket) {
        try (socket;
             DataInputStream input = new DataInputStream(socket.getInputStream());
             DataOutputStream output = new DataOutputStream(socket.getOutputStream())) {
            String command = readFrame(input, 128);
            String reply;
            boolean trace = command.startsWith("TRACE\t");
            if ((!trace && !command.startsWith("STOCK\t")) || command.substring(6).isBlank()
                    || command.substring(6).length() > 50 || command.substring(6).contains("\t")) {
                reply = "ERROR\tYêu cầu không hợp lệ";
            } else {
                reply = lookup.apply(command.substring(6).trim());
            }
            if (trace) reply = Thread.currentThread().getName() + "\t" + reply;
            writeFrame(output, reply);
            System.getLogger(getClass().getName()).log(System.Logger.Level.INFO,
                    "Inventory lookup handled by " + Thread.currentThread().getName());
        } catch (IOException ignored) {
            // Disconnect, malformed frame, or socket timeout: release only this connection.
        } catch (RuntimeException error) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Inventory lookup failed", error);
        } finally {
            connections.remove(socket);
        }
    }

    // Length-prefixed UTF-8 avoids unbounded readLine() and Java object deserialization.
    public static String readFrame(DataInputStream input, int maxBytes) throws IOException {
        int length = input.readInt();
        if (length < 0 || length > maxBytes) throw new IOException("Invalid frame size");
        byte[] bytes = new byte[length];
        input.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static void writeFrame(DataOutputStream output, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > 4096) throw new IOException("Response too large");
        output.writeInt(bytes.length);
        output.write(bytes);
        output.flush();
    }

    @Override
    public synchronized void close() {
        running = false;
        try { listener.close(); } catch (IOException ignored) { }
        connections.forEach(socket -> { try { socket.close(); } catch (IOException ignored) { } });
        workers.shutdownNow();
        connections.clear();
        if (Thread.currentThread() != acceptThread) {
            try {
                acceptThread.join(3000);
                workers.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
