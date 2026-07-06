CREATE TABLE dispatch_notification (
    id                       UUID          NOT NULL,
    job_id                   UUID          NOT NULL,
    technician_name          VARCHAR(255)  NOT NULL,
    estimated_arrival_time   TIMESTAMP     NOT NULL,
    channel                  VARCHAR(20)   NOT NULL,
    template_version_id      UUID,
    result                   VARCHAR(30)   NOT NULL,
    failure_reason           VARCHAR(500),
    dispatched_at            TIMESTAMP     NOT NULL,
    CONSTRAINT pk_dispatch_notification PRIMARY KEY (id),
    CONSTRAINT fk_dispatch_notification_job FOREIGN KEY (job_id) REFERENCES job (id)
);

-- Soporta la consulta de ventana deslizante de 60 s (research.md §4): buscar
-- notificaciones de un job con dispatched_at reciente, sin un índice único
-- por bloque de tiempo fijo (ver research.md §4, revisado).
CREATE INDEX idx_dispatch_notification_job_dispatched
    ON dispatch_notification (job_id, dispatched_at);
