package ru.dryclean.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.AdminUserForm;
import ru.dryclean.dto.RegistrationForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.ResourceNotFoundException;
import ru.dryclean.model.AppUser;
import ru.dryclean.model.Client;
import ru.dryclean.model.Role;
import ru.dryclean.repository.ClientRepository;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.RoleRepository;
import ru.dryclean.repository.UserRepository;

import java.util.List;
import java.util.Map;

/**
 * Управление пользователями, ролями и карточками клиентов; источник данных для Spring Security.
 */
@Service
public class UserService implements UserDetailsService {

    private static final Map<String, String> USER_SORT = Map.of(
            "username", "username", "role", "role.name", "status", "enabled");
    private static final Map<String, String> CLIENT_SORT = Map.of(
            "name", "fullName", "phone", "phone", "email", "email");

    private final UserRepository users;
    private final RoleRepository roles;
    private final ClientRepository clients;
    private final OrderRepository orders;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, RoleRepository roles, ClientRepository clients,
                       OrderRepository orders, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.clients = clients;
        this.orders = orders;
        this.encoder = encoder;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser u = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        return User.withUsername(u.getUsername())
                .password(u.getPasswordHash())
                .roles(u.getRole().getName())
                .disabled(!u.isEnabled())
                .build();
    }

    /**
     * Регистрирует нового клиента: создаёт учётную запись с ролью CLIENT и карточку клиента.
     *
     * @param form данные регистрации
     * @return созданная учётная запись
     */
    @Transactional
    public AppUser registerClient(RegistrationForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Пароли не совпадают");
        }
        String email = blankToNull(form.getEmail());
        if (email != null && clients.findFirstByEmailIgnoreCase(email).isPresent()) {
            throw new BusinessException("Этот e-mail уже зарегистрирован");
        }
        AppUser user = createUser(form.getUsername().trim(), form.getPassword(), Role.CLIENT);
        saveClientCard(user, form.getFullName(), form.getPhone(), form.getEmail());
        return user;
    }

    /**
     * Создаёт пользователя по запросу администратора.
     *
     * @param form данные формы
     */
    @Transactional
    public void createByAdmin(AdminUserForm form) {
        AppUser user = createUser(form.getUsername().trim(), form.getPassword(), form.getRole());
        if (Role.CLIENT.equals(form.getRole())) {
            String name = form.getFullName() == null || form.getFullName().isBlank()
                    ? form.getUsername() : form.getFullName().trim();
            saveClientCard(user, name, null, null);
        }
    }

    private AppUser createUser(String username, String rawPassword, String roleName) {
        if (users.existsByUsername(username)) {
            throw new BusinessException("Логин «" + username + "» уже занят");
        }
        Role role = roles.findByName(roleName).orElseThrow(() -> new BusinessException("Роль не найдена"));
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        return users.save(user);
    }

    private void saveClientCard(AppUser user, String fullName, String phone, String email) {
        Client c = new Client();
        c.setFullName(fullName.trim());
        c.setPhone(blankToNull(phone));
        c.setEmail(blankToNull(email));
        c.setUser(user);
        clients.save(c);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    // ------------------------------------------------------------ чтение

    /**
     * Возвращает карточку клиента для текущего пользователя.
     *
     * @param username имя входа
     * @return карточка клиента
     */
    @Transactional(readOnly = true)
    public Client clientOf(String username) {
        AppUser u = users.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        return clients.findByUser(u)
                .orElseThrow(() -> new BusinessException("Для вашей учётной записи не создана карточка клиента"));
    }

    /**
     * Список пользователей с поиском и сортировкой.
     *
     * @param q    часть имени входа
     * @param sort ключ сортировки
     * @param dir  направление
     * @return пользователи
     */
    @Transactional(readOnly = true)
    public List<AppUser> searchUsers(String q, String sort, String dir) {
        var order = Sorts.of(sort, dir, USER_SORT, "username");
        return q == null || q.isBlank() ? users.findAll(order) : users.search(q.trim(), order);
    }

    /**
     * Список клиентов с поиском и сортировкой.
     *
     * @param q    часть ФИО, телефона или e-mail
     * @param sort ключ сортировки
     * @param dir  направление
     * @return клиенты
     */
    @Transactional(readOnly = true)
    public List<Client> searchClients(String q, String sort, String dir) {
        var order = Sorts.of(sort, dir, CLIENT_SORT, "name");
        return q == null || q.isBlank() ? clients.findAll(order) : clients.search(q.trim(), order);
    }

    /**
     * Количество заказов клиента.
     *
     * @param client клиент
     * @return число заказов
     */
    @Transactional(readOnly = true)
    public long ordersCount(Client client) {
        return orders.countByClient(client);
    }

    /**
     * Карточка клиента по идентификатору.
     *
     * @param id идентификатор клиента
     * @return клиент
     */
    @Transactional(readOnly = true)
    public Client getClient(Long id) {
        return clients.findById(id).orElseThrow(() -> new ResourceNotFoundException("Клиент не найден"));
    }

    /** @return общее число пользователей */
    @Transactional(readOnly = true)
    public long countUsers() {
        return users.count();
    }

    // ------------------------------------------------------------ изменение

    /**
     * Меняет роль пользователя. Свою роль менять нельзя.
     *
     * @param id          идентификатор пользователя
     * @param roleName    новая роль
     * @param currentUser имя текущего администратора
     */
    @Transactional
    public void changeRole(Long id, String roleName, String currentUser) {
        AppUser u = find(id);
        if (u.getUsername().equals(currentUser)) {
            throw new BusinessException("Нельзя изменить собственную роль");
        }
        Role role = roles.findByName(roleName).orElseThrow(() -> new BusinessException("Роль не найдена"));
        u.setRole(role);
    }

    /**
     * Включает или отключает учётную запись. Свою запись отключить нельзя.
     *
     * @param id          идентификатор пользователя
     * @param currentUser имя текущего администратора
     */
    @Transactional
    public void toggleEnabled(Long id, String currentUser) {
        AppUser u = find(id);
        if (u.getUsername().equals(currentUser)) {
            throw new BusinessException("Нельзя отключить собственную учётную запись");
        }
        u.setEnabled(!u.isEnabled());
    }

    /**
     * Удаляет пользователя. Пользователя с заказами удалить нельзя — его можно отключить.
     *
     * @param id          идентификатор пользователя
     * @param currentUser имя текущего администратора
     */
    @Transactional
    public void delete(Long id, String currentUser) {
        AppUser u = find(id);
        if (u.getUsername().equals(currentUser)) {
            throw new BusinessException("Нельзя удалить собственную учётную запись");
        }
        var card = clients.findByUser(u);
        if (card.isPresent()) {
            if (orders.countByClient(card.get()) > 0) {
                throw new BusinessException("У пользователя есть заказы, удаление невозможно. Отключите учётную запись.");
            }
            clients.delete(card.get());
        }
        users.delete(u);
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }
}
