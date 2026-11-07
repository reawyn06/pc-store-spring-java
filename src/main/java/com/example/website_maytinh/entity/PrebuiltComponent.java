package com.example.website_maytinh.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "prebuilt_components")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PrebuiltComponent {

    @EmbeddedId
    private PrebuiltComponentId id = new PrebuiltComponentId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("pcId")
    @JoinColumn(name = "pc_id")
    private Product pc;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("componentId")
    @JoinColumn(name = "component_id")
    private Product component;

    @Column(nullable = false)
    private Integer quantity = 1;
}