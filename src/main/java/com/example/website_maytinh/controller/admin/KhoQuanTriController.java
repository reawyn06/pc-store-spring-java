package com.example.website_maytinh.controller.admin;

import com.example.website_maytinh.dto.DuLieuThongKe;
import com.example.website_maytinh.entity.ImportOrder;
import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.entity.ProductType;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.repository.ImportOrderRepository;
import com.example.website_maytinh.repository.OrderRepository;
import com.example.website_maytinh.repository.ProductRepository;
import com.example.website_maytinh.repository.SupplierRepository;
import com.example.website_maytinh.repository.UserRepository;
import com.example.website_maytinh.service.DonHangService;
import com.example.website_maytinh.service.KhoService;
import com.example.website_maytinh.service.ThongKeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class KhoQuanTriController {

    private final OrderRepository orderRepository;
    private final ImportOrderRepository importOrderRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final DonHangService donHangService;
    private final KhoService khoService;
    private final ThongKeService thongKeService;

    // ===================== THỐNG KÊ =====================

    @GetMapping("/thongke")
    public String thongKe(@RequestParam(value = "year", required = false) Integer year, Model model) {
        int current = LocalDate.now().getYear();
        int selected = (year != null && year >= 2000 && year <= current) ? year : current;

        List<Integer> years = new ArrayList<>();
        for (int y = current; y >= current - 4; y--) {
            years.add(y);
        }

        DuLieuThongKe data = thongKeService.dashboard(selected);
        model.addAttribute("title", "Thống kê - Admin");
        model.addAttribute("data", data);
        model.addAttribute("years", years);
        return "admin/thongke";
    }

    // ===================== ĐƠN HÀNG =====================

    @GetMapping("/donhang")
    public String donHangList(@RequestParam(value = "status", required = false) OrderStatus status, Model model) {
        List<Order> orders = (status == null)
                ? orderRepository.findAllByOrderByOrderDateDesc()
                : orderRepository.findByStatusOrderByOrderDateDesc(status);

        model.addAttribute("title", "Quản lý đơn hàng - Admin");
        model.addAttribute("orders", orders);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("selectedStatus", status);
        return "admin/donhang";
    }

    @GetMapping("/donhang/{id}")
    public String donHangChiTiet(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Order> found = orderRepository.findById(id);
        if (found.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Đơn hàng #" + id + " không tồn tại.");
            return "redirect:/admin/donhang";
        }
        Order order = found.get();
        model.addAttribute("title", "Đơn hàng #" + id + " - Admin");
        model.addAttribute("order", order);
        model.addAttribute("nextStatuses", donHangService.allowedNextStatuses(order));
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            model.addAttribute("carriers", donHangService.availableCarriers());
        }
        return "admin/donhangchitiet";
    }

    @PostMapping("/donhang/{id}/trangthai")
    public String doiTrangThai(@PathVariable Long id,
                               @RequestParam OrderStatus status,
                               @RequestParam(required = false) Long carrierId,
                               RedirectAttributes redirectAttributes) {
        updateOrder(id, status, carrierId, redirectAttributes);
        return "redirect:/admin/donhang/" + id;
    }

    @GetMapping("/giaohang")
    public String delivery(Model model) {
        model.addAttribute("title", "Giao hàng");
        model.addAttribute("readyOrders", orderRepository.findByStatusOrderByOrderDateDesc(OrderStatus.CONFIRMED));
        model.addAttribute("shippingOrders", orderRepository.findByStatusOrderByOrderDateDesc(OrderStatus.SHIPPING));
        model.addAttribute("carriers", donHangService.availableCarriers());
        return "admin/giaohang";
    }

    @PostMapping("/giaohang/{id}")
    public String updateDelivery(@PathVariable Long id, @RequestParam OrderStatus status,
                                 @RequestParam(required = false) Long carrierId, RedirectAttributes flash) {
        if (status == OrderStatus.SHIPPING || status == OrderStatus.COMPLETED) {
            updateOrder(id, status, carrierId, flash);
        } else {
            flash.addFlashAttribute("error", "Hãy chọn thao tác bàn giao hoặc xác nhận đã giao.");
        }
        return "redirect:/admin/giaohang";
    }

    private void updateOrder(Long id, OrderStatus status, Long carrierId,
                             RedirectAttributes redirectAttributes) {
        try {
            var result = donHangService.updateStatus(id, status, carrierId);
            if (result.status() == OrderStatus.CANCELLED && status == OrderStatus.CONFIRMED) {
                redirectAttributes.addFlashAttribute("error", "Đơn đã hủy. " + (result.reason() == null ? "" : result.reason()));
            } else {
                String note = result.cancelledOrders() == 0 ? "" :
                        " Đã tự động hủy " + result.cancelledOrders() + " đơn khác do thiếu hàng.";
                redirectAttributes.addFlashAttribute("success",
                        "Đơn #" + id + " đã cập nhật thành " + DonHangService.statusLabel(result.status()) + "." + note);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
    }

    // ===================== NHẬP HÀNG =====================

    @GetMapping("/nhaphang")
    public String nhapHangList(Model model) {
        model.addAttribute("title", "Nhập hàng - Admin");
        model.addAttribute("imports", importOrderRepository.findAllByOrderByImportDateDesc());
        return "admin/nhaphang";
    }

    @GetMapping("/nhaphang/taomoi")
    public String nhapHangForm(Model model) {
        model.addAttribute("title", "Tạo phiếu nhập - Admin");
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("components", productRepository.findByProductTypeOrderByNameAsc(ProductType.COMPONENT));
        return "admin/nhaphangtaomoi";
    }

    @PostMapping("/nhacungcap")
    public String themNhaCungCap(@RequestParam String name, @RequestParam String phone, RedirectAttributes flash) {
        if (name.isBlank() || name.length() > 255 || !phone.matches("[+0-9 ()-]{8,20}")) {
            flash.addFlashAttribute("error", "Vui lòng nhập tên và số điện thoại nhà cung cấp hợp lệ.");
        } else {
            var supplier = new com.example.website_maytinh.entity.Supplier();
            supplier.setName(name.trim());
            supplier.setPhone(phone.trim());
            supplierRepository.save(supplier);
            flash.addFlashAttribute("success", "Đã thêm nhà cung cấp. Bạn có thể lập phiếu nhập.");
        }
        return "redirect:/admin/nhaphang/taomoi";
    }

    @PostMapping("/nhaphang")
    public String taoPhieuNhap(@RequestParam Integer supplierId,
                               @RequestParam(value = "note", required = false) String note,
                               @RequestParam(value = "productId", required = false) List<Long> productIds,
                               @RequestParam(value = "quantity", required = false) List<Integer> quantities,
                               @RequestParam(value = "importPrice", required = false) List<BigDecimal> importPrices,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        try {
            User user = currentUser(principal);
            ImportOrder saved = khoService.createImport(
                    user, supplierId, note, productIds, quantities, importPrices);
            redirectAttributes.addFlashAttribute("success",
                    "Đã lập phiếu #" + saved.getId() + ". Đối chiếu hàng thực nhận rồi xác nhận nhập kho.");
            return "redirect:/admin/nhaphang/" + saved.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/nhaphang/taomoi";
        }
    }

    @GetMapping("/nhaphang/{id}")
    public String reviewImport(@PathVariable Long id, Model model, RedirectAttributes flash) {
        var receipt = importOrderRepository.findById(id);
        if (receipt.isEmpty()) {
            flash.addFlashAttribute("error", "Không tìm thấy phiếu nhập.");
            return "redirect:/admin/nhaphang";
        }
        model.addAttribute("title", "Đối chiếu phiếu nhập");
        model.addAttribute("receipt", receipt.get());
        return "admin/nhaphangchitiet";
    }

    @PostMapping("/nhaphang/{id}/xacnhan")
    public String receiveImport(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean checked,
                                RedirectAttributes flash) {
        try {
            if (!checked) throw new IllegalArgumentException("Hãy xác nhận đã đối chiếu phiếu và hàng thực nhận.");
            boolean received = khoService.receiveImport(id);
            flash.addFlashAttribute("success", received ? "Đã xác nhận hàng và cộng tồn kho." : "Phiếu đã nhập kho trước đó.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/nhaphang/" + id;
    }

    private User currentUser(Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("Vui lòng đăng nhập bằng tài khoản quản trị để lập phiếu nhập.");
        }
        return userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản đang đăng nhập."));
    }
}
