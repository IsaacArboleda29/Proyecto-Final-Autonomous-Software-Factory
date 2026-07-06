CREATE TABLE message_template_version (
    id             UUID          NOT NULL,
    template_key   VARCHAR(100)  NOT NULL,
    content        VARCHAR(2000) NOT NULL,
    version        INT           NOT NULL,
    active_from    TIMESTAMP     NOT NULL,
    created_by     VARCHAR(255)  NOT NULL,
    CONSTRAINT pk_message_template_version PRIMARY KEY (id),
    CONSTRAINT uq_message_template_version_key_version UNIQUE (template_key, version)
);

-- Soporta la resolución de la versión activa (data-model.md: mayor version
-- cuyo active_from <= ahora) para un template_key dado.
CREATE INDEX idx_message_template_version_key_active_from
    ON message_template_version (template_key, active_from);
