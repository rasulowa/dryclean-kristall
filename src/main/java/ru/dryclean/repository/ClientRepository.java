package ru.dryclean.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.AppUser;
import ru.dryclean.model.Client;

import java.util.List;
import java.util.Optional;

/** Доступ к карточкам клиентов. */
public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByUser(AppUser user);

    /** Поиск карточки клиента по e-mail без учёта регистра (восстановление пароля). */
    Optional<Client> findFirstByEmailIgnoreCase(String email);

    /** Поиск по ФИО, телефону или e-mail. */
    @Query("select c from Client c where lower(c.fullName) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(c.phone, '')) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(c.email, '')) like lower(concat('%', :q, '%'))")
    List<Client> search(@Param("q") String q, Sort sort);
}
