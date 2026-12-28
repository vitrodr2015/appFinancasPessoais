CREATE TABLE forma_pagamento (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id        BIGINT       NOT NULL,
    nome              VARCHAR(60)  NOT NULL,
    nome_normalizado  VARCHAR(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    ativa             BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_forma_pagamento_nome UNIQUE (usuario_id, nome_normalizado),
    CONSTRAINT fk_forma_pagamento_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);
