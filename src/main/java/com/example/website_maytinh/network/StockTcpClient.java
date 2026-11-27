package com.example.website_maytinh.network;

import java.io.*;
import java.net.*;

/** One connection per request, safe for concurrent callers without shared mutable streams. */
public final class StockTcpClient {
    private StockTcpClient() { }

    public static String lookup(int port, String sku) throws IOException {
        return lookup(port, sku, "STOCK");
    }

    public static String lookupWithWorker(int port, String sku) throws IOException {
        return lookup(port, sku, "TRACE");
    }

    private static String lookup(int port, String sku, String command) throws IOException {
        if (sku == null || sku.isBlank() || sku.length() > 50 || sku.contains("\t")
                || sku.contains("\n") || sku.contains("\r")) {
            throw new IllegalArgumentException("Mã SKU phải có từ 1 đến 50 ký tự, không chứa ký tự xuống dòng.");
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1500);
            socket.setSoTimeout(5000);
            try (DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                 DataInputStream input = new DataInputStream(socket.getInputStream())) {
                StockTcpServer.writeFrame(output, command + "\t" + sku.trim());
                return StockTcpServer.readFrame(input, 4096);
            }
        }
    }

    /** Separate Java process for the client-server demonstration from chapter 5. */
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Cách dùng: StockTcpClient SKU [port=9091]");
            System.exit(2);
        }
        try {
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 9091;
            if (port < 1 || port > 65535) throw new IllegalArgumentException("Cổng phải nằm trong khoảng 1–65535.");
            String reply = lookup(port, args[0]);
            System.out.println(reply);
            if (reply.startsWith("ERROR\t")) System.exit(1);
        } catch (SocketTimeoutException error) {
            System.err.println("Hết thời gian chờ phản hồi TCP. Hãy kiểm tra server và thử lại.");
            System.exit(1);
        } catch (ConnectException error) {
            System.err.println("Không kết nối được TCP server. Hãy mở Spring Boot và kiểm tra cổng.");
            System.exit(1);
        } catch (IllegalArgumentException error) {
            System.err.println("Đầu vào không hợp lệ: " + error.getMessage());
            System.exit(2);
        } catch (IOException error) {
            System.err.println("Kết nối TCP bị gián đoạn hoặc phản hồi không hợp lệ.");
            System.exit(1);
        }
    }
}
