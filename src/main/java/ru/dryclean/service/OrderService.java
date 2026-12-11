package ru.dryclean.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.OrderForm;
import ru.dryclean.dto.ProposalForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.ResourceNotFoundException;
import ru.dryclean.model.*;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.ServiceRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Бизнес-логика заказов: оформление, расчёт, согласование индивидуальных условий,
 * переходы статусов, оплата и выдача.
 */
@Service
public class OrderService {

    /** Максимальное количество изделий в одной позиции. */
    public static final int MAX_QUANTITY = 100;

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "id",
            "date", "createdAt",
            "price", "totalPrice",
            "status", "status",
            "client", "client.fullName");

    private final OrderRepository orders;
    private final ServiceRepository services;

    public OrderService(OrderRepository orders, ServiceRepository services) {
        this.orders = orders;
        this.services = services;
    }

    // ---------------------------------------------------------------- расчёт

    /**
     * Предварительный расчёт стоимости и срока без сохранения заказа.
     *
     * @param items выбранные позиции
     * @return результат расчёта
     */
    @Transactional(readOnly = true)
    public PriceCalculator.Result calculate(List<OrderForm.ItemForm> items) {
        Map<Long, Integer> merged = mergeItems(items);
        List<PriceCalculator.Entry> entries = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : merged.entrySet()) {
            entries.add(new PriceCalculator.Entry(findService(e.getKey()), e.getValue()));
        }
        return PriceCalculator.calculate(entries);
    }

    private Map<Long, Integer> mergeItems(List<OrderForm.ItemForm> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("Добавьте в заказ хотя бы одну услугу");
        }
        Map<Long, Integer> merged = new LinkedHashMap<>();
        for (OrderForm.ItemForm it : items) {
            if (it == null || it.getServiceId() == null) {
                throw new BusinessException("Выберите услугу в каждой строке заказа");
            }
            Integer q = it.getQuantity();
            if (q == null || q < 1) {
                throw new BusinessException("Количество изделий должно быть не менее 1");
            }
            int total = merged.merge(it.getServiceId(), q, Integer::sum);
            if (total > MAX_QUANTITY) {
                throw new BusinessException("Количество изделий в одной позиции не должно превышать " + MAX_QUANTITY);
            }
        }
        return merged;
    }

    private CleaningService findService(Long id) {
        return services.findById(id).orElseThrow(() -> new BusinessException("Выбранная услуга не найдена"));
    }

    private void applyTotals(Order order) {
        List<BigDecimal> prices = new ArrayList<>();
        List<Integer> durations = new ArrayList<>();
        for (OrderItem i : order.getItems()) {
            prices.add(i.getPrice());
            durations.add(i.getDuration());
        }
        order.setTotalPrice(PriceCalculator.sum(prices));
        order.setMaxDuration(PriceCalculator.max(durations));
    }

    // ---------------------------------------------------------------- создание

    /**
     * Создаёт заказ клиента со статусом NEW.
     *
     * @param client клиент
     * @param form   данные формы
     * @return сохранённый заказ
     */
    @Transactional
    public Order create(Client client, OrderForm form) {
        if (form == null) {
            throw new BusinessException("Добавьте в заказ хотя бы одну услугу");
        }
        Map<Long, Integer> merged = mergeItems(form.getItems());
        String comment = form.getComment() == null ? "" : form.getComment().trim();
        if (comment.length() > 2000) {
            throw new BusinessException("Комментарий не должен превышать 2000 символов");
        }
        Order order = new Order();
        order.setClient(client);
        order.setCreatedAt(LocalDateTime.now());
        boolean custom = false;
        for (Map.Entry<Long, Integer> e : merged.entrySet()) {
            CleaningService s = findService(e.getKey());
            OrderItem item = new OrderItem();
            item.setService(s);
            item.setQuantity(e.getValue());
            if (s.isCustom()) {
                custom = true;
            } else {
                if (s.getPrice() == null || s.getDuration() == null) {
                    throw new BusinessException("Для услуги «" + s.getName() + "» не заданы цена и срок");
                }
                item.setPrice(PriceCalculator.linePrice(s, e.getValue()));
                item.setDuration(s.getDuration());
            }
            order.addItem(item);
        }
        if (custom) {
            if (comment.length() < 10) {
                throw new BusinessException("Для индивидуальной услуги опишите требуемую работу в комментарии (не менее 10 символов)");
            }
            order.setAgreementStatus(AgreementStatus.PENDING_MANAGER);
        }
        order.setComment(comment.isEmpty() ? null : comment);
        applyTotals(order);
        return orders.save(order);
    }

    // ---------------------------------------------------------------- чтение

    /**
     * Возвращает заказ по идентификатору.
     *
     * @param id идентификатор
     * @return заказ
     */
    @Transactional(readOnly = true)
    public Order get(Long id) {
        return orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Заказ № " + id + " не найден"));
    }

    /**
     * Возвращает заказ, если он принадлежит клиенту; иначе — «не найден».
     *
     * @param id     идентификатор заказа
     * @param client клиент
     * @return заказ
     */
    @Transactional(readOnly = true)
    public Order getForClient(Long id, Client client) {
        Order order = get(id);
        if (client == null || !order.getClient().getId().equals(client.getId())) {
            throw new ResourceNotFoundException("Заказ № " + id + " не найден");
        }
        return order;
    }

    /**
     * Поиск заказов по сложному критерию с сортировкой.
     *
     * @param q      текст: часть ФИО клиента или номер заказа
     * @param status статус (необязательно)
     * @param from   дата создания «с» (необязательно)
     * @param to     дата создания «по» (необязательно)
     * @param client ограничение по клиенту (необязательно)
     * @param sort   ключ сортировки
     * @param dir    направление сортировки
     * @return список заказов
     */
    @Transactional(readOnly = true)
    public List<Order> search(String q, OrderStatus status, LocalDate from, LocalDate to,
                              Client client, String sort, String dir) {
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (client != null) {
                ps.add(cb.equal(root.get("client"), client));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (q != null && !q.isBlank()) {
                String text = q.trim();
                Predicate byName = cb.like(cb.lower(root.get("client").get("fullName")), "%" + text.toLowerCase() + "%");
                if (text.matches("\\d{1,18}")) {
                    ps.add(cb.or(byName, cb.equal(root.get("id"), Long.parseLong(text))));
                } else {
                    ps.add(byName);
                }
            }
            if (from != null) {
                ps.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), from.atStartOfDay()));
            }
            if (to != null) {
                ps.add(cb.lessThan(root.<LocalDateTime>get("createdAt"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Sort order = Sorts.of(sort, dir == null ? "desc" : dir, SORT_FIELDS, "date");
        return orders.findAll(spec, order);
    }

    // ---------------------------------------------------------------- согласование

    /**
     * Менеджер назначает стоимость и срок индивидуальным позициям и отправляет условия клиенту.
     *
     * @param id   идентификатор заказа
     * @param form назначенные условия
     */
    @Transactional
    public void proposeTerms(Long id, ProposalForm form) {
        Order order = get(id);
        if (order.getStatus() != OrderStatus.NEW) {
            throw new BusinessException("Условия можно назначать только для нового заказа");
        }
        if (!order.hasCustomItems()) {
            throw new BusinessException("В заказе нет индивидуальных работ");
        }
        Map<Long, OrderItem> custom = new HashMap<>();
        for (OrderItem i : order.getItems()) {
            if (i.getService().isCustom()) {
                custom.put(i.getId(), i);
            }
        }
        if (form.getItems() == null) {
            throw new BusinessException("Укажите стоимость и срок");
        }
        Set<Long> done = new HashSet<>();
        for (ProposalForm.ItemTerms t : form.getItems()) {
            OrderItem item = t.getItemId() == null ? null : custom.get(t.getItemId());
            if (item == null) {
                throw new BusinessException("Позиция заказа не найдена");
            }
            if (t.getPrice() == null || t.getPrice().compareTo(BigDecimal.ZERO) <= 0
                    || t.getPrice().compareTo(new BigDecimal("100000")) > 0) {
                throw new BusinessException("Стоимость должна быть больше 0 и не более 100000");
            }
            if (t.getDuration() == null || t.getDuration() < 1 || t.getDuration() > 365) {
                throw new BusinessException("Срок должен быть от 1 до 365 дней");
            }
            item.setPrice(t.getPrice().setScale(2, java.math.RoundingMode.HALF_UP));
            item.setDuration(t.getDuration());
            done.add(item.getId());
        }
        if (!done.containsAll(custom.keySet())) {
            throw new BusinessException("Назначьте стоимость и срок для всех индивидуальных позиций");
        }
        String mc = form.getManagerComment() == null ? "" : form.getManagerComment().trim();
        if (mc.length() > 2000) {
            throw new BusinessException("Комментарий менеджера не должен превышать 2000 символов");
        }
        order.setManagerComment(mc.isEmpty() ? null : mc);
        order.setAgreementStatus(AgreementStatus.PROPOSED);
        applyTotals(order);
    }

    /**
     * Клиент подтверждает предложенные стоимость и срок.
     *
     * @param id идентификатор заказа
     */
    @Transactional
    public void confirmTerms(Long id) {
        Order order = get(id);
        if (order.getStatus() != OrderStatus.NEW || order.getAgreementStatus() != AgreementStatus.PROPOSED) {
            throw new BusinessException("Нет условий, ожидающих подтверждения");
        }
        order.setAgreementStatus(AgreementStatus.CONFIRMED);
    }

    // ---------------------------------------------------------------- статусы

    private void move(Order order, OrderStatus next) {
        if (!order.getStatus().canMoveTo(next)) {
            throw new BusinessException("Недопустимый переход статуса: «" + order.getStatus().getTitle()
                    + "» → «" + next.getTitle() + "»");
        }
        order.setStatus(next);
    }

    /**
     * Принимает заказ (NEW → ACCEPTED). Индивидуальный заказ можно принять только после согласования.
     *
     * @param id идентификатор заказа
     */
    @Transactional
    public void accept(Long id) {
        Order order = get(id);
        if (order.getStatus() == OrderStatus.NEW && order.getAgreementStatus() != AgreementStatus.NOT_REQUIRED
                && order.getAgreementStatus() != AgreementStatus.CONFIRMED) {
            throw new BusinessException("Нельзя принять заказ: стоимость и срок индивидуальной работы ещё не согласованы с клиентом");
        }
        if (order.getStatus() == OrderStatus.NEW && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BusinessException("Нельзя принять заказ: он ещё не оплачен");
        }
        move(order, OrderStatus.ACCEPTED);
    }

    /** Передаёт заказ в работу (ACCEPTED → IN_PROGRESS). @param id идентификатор заказа */
    @Transactional
    public void start(Long id) {
        move(get(id), OrderStatus.IN_PROGRESS);
    }

    /** Отмечает заказ готовым (IN_PROGRESS → READY). @param id идентификатор заказа */
    @Transactional
    public void ready(Long id) {
        move(get(id), OrderStatus.READY);
    }

    /** Отменяет заказ (из NEW или ACCEPTED). @param id идентификатор заказа */
    @Transactional
    public void cancel(Long id) {
        Order order = get(id);
        move(order, OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
    }

    /**
     * Можно ли сейчас оплатить заказ: заказ активен, не оплачен, стоимость известна и (для индивидуальной работы) согласована.
     *
     * @param order заказ
     * @return true, если оплата доступна
     */
    public static boolean isPayable(Order order) {
        OrderStatus st = order.getStatus();
        boolean active = st == OrderStatus.NEW || st == OrderStatus.ACCEPTED
                || st == OrderStatus.IN_PROGRESS || st == OrderStatus.READY;
        boolean agreed = order.getAgreementStatus() == AgreementStatus.NOT_REQUIRED
                || order.getAgreementStatus() == AgreementStatus.CONFIRMED;
        boolean priced = order.getTotalPrice() != null && order.getTotalPrice().signum() > 0;
        return active && agreed && priced && order.getPaymentStatus() == PaymentStatus.UNPAID;
    }

    /**
     * Фиксирует оплату заказа (предоплата при оформлении либо оплата на месте) и формирует данные чека.
     *
     * @param id     идентификатор заказа
     * @param method способ оплаты для чека
     */
    @Transactional
    public void pay(Long id, String method) {
        Order order = get(id);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("Заказ уже оплачен");
        }
        if (!isPayable(order)) {
            throw new BusinessException("Оплата сейчас недоступна: заказ отменён, завершён либо стоимость ещё не согласована");
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        order.setPaymentMethod(method);
        tryComplete(order);
    }

    /**
     * Подтверждает выдачу оплаченного заказа клиенту.
     *
     * @param id идентификатор заказа
     */
    @Transactional
    public void issue(Long id) {
        Order order = get(id);
        if (order.getStatus() != OrderStatus.READY) {
            throw new BusinessException("Выдать можно только заказ, готовый к выдаче");
        }
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BusinessException("Нельзя выдать неоплаченный заказ");
        }
        order.setIssued(true);
        tryComplete(order);
    }

    /** COMPLETED устанавливается только когда заказ и оплачен, и выдан. */
    private void tryComplete(Order order) {
        if (order.getPaymentStatus() == PaymentStatus.PAID && order.isIssued()) {
            move(order, OrderStatus.COMPLETED);
        }
    }

    /**
     * Удаляет заказ (только администратор).
     *
     * @param id идентификатор заказа
     */
    @Transactional
    public void delete(Long id) {
        orders.delete(get(id));
    }

    /** @return количество заказов по каждому статусу (включая нулевые) */
    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> countsByStatus() {
        Map<OrderStatus, Long> map = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            map.put(s, 0L);
        }
        for (Object[] row : orders.countGroupedByStatus()) {
            map.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    /** @return количество заказов в статусе NEW */
    @Transactional(readOnly = true)
    public long countNew() {
        return orders.countByStatus(OrderStatus.NEW);
    }
}
