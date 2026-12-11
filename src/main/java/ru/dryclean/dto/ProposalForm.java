package ru.dryclean.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Форма назначения менеджером стоимости и срока индивидуальным работам. */
public class ProposalForm {

    private List<ItemTerms> items = new ArrayList<>();
    private String managerComment;

    /** Условия для одной индивидуальной позиции. */
    public static class ItemTerms {
        private Long itemId;
        private BigDecimal price;
        private Integer duration;

        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getDuration() { return duration; }
        public void setDuration(Integer duration) { this.duration = duration; }
    }

    public List<ItemTerms> getItems() { return items; }
    public void setItems(List<ItemTerms> items) { this.items = items; }
    public String getManagerComment() { return managerComment; }
    public void setManagerComment(String managerComment) { this.managerComment = managerComment; }
}
