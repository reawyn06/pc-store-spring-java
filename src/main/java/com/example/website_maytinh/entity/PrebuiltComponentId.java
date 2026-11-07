package com.example.website_maytinh.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class PrebuiltComponentId implements Serializable {
    @Column(name = "pc_id")
    private Long pcId;

    @Column(name = "component_id")
    private Long componentId;
}