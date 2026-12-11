package ru.dryclean.service;

import ru.dryclean.model.CleaningService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Расчёт стоимости и срока заказа.
 * <p>Стоимость позиции = цена услуги × количество; стоимость заказа = сумма стоимостей позиций;
 * срок заказа = максимум сроков позиций. Для индивидуальных услуг цена и срок не рассчитываются.</p>
 */
public final class PriceCalculator {

    private PriceCalculator() {
    }

    /** Выбранная услуга и количество изделий. */
    public record Entry(CleaningService service, int quantity) {
    }

    /** Результат расчёта по одной позиции. */
    public record Line(String serviceName, int quantity, BigDecimal price, Integer duration, boolean custom) {
    }

    /** Итог расчёта заказа. */
    public record Result(List<Line> lines, BigDecimal total, Integer maxDuration, boolean hasCustom) {
    }

    /**
     * Стоимость позиции.
     *
     * @param service  услуга
     * @param quantity количество изделий
     * @return стоимость или {@code null} для индивидуальной услуги
     */
    public static BigDecimal linePrice(CleaningService service, int quantity) {
        if (service.isCustom() || service.getPrice() == null) {
            return null;
        }
        return service.getPrice().multiply(BigDecimal.valueOf(quantity));
    }

    /**
     * Сумма непустых значений.
     *
     * @param prices цены позиций
     * @return сумма
     */
    public static BigDecimal sum(Collection<BigDecimal> prices) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal p : prices) {
            if (p != null) {
                total = total.add(p);
            }
        }
        return total;
    }

    /**
     * Максимум непустых значений.
     *
     * @param durations сроки позиций
     * @return максимальный срок или {@code null}, если значений нет
     */
    public static Integer max(Collection<Integer> durations) {
        Integer max = null;
        for (Integer d : durations) {
            if (d != null && (max == null || d > max)) {
                max = d;
            }
        }
        return max;
    }

    /**
     * Рассчитывает заказ.
     *
     * @param entries выбранные услуги с количеством
     * @return результат расчёта
     */
    public static Result calculate(List<Entry> entries) {
        List<Line> lines = new ArrayList<>();
        List<BigDecimal> prices = new ArrayList<>();
        List<Integer> durations = new ArrayList<>();
        boolean custom = false;
        for (Entry e : entries) {
            BigDecimal price = linePrice(e.service(), e.quantity());
            Integer duration = e.service().isCustom() ? null : e.service().getDuration();
            custom |= e.service().isCustom();
            prices.add(price);
            durations.add(duration);
            lines.add(new Line(e.service().getName(), e.quantity(), price, duration, e.service().isCustom()));
        }
        return new Result(lines, sum(prices), max(durations), custom);
    }
}
