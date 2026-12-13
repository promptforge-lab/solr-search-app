package com.example.solrsearch;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.params.DisMaxParams;

/**
 * Solr 検索の共通処理。Solr のバージョンごとに挙動を変えたくなったら、
 * サブクラス(Solr9SearchService / Solr6SearchService)側でオーバーライドする。
 */
public abstract class SearchService {

    public record Hit(String id, String title, String content) {}

    public record Result(long totalHits, long elapsedMilliseconds, List<Hit> hits) {}

    // SolrJ 9.9 には defType の定数が無いためリテラルで定義する
    private static final String DEFTYPE_PARAMETER = "defType";

    private final SolrClient solrClient;

    protected SearchService(SolrClient solrClient) {
        this.solrClient = solrClient;
    }

    public Result search(String keyword, int startPosition, int rowCount) throws SolrServerException, IOException {
        SolrQuery solrQuery = new SolrQuery(keyword);
        // _default configset には default field も _text_ も無いため、
        // extended dismax パーサで検索対象フィールドを明示する
        solrQuery.set(DEFTYPE_PARAMETER, "edismax");
        solrQuery.set(DisMaxParams.QF, "title^2 content");
        solrQuery.setStart(startPosition);
        solrQuery.setRows(rowCount);

        QueryResponse queryResponse = solrClient.query(solrQuery);

        List<Hit> hits = new ArrayList<>();
        for (SolrDocument solrDocument : queryResponse.getResults()) {
            hits.add(new Hit(
                firstValueAsString(solrDocument, "id"),
                firstValueAsString(solrDocument, "title"),
                firstValueAsString(solrDocument, "content")));
        }
        return new Result(queryResponse.getResults().getNumFound(), queryResponse.getQTime(), hits);
    }

    /** 多値フィールド(スキーマ自動推定時)でも先頭値を文字列で返す */
    private static String firstValueAsString(SolrDocument solrDocument, String fieldName) {
        Object value = solrDocument.getFirstValue(fieldName);
        return value == null ? "" : value.toString();
    }
}
