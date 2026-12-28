CREATE TABLE categoria (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id        BIGINT       NOT NULL,
    nome              VARCHAR(60)  NOT NULL,
    nome_normalizado  VARCHAR(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    tipo              VARCHAR(10)  NOT NULL,
    natureza          VARCHAR(10)  NOT NULL,
    peso              INT          NOT NULL DEFAULT 1,
    ativa             BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_categoria_nome UNIQUE (usuario_id, nome_normalizado),
    CONSTRAINT fk_categoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_categoria_tipo CHECK (tipo IN ('DESPESA', 'RECEITA', 'GUARDAR', 'RETIRAR')),
    CONSTRAINT ck_categoria_natureza CHECK (natureza IN ('FIXA', 'VARIAVEL')),
    CONSTRAINT ck_categoria_peso CHECK (peso BETWEEN 0 AND 1000)
);
