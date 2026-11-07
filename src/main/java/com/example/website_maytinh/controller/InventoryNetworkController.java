package com.example.website_maytinh.controller;

import com.example.website_maytinh.network.InventoryNetworkService;
import com.example.website_maytinh.network.StockTcpClient;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.io.IOException;

@Controller
public class InventoryNetworkController {
    private final InventoryNetworkService network;
    public InventoryNetworkController(InventoryNetworkService network) { this.network = network; }

    @GetMapping("/admin/inventory-network")
    public String lookup(@RequestParam(defaultValue = "") String sku, Model model) {
        model.addAttribute("sku", sku);
        model.addAttribute("available", network.isAvailable());
        model.addAttribute("port", network.getPort());
        if (!sku.isBlank()) {
            if (!network.isAvailable()) {
                model.addAttribute("error", "Dịch vụ tra cứu chưa sẵn sàng. Kiểm tra cổng TCP trong cấu hình và khởi động lại ứng dụng.");
            } else try {
                String reply = StockTcpClient.lookup(network.getPort(), sku);
                if (reply.equals("NOT_FOUND")) model.addAttribute("error", "Không tìm thấy mã SKU này.");
                else {
                    String[] fields = reply.split("\t", -1);
                    if (fields.length != 5 || !fields[0].equals("OK")) throw new IOException("Invalid response");
                    model.addAttribute("result", new StockResult(fields[1], fields[2], Integer.parseInt(fields[3]), new java.math.BigDecimal(fields[4])));
                }
            } catch (IllegalArgumentException error) {
                model.addAttribute("error", "Mã SKU hoặc dữ liệu phản hồi không hợp lệ.");
            } catch (IOException error) {
                model.addAttribute("error", "Không nhận được phản hồi từ dịch vụ tồn kho. Vui lòng thử lại.");
            }
        }
        return "admin/inventory-network";
    }
    public record StockResult(String sku, String name, int quantity, java.math.BigDecimal price) { }
}
