-- CAD-03: cartão é uma forma de pagamento com dia de fechamento e de vencimento. A fatura não é gravada (RN02).
ALTER TABLE forma_pagamento
    ADD COLUMN cartao          BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN dia_fechamento  INT,
    ADD COLUMN dia_vencimento  INT,
    ADD CONSTRAINT ck_forma_pagamento_cartao CHECK (
        (cartao = FALSE AND dia_fechamento IS NULL AND dia_vencimento IS NULL)
        OR (cartao = TRUE AND dia_fechamento IS NOT NULL AND dia_vencimento IS NOT NULL
            AND dia_fechamento BETWEEN 1 AND 31 AND dia_vencimento BETWEEN 1 AND 31));
