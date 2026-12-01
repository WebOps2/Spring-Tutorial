-- Run once against the existing PostgreSQL database, with the application stopped.
-- This preserves old associations before removing tags.task_id.
BEGIN;

CREATE TABLE IF NOT EXISTS task_tags (
    task_id UUID NOT NULL REFERENCES tasks(id),
    tag_id UUID NOT NULL REFERENCES tags(id),
    CONSTRAINT task_tags_task_tag_unique UNIQUE (task_id, tag_id)
);

INSERT INTO task_tags (task_id, tag_id)
SELECT task_id, id FROM tags WHERE task_id IS NOT NULL
ON CONFLICT (task_id, tag_id) DO NOTHING;

ALTER TABLE tags DROP COLUMN task_id;

COMMIT;
