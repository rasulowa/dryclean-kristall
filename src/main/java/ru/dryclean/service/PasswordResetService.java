package ru.dryclean.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.AppUser;
import ru.dryclean.model.Client;
import ru.dryclean.repository.ClientRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Восстановление пароля по коду из письма: e-mail → код → новый пароль.
 * Код шестизначный, действует 10 минут, повторная отправка возможна через 30 секунд,
 * после 5 неверных попыток код аннулируется.
 */
@Service
public class PasswordResetService {

    public static final int RESEND_SECONDS = 30;
    private static final Duration LIFETIME = Duration.ofMinutes(10);
    private static final int MAX_ATTEMPTS = 5;

    private static final class Pending {
        String code;
        Instant expires;
        int attempts;
        boolean verified;
    }

    private final ClientRepository clients;
    private final PasswordEncoder encoder;
    private final MailService mail;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastSent = new ConcurrentHashMap<>();

    public PasswordResetService(ClientRepository clients, PasswordEncoder encoder, MailService mail) {
        this.clients = clients;
        this.encoder = encoder;
        this.mail = mail;
    }

    private static String norm(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Отправляет код на e-mail. Для неизвестного адреса ответ такой же, как для известного,
     * чтобы нельзя было выяснить, зарегистрирован ли адрес.
     *
     * @param email адрес из регистрации
     */
    public synchronized void sendCode(String email) {
        String key = norm(email);
        long left = secondsUntilResend(key);
        if (left > 0) {
            throw new BusinessException("Отправить код повторно можно через " + left + " сек.");
        }
        Instant now = Instant.now();
        lastSent.values().removeIf(t -> Duration.between(t, now).getSeconds() > 3600);
        pending.values().removeIf(p -> now.isAfter(p.expires));
        lastSent.put(key, now);
        Client card = clients.findFirstByEmailIgnoreCase(key).orElse(null);
        if (card == null || card.getUser() == null || !card.getUser().isEnabled()) {
            pending.remove(key);
            return;
        }
        Pending p = new Pending();
        p.code = String.format("%06d", random.nextInt(1_000_000));
        p.expires = Instant.now().plus(LIFETIME);
        pending.put(key, p);
        mail.sendCode(card.getEmail(), p.code);
    }

    /** @return сколько секунд осталось до возможности повторной отправки (0 — можно отправлять) */
    public long secondsUntilResend(String email) {
        Instant t = lastSent.get(norm(email));
        if (t == null) {
            return 0;
        }
        long left = RESEND_SECONDS - Duration.between(t, Instant.now()).getSeconds();
        return Math.max(left, 0);
    }

    /** @return код для показа на странице в демонстрационном режиме, иначе null */
    public String demoCode(String email) {
        Pending p = pending.get(norm(email));
        return (!mail.isEnabled() && p != null) ? p.code : null;
    }

    /** @return true, если почта настроена и письма уходят на самом деле */
    public boolean isMailEnabled() {
        return mail.isEnabled();
    }

    /**
     * Проверяет введённый код.
     *
     * @param email e-mail
     * @param code  код из письма
     */
    public synchronized void verify(String email, String code) {
        String key = norm(email);
        Pending p = pending.get(key);
        if (p == null || Instant.now().isAfter(p.expires)) {
            pending.remove(key);
            throw new BusinessException("Код недействителен или истёк. Запросите новый код.");
        }
        if (code == null || !p.code.equals(code.trim())) {
            p.attempts++;
            if (p.attempts >= MAX_ATTEMPTS) {
                pending.remove(key);
                throw new BusinessException("Слишком много неверных попыток. Запросите новый код.");
            }
            throw new BusinessException("Неверный код. Осталось попыток: " + (MAX_ATTEMPTS - p.attempts));
        }
        p.verified = true;
    }

    /** @return true, если код для этого адреса уже подтверждён */
    public boolean isVerified(String email) {
        Pending p = pending.get(norm(email));
        return p != null && p.verified && Instant.now().isBefore(p.expires);
    }

    /**
     * Устанавливает новый пароль после подтверждения кода.
     *
     * @param email           e-mail
     * @param password        новый пароль
     * @param confirmPassword повтор пароля
     */
    @Transactional
    public synchronized void changePassword(String email, String password, String confirmPassword) {
        if (!isVerified(email)) {
            throw new BusinessException("Сначала подтвердите код из письма.");
        }
        if (password == null || password.length() < 6 || password.length() > 64) {
            throw new BusinessException("Пароль должен содержать от 6 до 64 символов");
        }
        if (!password.equals(confirmPassword)) {
            throw new BusinessException("Пароли не совпадают");
        }
        Client card = clients.findFirstByEmailIgnoreCase(norm(email))
                .orElseThrow(() -> new BusinessException("Учётная запись не найдена"));
        AppUser user = card.getUser();
        user.setPasswordHash(encoder.encode(password));
        pending.remove(norm(email));
        lastSent.remove(norm(email));
    }

    /** Скрывает часть адреса: iv***@example.com. */
    public static String mask(String email) {
        String e = email == null ? "" : email.trim();
        int at = e.indexOf('@');
        if (at <= 1) {
            return e;
        }
        return e.substring(0, Math.min(2, at)) + "***" + e.substring(at);
    }
}
