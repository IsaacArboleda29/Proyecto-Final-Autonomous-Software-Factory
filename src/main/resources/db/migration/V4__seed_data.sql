-- Datos precargados usados por quickstart.md y por las pruebas de
-- integración/funcionales (research.md §8).

INSERT INTO job (id, status, technician_id, technician_name, customer_phone, customer_channel, business_name)
VALUES ('11111111-1111-1111-1111-111111111111', 'SCHEDULED', '99999999-9999-9999-9999-999999999999',
        'Carlos Perez', '+50588887777', 'WHATSAPP', 'Servicios Residenciales UPS');

INSERT INTO job (id, status, technician_id, technician_name, customer_phone, customer_channel, business_name)
VALUES ('22222222-2222-2222-2222-222222222222', 'SCHEDULED', '99999999-9999-9999-9999-999999999999',
        'Carlos Perez', NULL, 'WHATSAPP', 'Servicios Residenciales UPS');

INSERT INTO job (id, status, technician_id, technician_name, customer_phone, customer_channel, business_name)
VALUES ('33333333-3333-3333-3333-333333333333', 'COMPLETED', '99999999-9999-9999-9999-999999999999',
        'Carlos Perez', '+50588887777', 'SMS', 'Servicios Residenciales UPS');

INSERT INTO message_template_version (id, template_key, content, version, active_from, created_by)
VALUES ('44444444-4444-4444-4444-444444444444', 'technician-en-route',
        '{technicianName} va en camino a tu domicilio. Llegada estimada: {estimatedArrivalTime}. - {businessName}',
        1, CURRENT_TIMESTAMP, 'system-seed');
