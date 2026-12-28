-- O tipo não é gravado: vem da categoria (RN01). As chaves sem cascata bloqueiam a exclusão (CAD-08).
CREATE TABLE lancamento (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id          BIGINT        NOT NULL,
    data                DATE          NOT NULL,
    descricao           VARCHAR(100)  NOT NULL,
    categoria_id        BIGINT        NOT NULL,
    forma_pagamento_id  BIGINT        NOT NULL,
    valor               DECIMAL(15,2) NOT NULL,
    observacao          VARCHAR(500),
    CONSTRAINT fk_lancamento_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_lancamento_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT fk_lancamento_forma FOREIGN KEY (forma_pagamento_id) REFERENCES forma_pagamento (id),
    CONSTRAINT ck_lancamento_valor CHECK (valor > 0),
    INDEX ix_lancamento_usuario_data (usuario_id, data)
);
