package ru.dryclean.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.OrderForm;
import ru.dryclean.dto.ProposalForm;
import ru.dryclean.model.*;
import ru.dryclean.repository.ClientRepository;
import ru.dryclean.repository.RoleRepository;
import ru.dryclean.repository.ServiceRepository;
import ru.dryclean.repository.UserRepository;
import ru.dryclean.service.OrderService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Предварительное заполнение таблиц: роли, тестовые пользователи, прейскурант и демонстрационные заказы.
 * Выполняется только при пустой базе данных.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roles;
    private final UserRepository users;
    private final ClientRepository clients;
    private final ServiceRepository services;
    private final OrderService orderService;
    private final PasswordEncoder encoder;

    public DataInitializer(RoleRepository roles, UserRepository users, ClientRepository clients,
                           ServiceRepository services, OrderService orderService, PasswordEncoder encoder) {
        this.roles = roles;
        this.users = users;
        this.clients = clients;
        this.services = services;
        this.orderService = orderService;
        this.encoder = encoder;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void run(String... args) {
        if (roles.count() > 0) {
            return;
        }
        Role client = roles.save(new Role(Role.CLIENT));
        Role manager = roles.save(new Role(Role.MANAGER));
        Role admin = roles.save(new Role(Role.ADMIN));

        user("admin", "admin123", admin);
        user("manager", "manager123", manager);
        Client ivan = clientCard(user("client", "client123", client), "Иванов Иван Иванович", "+7 900 111-22-33", "ivanov@example.com");
        Client maria = clientCard(user("maria", "maria123", client), "Петрова Мария Сергеевна", "+7 900 444-55-66", "petrova@example.com");
        Client oleg = clientCard(user("oleg", "oleg123", client), "Смирнов Олег Андреевич", "+7 900 777-88-99", "smirnov@example.com");

        Map<String, CleaningService> s = new HashMap<>();
        add(s, "Химчистка одежды", "Одежда", "1200", 3, "Профессиональная химчистка костюмов, платьев, пиджаков и другой одежды.");
        add(s, "Аквачистка", "Одежда", "1000", 2, "Бережная влажная чистка деликатных тканей водой с использованием специальных средств.");
        add(s, "Стирка", "Одежда", "650", 2, "Машинная стирка с последующей сушкой.");
        add(s, "Удаление пятен", "Одежда", "800", 3, "Выведение пятен различного происхождения с сохранением ткани.");
        add(s, "Глажка и отпаривание", "Одежда", "400", 1, "Глажка и отпаривание готовых изделий.");
        add(s, "Чистка обуви", "Обувь", "1000", 3, "Чистка и уход за обувью из различных материалов.");
        add(s, "Чистка ковров", "Текстиль", "1600", 5, "Глубокая чистка ковров и ковровых покрытий.");
        add(s, "Чистка штор", "Текстиль", "1500", 4, "Чистка штор и портьер без потери формы и цвета.");
        add(s, "Чистка мягкой мебели", "Мебель", "2500", 5, "Чистка диванов, кресел и другой мягкой мебели.");
        add(s, "Чистка верхней одежды", "Одежда", "1600", 4, "Чистка пуховиков, курток, пальто и плащей.");
        add(s, "Чистка кожаных изделий", "Кожа и мех", "2000", 5, "Чистка и обновление изделий из натуральной кожи.");
        add(s, "Чистка меховых изделий", "Кожа и мех", "2900", 7, "Бережная чистка изделий из натурального меха.");
        add(s, "Чистка сумок", "Аксессуары", "1600", 4, "Чистка сумок из кожи, текстиля и других материалов.");
        CleaningService other = new CleaningService();
        other.setName("Другая услуга");
        other.setType("Прочее");
        other.setCustom(true);
        other.setDescription("Нестандартная работа. Стоимость и срок определяет менеджер после изучения вашего описания.");
        services.save(other);
        s.put("OTHER", other);

        // Демонстрационные заказы в разных статусах
        Order o1 = order(ivan, "", item(s, "Химчистка одежды", 2), item(s, "Чистка обуви", 1));          // стандартный, NEW
        Order o2 = order(maria, "", item(s, "Чистка ковров", 1), item(s, "Чистка штор", 2));
        orderService.pay(o2.getId(), "Банковская карта •••• 4242");
        orderService.accept(o2.getId());
        orderService.start(o2.getId());
        Order o3 = order(oleg, "", item(s, "Стирка", 3), item(s, "Глажка и отпаривание", 3));
        orderService.pay(o3.getId(), "Банковская карта •••• 1881");
        orderService.accept(o3.getId());
        orderService.start(o3.getId());
        orderService.ready(o3.getId());
        Order o4 = order(ivan, "", item(s, "Чистка верхней одежды", 1));
        orderService.pay(o4.getId(), "Банковская карта •••• 4242");
        orderService.accept(o4.getId());
        orderService.start(o4.getId());
        orderService.ready(o4.getId());
        orderService.issue(o4.getId());                                                                    // COMPLETED
        Order o5 = order(maria, "Необходимо удалить сложное пятно с дивана и восстановить внешний вид ткани.",
                item(s, "OTHER", 1));                                                                      // ждёт оценки
        Order o6 = order(oleg, "Реставрация цвета на кожаной куртке после выцветания на солнце.", item(s, "OTHER", 1));
        ProposalForm pf = new ProposalForm();
        ProposalForm.ItemTerms t = new ProposalForm.ItemTerms();
        t.setItemId(orderService.get(o6.getId()).getItems().get(0).getId());
        t.setPrice(new BigDecimal("3500"));
        t.setDuration(6);
        pf.getItems().add(t);
        pf.setManagerComment("Потребуется специальная краска, срок — 6 дней.");
        orderService.proposeTerms(o6.getId(), pf);                                                          // условия предложены
        Order o7 = order(ivan, "", item(s, "Чистка сумок", 1));
        orderService.cancel(o7.getId());
        log.info("База данных заполнена начальными данными. Заказов: {}", List.of(o1, o2, o3, o4, o5, o6, o7).size());
    }

    private AppUser user(String username, String password, Role role) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setEnabled(true);
        return users.save(u);
    }

    private Client clientCard(AppUser u, String fullName, String phone, String email) {
        Client c = new Client();
        c.setFullName(fullName);
        c.setPhone(phone);
        c.setEmail(email);
        c.setUser(u);
        return clients.save(c);
    }

    private void add(Map<String, CleaningService> map, String name, String type, String price, int days, String desc) {
        CleaningService s = new CleaningService();
        s.setName(name);
        s.setType(type);
        s.setPrice(new BigDecimal(price));
        s.setDuration(days);
        s.setDescription(desc);
        services.save(s);
        map.put(name, s);
    }

    private OrderForm.ItemForm item(Map<String, CleaningService> s, String name, int qty) {
        OrderForm.ItemForm i = new OrderForm.ItemForm();
        i.setServiceId(s.get(name).getId());
        i.setQuantity(qty);
        return i;
    }

    private Order order(Client c, String comment, OrderForm.ItemForm... items) {
        OrderForm f = new OrderForm();
        f.setComment(comment);
        f.getItems().addAll(List.of(items));
        return orderService.create(c, f);
    }
}
