package ru.dryclean.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.AppUser;

import java.util.List;
import java.util.Optional;

/** Доступ к учётным записям. */
public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    /** Поиск по части имени входа с сортировкой. Параметры передаются безопасно (без SQL-инъекций). */
    @Query("select u from AppUser u where lower(u.username) like lower(concat('%', :q, '%'))")
    List<AppUser> search(@Param("q") String q, Sort sort);
}
