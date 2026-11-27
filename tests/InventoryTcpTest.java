import com.example.website_maytinh.network.StockTcpClient;
import com.example.website_maytinh.network.StockTcpServer;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Pure JDK integration test: real sockets, no database or Spring needed. */
public class InventoryTcpTest {
    public static void main(String[] args) throws Exception {
        AtomicInteger active = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();
        CountDownLatch fourWorkers = new CountDownLatch(4);
        StockTcpServer server = new StockTcpServer(0, sku -> {
            if (sku.equals("MISSING")) return "NOT_FOUND";
            int count = active.incrementAndGet();
            peak.accumulateAndGet(count, Math::max);
            fourWorkers.countDown();
            try {
                if (!fourWorkers.await(3, TimeUnit.SECONDS)) throw new AssertionError("Workers did not run concurrently");
                return "OK\t" + sku + "\tCPU Tiếng Việt\t7\t1200000";
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(error);
            } finally { active.decrementAndGet(); }
        });
        int port = server.port();
        ExecutorService clients = Executors.newFixedThreadPool(4);
        try (server) {
            server.start();
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                final int index = i;
                results.add(clients.submit(() -> StockTcpClient.lookup(port, "CPU-" + index)));
            }
            for (int i = 0; i < results.size(); i++) {
                String reply = results.get(i).get(6, TimeUnit.SECONDS);
                if (!reply.equals("OK\tCPU-" + i + "\tCPU Tiếng Việt\t7\t1200000")) throw new AssertionError(reply);
            }
            if (peak.get() != 4) throw new AssertionError("Peak threads: " + peak);
            if (!StockTcpClient.lookup(port, "MISSING").equals("NOT_FOUND")) throw new AssertionError("Missing SKU");
            String trace = StockTcpClient.lookupWithWorker(port, "CPU-TRACE");
            if (!trace.matches("stock-worker-[1-4]\tOK\tCPU-TRACE\tCPU Tiếng Việt\t7\t1200000")) {
                throw new AssertionError(trace);
            }
            if (!StockTcpClient.lookupWithWorker(port, "MISSING").matches("stock-worker-[1-4]\tNOT_FOUND")) {
                throw new AssertionError("Missing SKU trace");
            }
            try {
                StockTcpClient.lookup(port, "bad\nSKU");
                throw new AssertionError("Expected validation error");
            } catch (IllegalArgumentException expected) { }
            try (Socket socket = new Socket("127.0.0.1", port)) {
                socket.setSoTimeout(2000);
                DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                output.writeInt(1000000); output.flush();
                if (socket.getInputStream().read() != -1) throw new AssertionError("Malformed frame accepted");
            }
        } finally { clients.shutdownNow(); }
        if (server.isRunning()) throw new AssertionError("Server still running");
        try (StockTcpServer restart = new StockTcpServer(port, sku -> "NOT_FOUND")) {
            restart.start();
            if (!StockTcpClient.lookup(port, "X").equals("NOT_FOUND")) throw new AssertionError("Restart");
        }
        System.out.println("PASS: four simultaneous clients, UTF-8 framing, independent replies, missing SKU, validation, oversized frame, shutdown and restart");
    }
}
