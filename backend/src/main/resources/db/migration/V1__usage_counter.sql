-- Uso diário por usuário. user_id é "provedor:id" (ex.: github:123); nada de nome ou e-mail.
CREATE TABLE usage_counter (
    user_id   VARCHAR(200) NOT NULL,
    kind      VARCHAR(20)  NOT NULL,
    usage_day DATE         NOT NULL,
    used      INTEGER      NOT NULL CHECK (used >= 0),
    PRIMARY KEY (user_id, kind, usage_day)
);
