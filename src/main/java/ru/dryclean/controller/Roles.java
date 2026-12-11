package ru.dryclean.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/** Вспомогательные проверки ролей текущего пользователя. */
final class Roles {

    private Roles() {
    }

    /** @return {@code true}, если пользователь — менеджер или администратор */
    static boolean isStaff(Authentication auth) {
        for (GrantedAuthority a : auth.getAuthorities()) {
            if (a.getAuthority().equals("ROLE_MANAGER") || a.getAuthority().equals("ROLE_ADMIN")) {
                return true;
            }
        }
        return false;
    }

    /** @return {@code true}, если пользователь — администратор */
    static boolean isAdmin(Authentication auth) {
        for (GrantedAuthority a : auth.getAuthorities()) {
            if (a.getAuthority().equals("ROLE_ADMIN")) {
                return true;
            }
        }
        return false;
    }
}
