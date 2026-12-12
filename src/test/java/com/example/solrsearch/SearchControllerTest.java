package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

class SearchControllerTest {

    private final SearchService searchService = mock(SearchService.class);
    private final SearchController searchController = new SearchController(searchService);

    @Test
    void blankKeywordDoesNotSearch() {
        Model model = new ExtendedModelMap();

        String viewName = searchController.search("  ", 1, model);

        assertThat(viewName).isEqualTo("search");
        assertThat(model.getAttribute("keyword")).isEqualTo("  ");
        assertThat(model.containsAttribute("result")).isFalse();
        verifyNoInteractions(searchService);
    }

    @Test
    void keywordSearchesWithTrimmedKeywordAndPaging() throws Exception {
        SearchService.Result result = new SearchService.Result(25, 3, List.of());
        when(searchService.search("solr", 10, 10)).thenReturn(result);
        Model model = new ExtendedModelMap();

        String viewName = searchController.search(" solr ", 2, model);

        assertThat(viewName).isEqualTo("search");
        assertThat(model.getAttribute("result")).isEqualTo(result);
        assertThat(model.getAttribute("currentPage")).isEqualTo(2);
        assertThat(model.getAttribute("totalPages")).isEqualTo(3);
    }

    @Test
    void pageBelowOneIsTreatedAsFirstPage() throws Exception {
        when(searchService.search("solr", 0, 10)).thenReturn(new SearchService.Result(0, 1, List.of()));
        Model model = new ExtendedModelMap();

        searchController.search("solr", 0, model);

        verify(searchService).search("solr", 0, 10);
        assertThat(model.getAttribute("currentPage")).isEqualTo(1);
        assertThat(model.getAttribute("totalPages")).isEqualTo(0);
    }

    @Test
    void searchFailureIsShownAsErrorMessage() throws Exception {
        when(searchService.search("solr", 0, 10)).thenThrow(new java.io.IOException("接続不可"));
        Model model = new ExtendedModelMap();

        String viewName = searchController.search("solr", 1, model);

        assertThat(viewName).isEqualTo("search");
        assertThat((String) model.getAttribute("error")).contains("接続不可");
        assertThat(model.containsAttribute("result")).isFalse();
    }
}
