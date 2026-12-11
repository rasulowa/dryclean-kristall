package ru.dryclean.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.dryclean.service.CatalogService;

/**
 * Каталог услуг (доступен всем авторизованным пользователям).
 */
@Controller
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** Таблица услуг с поиском и сортировкой. */
    @GetMapping("/services")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "name") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        model.addAttribute("services", catalog.search(q, sort, dir));
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        return "services/list";
    }
}
