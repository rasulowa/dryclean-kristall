package ru.dryclean.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Услуга химчистки. Для индивидуальной услуги (OTHER) цена и срок не задаются:
 * их определяет менеджер.
 */
@Entity
@Table(name = "services")
public class CleaningService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String type;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    /** Стандартный срок выполнения в днях. */
    private Integer duration;

    @Column(length = 1000)
    private String description;

    @Column(name = "is_custom", nullable = false)
    private boolean custom;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }
}
