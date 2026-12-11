SET SCHEMA 'lab';

-- Данные-заглушки: никаких реальных контактов, только example.* из RFC 2606.
INSERT INTO lab.person (first_name, last_name, email, category)
VALUES ('Semyon', 'Komyagin', 'semyon@example.com', 'INDIVIDUAL'),
       ('Maxim', 'Shubin', 'maxim@example.com', 'COMPANY'),
       ('Max', 'Pain', 'max@example.com', 'COMPANY'),
       ('Vitaliy', 'Voloshin', 'vitaliy@example.com', 'company');

INSERT INTO lab.notice (person_id, header, body, tel_number, created_date, updated_date, category)
VALUES (1, 'Computer for sale', 'A computer for sale', '+79000000001', current_timestamp, current_timestamp, 'INDIVIDUAL'),
       (2, 'Smartphone for sale', 'A smartphone for sale', '+79000000002', current_timestamp, current_timestamp, 'INDIVIDUAL'),
       (3, 'House for sale', 'A house for sale', '+79000000003', current_timestamp, current_timestamp, 'COMPANY');
