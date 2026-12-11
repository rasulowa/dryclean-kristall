package ru.dryclean;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа в информационно-справочную систему химчистки.
 */
@SpringBootApplication
public class DrycleanApplication {

    /**
     * Запускает приложение Spring Boot.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SpringApplication.run(DrycleanApplication.class, args);
    }
}
