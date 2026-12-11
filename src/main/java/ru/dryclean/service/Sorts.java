package ru.dryclean.service;

import org.springframework.data.domain.Sort;

import java.util.Map;

/** Безопасное построение сортировки: допускаются только заранее заданные поля. */
public final class Sorts {

    private Sorts() {
    }

    /**
     * Строит {@link Sort} по параметрам запроса.
     *
     * @param key        ключ сортировки из запроса
     * @param dir        направление: {@code asc} или {@code desc}
     * @param allowed    соответствие ключей свойствам сущности
     * @param defaultKey ключ по умолчанию
     * @return объект сортировки
     */
    public static Sort of(String key, String dir, Map<String, String> allowed, String defaultKey) {
        String property = allowed.get(key);
        if (property == null) {
            property = allowed.get(defaultKey);
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, property);
    }
}
