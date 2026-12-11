package ru.dryclean.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.CleaningService;

import java.util.List;

/** Доступ к услугам химчистки. */
public interface ServiceRepository extends JpaRepository<CleaningService, Long> {

    /** Поиск по названию, типу или описанию. */
    @Query("select s from CleaningService s where lower(s.name) like lower(concat('%', :q, '%')) "
            + "or lower(s.type) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(s.description, '')) like lower(concat('%', :q, '%'))")
    List<CleaningService> search(@Param("q") String q, Sort sort);

    long countByCustomTrue();
}
