package com.example.solrsearch;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SearchController {

    private static final int PAGE_SIZE = 10;

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/")
    public String search(@RequestParam(name = "q", defaultValue = "") String keyword,
                         @RequestParam(name = "page", defaultValue = "1") int requestedPage,
                         Model model) {
        model.addAttribute("keyword", keyword);
        if (!keyword.isBlank()) {
            int currentPage = Math.max(requestedPage, 1);
            try {
                var result = searchService.search(keyword.trim(), (currentPage - 1) * PAGE_SIZE, PAGE_SIZE);
                model.addAttribute("result", result);
                model.addAttribute("currentPage", currentPage);
                model.addAttribute("totalPages", (int) Math.ceil(result.totalHits() / (double) PAGE_SIZE));
            } catch (Exception exception) {
                model.addAttribute("error", "検索に失敗しました: " + exception.getMessage());
            }
        }
        return "search";
    }
}
