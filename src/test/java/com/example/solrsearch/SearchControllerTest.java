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

    private final Solr9SearchService solr9SearchService = mock(Solr9SearchService.class);
    private final Solr6SearchService solr6SearchService = mock(Solr6SearchService.class);
    private final SearchController searchController = new SearchController(solr9SearchService, solr6SearchService);

    private static SearchController.Pane pane(Model model, String attributeName) {
        return (SearchController.Pane) model.getAttribute(attributeName);
    }

    @Test
    void blankKeywordDoesNotSearch() {
        Model model = new ExtendedModelMap();

        String viewName = searchController.search("  ", 1, model);

        assertThat(viewName).isEqualTo("search");
        assertThat(model.getAttribute("keyword")).isEqualTo("  ");
        assertThat(model.containsAttribute("solr9")).isFalse();
        assertThat(model.containsAttribute("solr6")).isFalse();
        verifyNoInteractions(solr9SearchService, solr6SearchService);
    }

    @Test
    void keywordSearchesBothSolrsWithTrimmedKeywordAndPaging() throws Exception {
        SearchService.Result solr9Result = new SearchService.Result(25, 3, List.of());
        SearchService.Result solr6Result = new SearchService.Result(5, 9, List.of());
        when(solr9SearchService.search("solr", 10, 10)).thenReturn(solr9Result);
        when(solr6SearchService.search("solr", 10, 10)).thenReturn(solr6Result);
        Model model = new ExtendedModelMap();

        String viewName = searchController.search(" solr ", 2, model);

        assertThat(viewName).isEqualTo("search");
        assertThat(pane(model, "solr9").result()).isEqualTo(solr9Result);
        assertThat(pane(model, "solr9").totalPages()).isEqualTo(3);
        assertThat(pane(model, "solr6").result()).isEqualTo(solr6Result);
        assertThat(pane(model, "solr6").totalPages()).isEqualTo(1);
        assertThat(model.getAttribute("currentPage")).isEqualTo(2);
        assertThat(model.getAttribute("totalPages")).isEqualTo(3);
    }

    @Test
    void totalPagesIsTheLargerOfBothSolrs() throws Exception {
        when(solr9SearchService.search("solr", 0, 10)).thenReturn(new SearchService.Result(5, 1, List.of()));
        when(solr6SearchService.search("solr", 0, 10)).thenReturn(new SearchService.Result(25, 1, List.of()));
        Model model = new ExtendedModelMap();

        searchController.search("solr", 1, model);

        assertThat(model.getAttribute("totalPages")).isEqualTo(3);
    }

    @Test
    void pageBelowOneIsTreatedAsFirstPage() throws Exception {
        when(solr9SearchService.search("solr", 0, 10)).thenReturn(new SearchService.Result(0, 1, List.of()));
        when(solr6SearchService.search("solr", 0, 10)).thenReturn(new SearchService.Result(0, 1, List.of()));
        Model model = new ExtendedModelMap();

        searchController.search("solr", 0, model);

        verify(solr9SearchService).search("solr", 0, 10);
        verify(solr6SearchService).search("solr", 0, 10);
        assertThat(model.getAttribute("currentPage")).isEqualTo(1);
        assertThat(model.getAttribute("totalPages")).isEqualTo(0);
    }

    @Test
    void failureOfOneSolrDoesNotHideTheOther() throws Exception {
        SearchService.Result solr9Result = new SearchService.Result(1, 1, List.of());
        when(solr9SearchService.search("solr", 0, 10)).thenReturn(solr9Result);
        when(solr6SearchService.search("solr", 0, 10)).thenThrow(new java.io.IOException("接続不可"));
        Model model = new ExtendedModelMap();

        String viewName = searchController.search("solr", 1, model);

        assertThat(viewName).isEqualTo("search");
        assertThat(pane(model, "solr9").result()).isEqualTo(solr9Result);
        assertThat(pane(model, "solr9").error()).isNull();
        assertThat(pane(model, "solr6").result()).isNull();
        assertThat(pane(model, "solr6").error()).contains("接続不可");
    }
}
