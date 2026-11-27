package com.example.website_maytinh.network;

import com.example.website_maytinh.repository.ProductRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
public class InventoryNetworkService {
    private final ProductRepository products;
    private final int port;
    private final boolean enabled;
    private volatile StockTcpServer server;

    public InventoryNetworkService(ProductRepository products,
            @Value("${app.inventory-tcp.port:9091}") int port,
            @Value("${app.inventory-tcp.enabled:true}") boolean enabled) {
        this.products = products;
        this.port = port;
        this.enabled = enabled;
    }

    @PostConstruct
    public void start() {
        if (!enabled) return;
        try {
            server = new StockTcpServer(port, sku -> products.findBySkuIgnoreCase(sku)
                    .map(p -> "OK\t" + clean(p.getSku()) + "\t" + clean(p.getName())
                            + "\t" + p.getStockQuantity() + "\t" + p.getPrice().toPlainString())
                    .orElse("NOT_FOUND"));
            server.start();
        } catch (IOException error) {
            // An occupied port must not prevent the shop from starting.
            System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING,
                    "Cannot start inventory TCP service on 127.0.0.1:" + port, error);
        }
    }

    private static String clean(String text) {
        return text == null ? "" : text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public boolean isAvailable() { return server != null && server.isRunning(); }
    public int getPort() { return server != null ? server.port() : port; }

    public int getWorkerCount() { return server == null ? 0 : server.workerCount(); }

    @PreDestroy
    public void stop() {
        if (server != null) server.close();
    }
}
