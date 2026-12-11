package ru.dryclean.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.dryclean.service.StatsService;

/**
 * Страница статистики с гистограммой по статусам заказов.
 */
@Controller
public class StatsController {

    private final StatsService stats;

    public StatsController(StatsService stats) {
        this.stats = stats;
    }

    /** Показывает статистические показатели. */
    @GetMapping("/stats")
    public String stats(Model model) {
        model.addAttribute("stats", stats.collect());
        return "stats";
    }
}
