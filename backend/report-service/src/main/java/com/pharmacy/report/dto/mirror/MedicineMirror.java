package com.pharmacy.report.dto.mirror;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MedicineMirror {
    private Long id;
    private String name;
    private String genericName;
    private String category;
    private BigDecimal unitPrice;
    private boolean active;
}
