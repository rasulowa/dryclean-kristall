package ru.dryclean.model;

import jakarta.persistence.*;

/**
 * Роль пользователя (CLIENT, MANAGER, ADMIN).
 */
@Entity
@Table(name = "roles")
public class Role {

    public static final String CLIENT = "CLIENT";
    public static final String MANAGER = "MANAGER";
    public static final String ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String name;

    public Role() {
    }

    public Role(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    /** @return название роли на русском языке */
    public String getTitle() {
        switch (name) {
            case MANAGER: return "Менеджер";
            case ADMIN: return "Администратор";
            default: return "Клиент";
        }
    }
}
