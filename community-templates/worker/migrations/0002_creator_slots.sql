-- SPDX-License-Identifier: AGPL-3.0-or-later
-- Extend the size constraint without losing existing templates or moderation reports.
ALTER TABLE reports RENAME TO reports_v1;
ALTER TABLE templates RENAME TO templates_v1;
CREATE TABLE templates (
  id TEXT PRIMARY KEY CHECK(length(id)=32),
  created INTEGER NOT NULL,
  category TEXT NOT NULL CHECK(category IN ('Beat','Cinematic','Motion')),
  recipe TEXT NOT NULL CHECK(json_valid(recipe) AND length(recipe)<=32768)
);
INSERT INTO templates SELECT id,created,category,recipe FROM templates_v1;
CREATE TABLE reports (
  id INTEGER PRIMARY KEY,
  template TEXT NOT NULL REFERENCES templates(id) ON DELETE CASCADE,
  reason TEXT NOT NULL CHECK(length(reason)<=240),
  created INTEGER NOT NULL
);
INSERT INTO reports SELECT id,template,reason,created FROM reports_v1;
DROP TABLE reports_v1;
DROP TABLE templates_v1;
CREATE INDEX templates_recent ON templates(created DESC,id DESC);
CREATE INDEX templates_category_recent ON templates(category,created DESC,id DESC);
CREATE INDEX templates_schema_recent ON templates(json_extract(recipe,'$.schema'),created DESC,id DESC);
CREATE INDEX templates_schema_category_recent ON templates(json_extract(recipe,'$.schema'),category,created DESC,id DESC);
CREATE INDEX reports_template ON reports(template);
UPDATE registry_counts SET count=(SELECT count(*) FROM templates) WHERE kind='templates';
UPDATE registry_counts SET count=(SELECT count(*) FROM reports) WHERE kind='reports';
CREATE TRIGGER templates_cap BEFORE INSERT ON templates
WHEN (SELECT count FROM registry_counts WHERE kind='templates') >= 10000
BEGIN SELECT RAISE(ABORT,'registry full'); END;
CREATE TRIGGER templates_add AFTER INSERT ON templates
BEGIN UPDATE registry_counts SET count=count+1 WHERE kind='templates'; END;
CREATE TRIGGER templates_remove AFTER DELETE ON templates
BEGIN UPDATE registry_counts SET count=count-1 WHERE kind='templates'; END;
CREATE TRIGGER reports_cap BEFORE INSERT ON reports
WHEN (SELECT count FROM registry_counts WHERE kind='reports') >= 10000
BEGIN SELECT RAISE(ABORT,'registry full'); END;
CREATE TRIGGER reports_add AFTER INSERT ON reports
BEGIN UPDATE registry_counts SET count=count+1 WHERE kind='reports'; END;
CREATE TRIGGER reports_remove AFTER DELETE ON reports
BEGIN UPDATE registry_counts SET count=count-1 WHERE kind='reports'; END;
