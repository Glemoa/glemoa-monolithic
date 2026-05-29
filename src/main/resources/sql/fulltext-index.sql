-- ============================================================
-- FULLTEXT 인덱스 생성 스크립트
-- 최초 1회만 실행하면 됨 (이미 인덱스가 있는 경우 에러 발생)
-- ============================================================

-- [왜 필요한가?]
-- 기존 MSA에서는 Elasticsearch로 게시글 제목 검색을 처리했음.
-- 모놀리식 전환 후 ES를 제거했기 때문에, MySQL 자체 검색 기능으로 대체.
-- 일반 LIKE 검색(%keyword%)은 인덱스를 타지 못해 전체 테이블 스캔이 발생하지만,
-- FULLTEXT 인덱스는 역색인(inverted index) 구조로 빠른 텍스트 검색이 가능함.

-- [WITH PARSER ngram 이 뭔가?]
-- MySQL 기본 FULLTEXT는 영어 기준으로 단어 단위 분리(공백 기준)를 사용함.
-- 한국어는 조사/어미 변화가 많아 단어 단위 분리가 의미 없음.
-- ngram 파서는 텍스트를 N글자씩 잘라서 인덱싱함 (기본값 N=2).
-- 예) "무한도전" → "무한", "한도", "도전" 으로 분리 → 부분 검색 가능.
-- 덕분에 "무한", "도전" 어느 쪽으로 검색해도 해당 게시글이 검색됨.

-- [BOOLEAN MODE 란?]
-- PostRepository 검색 쿼리에서 MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) 로 사용.
-- BOOLEAN MODE는 +word(필수 포함), -word(제외), "phrase"(정확한 구문) 등 연산자를 지원.
-- 일반 NATURAL LANGUAGE MODE보다 정확도가 높고 짧은 키워드에도 잘 동작함.

-- [주의사항]
-- 1. innodb_ft_min_token_size (기본값 3) 또는 ngram_token_size (기본값 2) 설정에 따라
--    최소 검색 가능 글자 수가 결정됨.
--    한 글자 검색을 원하면 my.cnf에 ngram_token_size=1 추가 필요.
-- 2. 기존 post 테이블 데이터에도 자동으로 인덱스가 적용됨 (기존 데이터 손실 없음).
-- 3. 대용량 테이블에서는 인덱스 생성 시간이 걸릴 수 있음.

ALTER TABLE post ADD FULLTEXT INDEX idx_title_ft (title) WITH PARSER ngram;
