-- postgres コンテナの初回起動時(データディレクトリが空のとき)だけ実行される
CREATE TABLE articles (
    id      BIGSERIAL PRIMARY KEY,
    title   TEXT NOT NULL,
    content TEXT NOT NULL
);

INSERT INTO articles (title, content) VALUES
    ('Apache Solr入門', 'Solrはオープンソースの全文検索プラットフォームです。'),
    ('Spring Bootで検索画面', 'Spring BootとThymeleafでシンプルな検索画面を作ります。'),
    ('SolrJの使い方', 'SolrJはSolrにアクセスするためのJavaクライアントライブラリです。'),
    ('Dockerで環境構築', 'Docker Composeを使ってSolrとアプリを一括で起動します。');
