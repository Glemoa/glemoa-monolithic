-- 한국어 ngram 파서 기반 FULLTEXT 인덱스
-- MySQL 기동 전 또는 최초 실행 시 한 번만 실행
ALTER TABLE post ADD FULLTEXT INDEX idx_title_ft (title) WITH PARSER ngram;
