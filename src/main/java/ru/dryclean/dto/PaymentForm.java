package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.YearMonth;

/**
 * Данные банковской карты для имитации онлайн-оплаты. Данные карты нигде не сохраняются и не записываются в журнал.
 */
public class PaymentForm {

    @NotBlank(message = "Введите номер карты")
    @Pattern(regexp = "[0-9 ]{16,23}", message = "Номер карты должен содержать 16 цифр")
    private String cardNumber;

    @NotBlank(message = "Введите имя владельца")
    @Pattern(regexp = "[A-Za-zА-Яа-яЁё .'-]{2,40}", message = "Имя владельца: буквы, от 2 до 40 символов")
    private String holder;

    @NotBlank(message = "Введите срок действия")
    @Pattern(regexp = "(0[1-9]|1[0-2])/[0-9]{2}", message = "Срок действия в формате ММ/ГГ")
    private String expiry;

    @NotBlank(message = "Введите CVC")
    @Pattern(regexp = "[0-9]{3}", message = "CVC состоит из 3 цифр")
    private String cvc;

    /** @return true, если номер проходит проверку по алгоритму Луна */
    public boolean isCardNumberValid() {
        if (cardNumber == null) {
            return false;
        }
        String digits = cardNumber.replace(" ", "");
        if (!digits.matches("[0-9]{16}")) {
            return false;
        }
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    /** @return true, если срок действия карты не истёк */
    public boolean isExpiryValid() {
        if (expiry == null || !expiry.matches("(0[1-9]|1[0-2])/[0-9]{2}")) {
            return false;
        }
        int month = Integer.parseInt(expiry.substring(0, 2));
        int year = 2000 + Integer.parseInt(expiry.substring(3));
        return !YearMonth.of(year, month).isBefore(YearMonth.now());
    }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }
    public String getHolder() { return holder; }
    public void setHolder(String holder) { this.holder = holder; }
    public String getExpiry() { return expiry; }
    public void setExpiry(String expiry) { this.expiry = expiry; }
    public String getCvc() { return cvc; }
    public void setCvc(String cvc) { this.cvc = cvc; }
}
