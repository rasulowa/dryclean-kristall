package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Форма добавления и редактирования услуги. */
public class ServiceForm {

    private Long id;

    @NotBlank(message = "Введите название услуги")
    @Size(max = 120, message = "Название не должно превышать 120 символов")
    private String name;

    @NotBlank(message = "Введите тип услуги")
    @Size(max = 60, message = "Тип не должен превышать 60 символов")
    private String type;

    private BigDecimal price;
    private Integer duration;

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;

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
