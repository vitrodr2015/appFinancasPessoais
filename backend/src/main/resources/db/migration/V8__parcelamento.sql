-- PAR-01: compra parcelada ou financiamento. As parcelas não são gravadas (RN16).
CREATE TABLE parcelamento (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id          BIGINT        NOT NULL,
    nome                VARCHAR(90)   NOT NULL,
    categoria_id        BIGINT        NOT NULL,
    forma_pagamento_id  BIGINT        NOT NULL,
    valor_parcela       DECIMAL(15,2) NOT NULL,
    quantidade          INT           NOT NULL,
    data                DATE          NOT NULL,
    ja_pagas            INT           NOT NULL,
    CONSTRAINT fk_parcelamento_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_parcelamento_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT fk_parcelamento_forma FOREIGN KEY (forma_pagamento_id) REFERENCES forma_pagamento (id),
    CONSTRAINT ck_parcelamento_valor CHECK (valor_parcela > 0),
    CONSTRAINT ck_parcelamento_quantidade CHECK (quantidade BETWEEN 1 AND 60),
    CONSTRAINT ck_parcelamento_pagas CHECK (ja_pagas BETWEEN 0 AND quantidade),
    INDEX ix_parcelamento_usuario (usuario_id)
);
