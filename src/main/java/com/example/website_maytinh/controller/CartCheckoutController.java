package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.BuildPcDto.Request;
import com.example.website_maytinh.entity.*;
import com.example.website_maytinh.repository.*;
import com.example.website_maytinh.service.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.AddressException;
import java.security.Principal;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class CartCheckoutController {
    private final UserRepository users;
    private final ProductRepository products;
    private final OrderRepository orders;
    private final StoreCheckout checkout;
    private final EmailService email;

    @ModelAttribute(value="cart",binding=false)
    public Cart cart(HttpSession session) {
        synchronized (org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            Cart cart=(Cart)session.getAttribute("CART");
            if(cart==null){cart=new Cart();session.setAttribute("CART",cart);}
            return cart;
        }
    }
    @GetMapping("/cart")
    public String show(@ModelAttribute(value="cart",binding=false) Cart cart,Model model){
        synchronized(cart){
            model.addAttribute("listSP",List.copyOf(cart.getItems()));
            model.addAttribute("cartCount",cart.getTotalQuantity());
            model.addAttribute("totalAmount",cart.getTotalAmount());
        }
        return "web/cart";
    }
    @PostMapping("/cart/add")
    public String add(@RequestParam Long productId,@RequestParam(defaultValue="1") int quantity,@ModelAttribute(value="cart",binding=false) Cart cart,RedirectAttributes flash){
        synchronized(cart){
            try {
                Product p=products.findById(productId).orElseThrow(()->new IllegalArgumentException("Sản phẩm không tồn tại."));
                if(quantity<1 || quantity>99)throw new IllegalArgumentException("Số lượng phải từ 1 đến 99.");
                StoreCheckout.checkStock(p,cart.quantityOf(productId)+quantity);
                cart.addItem(p,quantity);
            } catch(IllegalArgumentException e){flash.addFlashAttribute("errorMsg",e.getMessage());}
        }
        return "redirect:/cart";
    }
    @PostMapping("/cart/builds")
    @ResponseBody
    public ResponseEntity<?> addBuild(@RequestBody Request request,@RequestParam(defaultValue="1") int number,@ModelAttribute(value="cart",binding=false) Cart cart){
        synchronized(cart){
            try{checkout.addBuild(cart,request,Math.max(1,Math.min(number,5)));return ResponseEntity.ok(Map.of("added",true));}
            catch(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
        }
    }
    @PostMapping("/cart/builds/remove")
    public String removeBuild(@RequestParam String groupId,@ModelAttribute(value="cart",binding=false) Cart cart){
        synchronized(cart){cart.removeBuild(groupId);}return "redirect:/cart";
    }
    @PostMapping("/cart/update")
    public String update(@RequestParam Long productId,@RequestParam int quantity,@ModelAttribute(value="cart",binding=false) Cart cart,RedirectAttributes flash){
        synchronized(cart){
            CartItem item=cart.retail(productId);
            if(item!=null){
                if(quantity<=0)cart.removeItem(productId);
                else try{
                    Product p=products.findById(productId).orElseThrow(()->new IllegalArgumentException("Sản phẩm đã ngừng bán."));
                    StoreCheckout.checkStock(p,cart.quantityOf(productId)-item.getQuantity()+quantity);
                    item.setProduct(p);item.setQuantity(quantity);
                }catch(IllegalArgumentException e){flash.addFlashAttribute("errorMsg",e.getMessage());}
            }
        }
        return "redirect:/cart";
    }
    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long productId,@ModelAttribute(value="cart",binding=false) Cart cart){synchronized(cart){cart.removeItem(productId);}return "redirect:/cart";}
    @PostMapping("/cart/clear")
    public String clear(@ModelAttribute(value="cart",binding=false) Cart cart){synchronized(cart){cart.clear();}return "redirect:/cart";}

    @GetMapping("/checkout")
    public String form(@ModelAttribute(value="cart",binding=false) Cart cart,Principal principal,Model model){
        synchronized(cart){
            if(cart.getItems().isEmpty())return "redirect:/cart";
            model.addAttribute("cartItems",List.copyOf(cart.getItems()));
            model.addAttribute("totalAmount",cart.getTotalAmount());
        }
        model.addAttribute("customer",users.findByUsername(principal.getName()).orElseThrow());
        return "web/checkout";
    }
    @PostMapping("/checkout/place-order")
    public String place(@ModelAttribute(value="cart",binding=false) Cart cart,@RequestParam String receiverName,@RequestParam String receiverPhone,
            @RequestParam(defaultValue="") String receiverEmail,@RequestParam String province,@RequestParam String district,
            @RequestParam String addressDetail,@RequestParam(defaultValue="") String orderNote,@RequestParam String paymentMethod,
            Principal principal,RedirectAttributes flash){
        if(receiverName.isBlank()||receiverName.length()>100||!receiverPhone.matches("[+0-9 ()-]{8,20}")||province.isBlank()||province.length()>100||
            district.isBlank()||district.length()>100||addressDetail.isBlank()||addressDetail.length()>255||!validEmail(receiverEmail)||!"COD".equals(paymentMethod)){
            flash.addFlashAttribute("errorMsg","Vui lòng kiểm tra thông tin giao hàng và phương thức thanh toán.");return "redirect:/checkout";
        }
        Order order=new Order();
        order.setReceiverName(receiverName.trim());order.setReceiverPhone(receiverPhone.trim());order.setReceiverEmail(receiverEmail.trim());
        order.setProvince(province.trim());order.setDistrict(district.trim());order.setAddressDetail(addressDetail.trim());order.setOrderNote(orderNote);order.setPaymentMethod(paymentMethod);
        synchronized(cart){
            try{order=checkout.place(cart,principal.getName(),order);cart.clear();}
            catch(IllegalArgumentException e){flash.addFlashAttribute("errorMsg",e.getMessage());return "redirect:/cart";}
        }
        flash.addFlashAttribute("successMsg","Đã tiếp nhận đơn hàng #"+order.getId());
        if (email.isOrderEmailEnabled() && order.getReceiverEmail() != null && !order.getReceiverEmail().isBlank()) {
            try {
                email.sendOrderSuccessEmail(order);
            } catch (org.springframework.mail.MailException failure) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING,
                        "Không gửi được email tiếp nhận đơn #" + order.getId(), failure);
                flash.addFlashAttribute("errorMsg", "Đơn đã lưu, gửi email xác nhận chưa thành công.");
            }
        }
        return "redirect:/orders/history";
    }
    private boolean validEmail(String value) {
        if (value.isBlank()) return true;
        if (value.length() > 100) return false;
        try {
            var address = new InternetAddress(value.trim(), true);
            address.validate();
            return address.getPersonal() == null;
        } catch (AddressException e) {
            return false;
        }
    }

    @GetMapping("/orders/history")
    public String history(Principal principal,Model model){
        var customer=users.findByUsername(principal.getName()).orElseThrow();
        model.addAttribute("customer",customer);
        var list=orders.findByUserId(customer.getId());
        list.sort(Comparator.comparing(Order::getId).reversed());model.addAttribute("orders",list);return "web/order-history";
    }
    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id,Principal principal,RedirectAttributes flash){
        try{checkout.cancel(id,principal.getName());flash.addFlashAttribute("successMsg","Đã hủy đơn #"+id);}
        catch(IllegalArgumentException e){flash.addFlashAttribute("errorMsg",e.getMessage());}
        return "redirect:/orders/history";
    }
}
