package com.example.solrsearch;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.request.schema.SchemaRequest;
import org.apache.solr.common.SolrInputDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * 起動時に DB の articles テーブルを全件読み込み、Solr に再インデックスする。
 * DB が正本なので、先に Solr の全文書を削除してから入れ直す(DB から消えた行も Solr から消える)。
 */
@Component
public class DatabaseIndexer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseIndexer.class);

    private static final String SEARCHABLE_FIELD_TYPE = "text_general";
    private static final List<String> SEARCHABLE_FIELD_NAMES = List.of("title", "content");

    private record Article(long id, String title, String content) {}

    private final List<SolrClient> solrClients;
    private final JdbcClient jdbcClient;

    public DatabaseIndexer(List<SolrClient> solrClients, JdbcClient jdbcClient) {
        this.solrClients = solrClients;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void run(String... args) {
        List<Article> articles;
        try {
            articles = jdbcClient
                .sql("SELECT id, title, content FROM articles ORDER BY id")
                .query(Article.class)
                .list();
        } catch (Exception exception) {
            log.warn("DB からのインデックス作成に失敗しました: {}", exception.getMessage());
            return;
        }

        // 片方の Solr が落ちていてももう片方は再インデックスする
        for (SolrClient solrClient : solrClients) {
            reindex(solrClient, articles);
        }
    }

    private void reindex(SolrClient solrClient, List<Article> articles) {
        try {
            solrClient.deleteByQuery("*:*");
            solrClient.commit();
            // 空の索引にしてからスキーマを直す(型変更は既存文書があると索引と食い違うため)
            ensureSearchableFieldTypes(solrClient);
            for (Article article : articles) {
                SolrInputDocument solrInputDocument = new SolrInputDocument();
                solrInputDocument.addField("id", String.valueOf(article.id()));
                solrInputDocument.addField("title", article.title());
                solrInputDocument.addField("content", article.content());
                solrClient.add(solrInputDocument);
            }
            solrClient.commit();
            log.info("DB から {} 件を Solr に再インデックスしました", articles.size());
        } catch (Exception exception) {
            log.warn("Solr へのインデックス作成に失敗しました: {}", exception.getMessage());
        }
    }

    /**
     * title / content を text_general にそろえる。Solr 6 のスキーマレスは文字列を strings(分かち書きなし)で
     * 自動作成してしまい、完全一致でしかヒットしないため。Solr 9 では既に text_general なので何もしない。
     */
    private void ensureSearchableFieldTypes(SolrClient solrClient) throws SolrServerException, IOException {
        Map<String, Object> existingTypes = new HashMap<>();
        for (Map<String, Object> field : new SchemaRequest.Fields().process(solrClient).getFields()) {
            existingTypes.put((String) field.get("name"), field.get("type"));
        }

        for (String fieldName : SEARCHABLE_FIELD_NAMES) {
            Map<String, Object> attributes = Map.of(
                "name", fieldName, "type", SEARCHABLE_FIELD_TYPE, "stored", true, "multiValued", false);
            if (!existingTypes.containsKey(fieldName)) {
                new SchemaRequest.AddField(attributes).process(solrClient);
                continue;
            }
            if (!SEARCHABLE_FIELD_TYPE.equals(existingTypes.get(fieldName))) {
                new SchemaRequest.ReplaceField(attributes).process(solrClient);
            }
        }
    }
}
