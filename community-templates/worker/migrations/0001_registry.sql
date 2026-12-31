-- SPDX-License-Identifier: AGPL-3.0-or-later
CREATE TABLE templates (
  id TEXT PRIMARY KEY CHECK(length(id)=32),
  created INTEGER NOT NULL,
  category TEXT NOT NULL CHECK(category IN ('Beat','Cinematic','Motion')),
  recipe TEXT NOT NULL CHECK(json_valid(recipe) AND length(recipe)<=12288)
);
CREATE INDEX templates_recent ON templates(created DESC,id DESC);
CREATE INDEX templates_category_recent ON templates(category,created DESC,id DESC);

CREATE TABLE publishers (
  id TEXT PRIMARY KEY CHECK(length(id)=32),
  digest TEXT UNIQUE NOT NULL CHECK(length(digest)=64),
  created INTEGER NOT NULL
);
CREATE TABLE reports (
  id INTEGER PRIMARY KEY,
  template TEXT NOT NULL REFERENCES templates(id) ON DELETE CASCADE,
  reason TEXT NOT NULL CHECK(length(reason)<=240),
  created INTEGER NOT NULL
);
CREATE INDEX reports_template ON reports(template);

-- Never store raw IP addresses. Quota keys include HMAC identifiers and a fixed time window.
CREATE TABLE rate_windows (
  key TEXT PRIMARY KEY,
  hits INTEGER NOT NULL CHECK(hits>0),
  expires INTEGER NOT NULL
);
CREATE INDEX rate_expiry ON rate_windows(expires);

-- Keep hard storage limits O(1) and atomic even under concurrent requests.
CREATE TABLE registry_counts (kind TEXT PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0);
INSERT INTO registry_counts(kind,count) VALUES ('templates',0),('publishers',0),('reports',0);
CREATE TRIGGER templates_cap BEFORE INSERT ON templates
WHEN (SELECT count FROM registry_counts WHERE kind='templates') >= 10000
BEGIN SELECT RAISE(ABORT,'registry full'); END;
CREATE TRIGGER templates_add AFTER INSERT ON templates
BEGIN UPDATE registry_counts SET count=count+1 WHERE kind='templates'; END;
CREATE TRIGGER templates_remove AFTER DELETE ON templates
BEGIN UPDATE registry_counts SET count=count-1 WHERE kind='templates'; END;
CREATE TRIGGER publishers_cap BEFORE INSERT ON publishers
WHEN (SELECT count FROM registry_counts WHERE kind='publishers') >= 10000
BEGIN SELECT RAISE(ABORT,'registry full'); END;
CREATE TRIGGER publishers_add AFTER INSERT ON publishers
BEGIN UPDATE registry_counts SET count=count+1 WHERE kind='publishers'; END;
CREATE TRIGGER publishers_remove AFTER DELETE ON publishers
BEGIN UPDATE registry_counts SET count=count-1 WHERE kind='publishers'; END;
CREATE TRIGGER reports_cap BEFORE INSERT ON reports
WHEN (SELECT count FROM registry_counts WHERE kind='reports') >= 10000
BEGIN SELECT RAISE(ABORT,'registry full'); END;
CREATE TRIGGER reports_add AFTER INSERT ON reports
BEGIN UPDATE registry_counts SET count=count+1 WHERE kind='reports'; END;
CREATE TRIGGER reports_remove AFTER DELETE ON reports
BEGIN UPDATE registry_counts SET count=count-1 WHERE kind='reports'; END;
