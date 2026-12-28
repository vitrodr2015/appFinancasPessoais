CREATE TABLE usuario (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nome          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    senha_hash    VARCHAR(100) NOT NULL,
    versao_token  INT          NOT NULL DEFAULT 0,
    criado_em     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

-- Um pedido de recuperação por usuário: o novo substitui o anterior.
CREATE TABLE token_recuperacao (
    usuario_id  BIGINT      NOT NULL PRIMARY KEY,
    hash        CHAR(64)    NOT NULL,
    expira_em   DATETIME(6) NOT NULL,
    CONSTRAINT uk_token_recuperacao_hash UNIQUE (hash),
    CONSTRAINT fk_token_recuperacao_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);
