ALTER TABLE poll_templates ADD questions TEXT DEFAULT '[]' NOT NULL;
ALTER TABLE poll_templates DROP CONSTRAINT fk_poll_templates_poll_creators_id__id;
ALTER TABLE poll_templates ADD CONSTRAINT fk_poll_templates_poll_creators_id__id FOREIGN KEY (poll_creators_id) REFERENCES poll_creators(id) ON DELETE CASCADE ON UPDATE RESTRICT;
