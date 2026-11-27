package com.example.website_maytinh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "shipping_carriers")
@Getter
public class ShippingCarrier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    protected ShippingCarrier() {}

    /** Mã do đơn vị vận chuyển mô phỏng cấp khi nhận đơn. */
    public String issueTrackingNumber(Long orderId) {
        return code + "-" + orderId;
    }
}
