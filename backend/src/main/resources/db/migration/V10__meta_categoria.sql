-- MET-05: só as metas alteradas à mão são gravadas; as sugeridas são calculadas na consulta (RN11).
CREATE TABLE meta_categoria (
    id            BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id    BIGINT        NOT NULL,
    categoria_id  BIGINT        NOT NULL,
    ano           INT           NOT NULL,
    mes           INT           NOT NULL,
    valor         DECIMAL(15,2) NOT NULL,
    CONSTRAINT uk_meta_categoria UNIQUE (usuario_id, categoria_id, ano, mes),
    CONSTRAINT fk_meta_categoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_meta_categoria_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT ck_meta_categoria_mes CHECK (mes BETWEEN 1 AND 12),
    CONSTRAINT ck_meta_categoria_valor CHECK (valor >= 0)
);
