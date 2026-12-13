package com.example.solrsearch;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SearchController {

    private static final int PAGE_SIZE = 10;

    /** 片方の Solr の検索結果。失敗した場合は result が null で error にメッセージが入る。 */
    public record Pane(SearchService.Result result, String error, int totalPages) {}

    private final Solr9SearchService solr9SearchService;
    private final Solr6SearchService solr6SearchService;

    public SearchController(Solr9SearchService solr9SearchService, Solr6SearchService solr6SearchService) {
        this.solr9SearchService = solr9SearchService;
        this.solr6SearchService = solr6SearchService;
    }

    @GetMapping("/")
    public String search(@RequestParam(name = "q", defaultValue = "") String keyword,
                         @RequestParam(name = "page", defaultValue = "1") int requestedPage,
                         Model model) {
        model.addAttribute("keyword", keyword);
        if (keyword.isBlank()) {
            return "search";
        }

        int currentPage = Math.max(requestedPage, 1);
        Pane solr9Pane = searchPane(solr9SearchService, keyword.trim(), currentPage);
        Pane solr6Pane = searchPane(solr6SearchService, keyword.trim(), currentPage);
        model.addAttribute("solr9", solr9Pane);
        model.addAttribute("solr6", solr6Pane);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", Math.max(solr9Pane.totalPages(), solr6Pane.totalPages()));
        return "search";
    }

    private static Pane searchPane(SearchService searchService, String keyword, int currentPage) {
        try {
            var result = searchService.search(keyword, (currentPage - 1) * PAGE_SIZE, PAGE_SIZE);
            return new Pane(result, null, (int) Math.ceil(result.totalHits() / (double) PAGE_SIZE));
        } catch (Exception exception) {
            return new Pane(null, "検索に失敗しました: " + exception.getMessage(), 0);
        }
    }
}
