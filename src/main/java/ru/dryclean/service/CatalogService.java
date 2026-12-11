package ru.dryclean.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.ServiceForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.ResourceNotFoundException;
import ru.dryclean.model.CleaningService;
import ru.dryclean.repository.OrderItemRepository;
import ru.dryclean.repository.ServiceRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * Каталог услуг: просмотр, поиск, сортировка, добавление, редактирование и удаление.
 */
@Service
public class CatalogService {

    private static final Map<String, String> SORT = Map.of(
            "name", "name", "type", "type", "price", "price", "duration", "duration");

    private final ServiceRepository services;
    private final OrderItemRepository items;

    public CatalogService(ServiceRepository services, OrderItemRepository items) {
        this.services = services;
        this.items = items;
    }

    /**
     * Поиск услуг с сортировкой.
     *
     * @param q    строка поиска
     * @param sort ключ сортировки
     * @param dir  направление
     * @return услуги
     */
    @Transactional(readOnly = true)
    public List<CleaningService> search(String q, String sort, String dir) {
        var order = Sorts.of(sort, dir, SORT, "name");
        return q == null || q.isBlank() ? services.findAll(order) : services.search(q.trim(), order);
    }

    /** @return все услуги, отсортированные по названию (для формы заказа) */
    @Transactional(readOnly = true)
    public List<CleaningService> all() {
        return search(null, "name", "asc");
    }

    /**
     * Возвращает услугу.
     *
     * @param id идентификатор
     * @return услуга
     */
    @Transactional(readOnly = true)
    public CleaningService get(Long id) {
        return services.findById(id).orElseThrow(() -> new ResourceNotFoundException("Услуга не найдена"));
    }

    /**
     * Создаёт или обновляет услугу с проверкой значений.
     *
     * @param form данные формы
     */
    @Transactional
    public void save(ServiceForm form) {
        CleaningService s = form.getId() == null ? new CleaningService() : get(form.getId());
        s.setName(form.getName().trim());
        s.setType(form.getType().trim());
        s.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        s.setCustom(form.isCustom());
        if (form.isCustom()) {
            s.setPrice(null);
            s.setDuration(null);
        } else {
            BigDecimal p = form.getPrice();
            if (p == null || p.compareTo(BigDecimal.ZERO) <= 0 || p.compareTo(new BigDecimal("100000")) > 0) {
                throw new BusinessException("Стоимость стандартной услуги должна быть больше 0 и не более 100000");
            }
            Integer d = form.getDuration();
            if (d == null || d < 1 || d > 365) {
                throw new BusinessException("Срок выполнения должен быть от 1 до 365 дней");
            }
            s.setPrice(p.setScale(2, RoundingMode.HALF_UP));
            s.setDuration(d);
        }
        services.save(s);
    }

    /**
     * Удаляет услугу, если она не используется в заказах.
     *
     * @param id идентификатор услуги
     */
    @Transactional
    public void delete(Long id) {
        CleaningService s = get(id);
        if (s.isCustom()) {
            throw new BusinessException("Индивидуальную услугу удалять нельзя: она нужна для нестандартных заказов");
        }
        if (items.existsByService(s)) {
            throw new BusinessException("Услуга используется в заказах и не может быть удалена");
        }
        services.delete(s);
    }
}
