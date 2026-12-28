CREATE TABLE configuracao (
    usuario_id      BIGINT NOT NULL PRIMARY KEY,
    limite_atencao  INT    NOT NULL,
    ano_inicial     INT    NOT NULL,
    CONSTRAINT fk_configuracao_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_configuracao_limite CHECK (limite_atencao BETWEEN 1 AND 100),
    CONSTRAINT ck_configuracao_ano CHECK (ano_inicial BETWEEN 2000 AND 2100)
);
