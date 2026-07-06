CREATE TABLE job (
    id                UUID         NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    technician_id     UUID         NOT NULL,
    technician_name   VARCHAR(255) NOT NULL,
    customer_phone    VARCHAR(30),
    customer_channel  VARCHAR(20)  NOT NULL,
    business_name     VARCHAR(255) NOT NULL,
    CONSTRAINT pk_job PRIMARY KEY (id)
);
