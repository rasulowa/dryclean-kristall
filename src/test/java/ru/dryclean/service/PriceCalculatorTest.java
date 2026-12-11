package ru.dryclean.service;

import org.junit.jupiter.api.Test;
import ru.dryclean.model.CleaningService;
import ru.dryclean.model.OrderStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Проверка расчёта стоимости, срока и допустимых переходов статусов.
 */
class PriceCalculatorTest {

    private static CleaningService service(String name, String price, int days) {
        CleaningService s = new CleaningService();
        s.setName(name);
        s.setPrice(new BigDecimal(price));
        s.setDuration(days);
        return s;
    }

    @Test
    void exampleFromPlan_totalIs32AndMaxDurationIs3() {
        var result = PriceCalculator.calculate(List.of(
                new PriceCalculator.Entry(service("Химчистка одежды", "15", 3), 1),
                new PriceCalculator.Entry(service("Чистка обуви", "12", 3), 1),
                new PriceCalculator.Entry(service("Глажка", "5", 1), 1)));
        assertEquals(0, new BigDecimal("32").compareTo(result.total()));
        assertEquals(3, result.maxDuration());
        assertFalse(result.hasCustom());
    }

    @Test
    void quantityMultipliesPrice() {
        var result = PriceCalculator.calculate(List.of(
                new PriceCalculator.Entry(service("Химчистка одежды", "15", 3), 2),
                new PriceCalculator.Entry(service("Чистка обуви", "12", 3), 1)));
        assertEquals(0, new BigDecimal("42").compareTo(result.total()));
    }

    @Test
    void customServiceHasNoPriceAndNoDuration() {
        CleaningService other = new CleaningService();
        other.setName("OTHER");
        other.setCustom(true);
        var result = PriceCalculator.calculate(List.of(
                new PriceCalculator.Entry(other, 1),
                new PriceCalculator.Entry(service("Стирка", "8", 2), 1)));
        assertTrue(result.hasCustom());
        assertEquals(0, new BigDecimal("8").compareTo(result.total()));
        assertEquals(2, result.maxDuration());
        assertNull(result.lines().get(0).price());
    }

    @Test
    void statusTransitionsFollowBusinessProcess() {
        assertTrue(OrderStatus.NEW.canMoveTo(OrderStatus.ACCEPTED));
        assertTrue(OrderStatus.READY.canMoveTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.NEW.canMoveTo(OrderStatus.READY));
        assertFalse(OrderStatus.CANCELLED.canMoveTo(OrderStatus.IN_PROGRESS));
        assertFalse(OrderStatus.COMPLETED.canMoveTo(OrderStatus.NEW));
    }
}
