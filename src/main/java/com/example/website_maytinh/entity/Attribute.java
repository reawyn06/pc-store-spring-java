package com.example.website_maytinh.entity;

import jakarta.persistence.*;

/** Thuộc tính kỹ thuật (EAV): Hãng, Socket, Chuẩn RAM, Công suất... */
@Entity
@Table(name = "attributes")
public class Attribute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    public Attribute() {}
    public Attribute(String name) { this.name = name; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
