-- FIX-01: receita ou despesa mensal. As ocorrências não são gravadas. inicio e fim guardam o dia 1 do mês.
CREATE TABLE fixo (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id          BIGINT        NOT NULL,
    nome                VARCHAR(100)  NOT NULL,
    categoria_id        BIGINT        NOT NULL,
    forma_pagamento_id  BIGINT        NOT NULL,
    valor               DECIMAL(15,2) NOT NULL,
    dia                 INT           NOT NULL,
    inicio              DATE          NOT NULL,
    fim                 DATE,
    CONSTRAINT fk_fixo_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_fixo_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT fk_fixo_forma FOREIGN KEY (forma_pagamento_id) REFERENCES forma_pagamento (id),
    CONSTRAINT ck_fixo_valor CHECK (valor > 0),
    CONSTRAINT ck_fixo_dia CHECK (dia BETWEEN 1 AND 31),
    CONSTRAINT ck_fixo_periodo CHECK (fim IS NULL OR fim >= inicio),
    INDEX ix_fixo_usuario (usuario_id)
);
