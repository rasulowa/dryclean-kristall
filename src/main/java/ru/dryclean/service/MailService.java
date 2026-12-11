package ru.dryclean.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import ru.dryclean.exception.BusinessException;

/**
 * Отправка писем. Если почтовый сервер не настроен (не задан {@code spring.mail.host}),
 * система работает в демонстрационном режиме: письмо не отправляется, код пишется в журнал и показывается на странице.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${app.mail.from:noreply@dryclean.local}") String from) {
        this.sender = sender;
        this.from = from;
    }

    /** @return true, если настроена реальная отправка почты */
    public boolean isEnabled() {
        return sender.getIfAvailable() != null;
    }

    /**
     * Отправляет код подтверждения.
     *
     * @param to   адрес получателя
     * @param code шестизначный код
     */
    public void sendCode(String to, String code) {
        JavaMailSender s = sender.getIfAvailable();
        if (s == null) {
            log.warn("Демо-режим: код восстановления пароля для {} — {}", to, code);
            return;
        }
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(to);
        m.setSubject("Кристалл: код восстановления пароля");
        m.setText("Ваш код подтверждения: " + code + "\nКод действует 10 минут. "
                + "Если вы не запрашивали восстановление пароля, просто проигнорируйте это письмо.");
        try {
            s.send(m);
        } catch (MailException e) {
            log.error("Не удалось отправить письмо на {}", to, e);
            throw new BusinessException("Не удалось отправить письмо. Попробуйте позже.");
        }
    }
}
