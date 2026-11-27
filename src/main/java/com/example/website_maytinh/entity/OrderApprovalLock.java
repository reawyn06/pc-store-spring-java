package com.example.website_maytinh.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_approval_lock")
public class OrderApprovalLock {
    @Id
    private Integer id;

    protected OrderApprovalLock() {}
}
