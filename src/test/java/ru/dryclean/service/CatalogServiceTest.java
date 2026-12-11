package ru.dryclean.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dryclean.dto.ServiceForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.CleaningService;
import ru.dryclean.repository.OrderItemRepository;
import ru.dryclean.repository.ServiceRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private ServiceRepository services;

    @Mock
    private OrderItemRepository items;

    private CatalogService catalogService;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService(services, items);
    }

    @Test
    void saveStandardServiceTrimsTextAndRoundsPrice() {
        ServiceForm form = new ServiceForm();
        form.setName("  Чистка пальто  ");
        form.setType("  Одежда  ");
        form.setPrice(new BigDecimal("450.126"));
        form.setDuration(3);
        form.setDescription("  Удаление загрязнений  ");

        catalogService.save(form);

        org.mockito.ArgumentCaptor<CleaningService> captor =
                org.mockito.ArgumentCaptor.forClass(CleaningService.class);
        verify(services).save(captor.capture());
        CleaningService saved = captor.getValue();
        assertEquals("Чистка пальто", saved.getName());
        assertEquals("Одежда", saved.getType());
        assertEquals(0, new BigDecimal("450.13").compareTo(saved.getPrice()));
        assertEquals(3, saved.getDuration());
        assertEquals("Удаление загрязнений", saved.getDescription());
    }

    @Test
    void saveRejectsZeroPrice() {
        ServiceForm form = validStandardForm();
        form.setPrice(BigDecimal.ZERO);

        assertThrows(BusinessException.class, () -> catalogService.save(form));
        verify(services, never()).save(any(CleaningService.class));
    }

    @Test
    void saveRejectsInvalidDuration() {
        ServiceForm form = validStandardForm();
        form.setDuration(0);

        assertThrows(BusinessException.class, () -> catalogService.save(form));
        verify(services, never()).save(any(CleaningService.class));
    }

    @Test
    void saveCustomServiceDoesNotSetPriceOrDuration() {
        ServiceForm form = new ServiceForm();
        form.setName("Индивидуальная работа");
        form.setType("Другое");
        form.setCustom(true);

        catalogService.save(form);

        org.mockito.ArgumentCaptor<CleaningService> captor =
                org.mockito.ArgumentCaptor.forClass(CleaningService.class);
        verify(services).save(captor.capture());
        assertTrue(captor.getValue().isCustom());
        assertNull(captor.getValue().getPrice());
        assertNull(captor.getValue().getDuration());
    }

    @Test
    void deleteRejectsCustomService() {
        CleaningService custom = new CleaningService();
        custom.setId(5L);
        custom.setCustom(true);
        when(services.findById(5L)).thenReturn(Optional.of(custom));

        assertThrows(BusinessException.class, () -> catalogService.delete(5L));
        verify(services, never()).delete(any(CleaningService.class));
    }

    private ServiceForm validStandardForm() {
        ServiceForm form = new ServiceForm();
        form.setName("Стирка");
        form.setType("Одежда");
        form.setPrice(new BigDecimal("300.00"));
        form.setDuration(2);
        return form;
    }
}
