package ru.dryclean.dto;

import java.util.ArrayList;
import java.util.List;

/** Форма оформления заказа: список позиций и комментарий клиента. */
public class OrderForm {

    private List<ItemForm> items = new ArrayList<>();
    private String comment;

    /** Строка заказа: выбранная услуга и количество изделий. */
    public static class ItemForm {
        private Long serviceId;
        private Integer quantity;

        public Long getServiceId() { return serviceId; }
        public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    public List<ItemForm> getItems() { return items; }
    public void setItems(List<ItemForm> items) { this.items = items; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
