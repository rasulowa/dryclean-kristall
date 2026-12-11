package ru.dryclean.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверка номера карты (алгоритм Луна) и срока действия. */
class PaymentFormTest {

    @Test
    void validCardPassesLuhn() {
        PaymentForm f = new PaymentForm();
        f.setCardNumber("4242 4242 4242 4242");
        assertTrue(f.isCardNumberValid());
    }

    @Test
    void wrongCardFailsLuhn() {
        PaymentForm f = new PaymentForm();
        f.setCardNumber("4242 4242 4242 4241");
        assertFalse(f.isCardNumberValid());
    }

    @Test
    void expiredCardIsRejected() {
        PaymentForm f = new PaymentForm();
        f.setExpiry("01/20");
        assertFalse(f.isExpiryValid());
        f.setExpiry("12/99");
        assertTrue(f.isExpiryValid());
    }
}
