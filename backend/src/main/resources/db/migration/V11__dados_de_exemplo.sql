-- RN14: registros de exemplo ficam marcados e fora de todo cálculo.
-- O nome é único separadamente entre os exemplos e os do usuário, para um não impedir o outro.
ALTER TABLE categoria
    ADD COLUMN exemplo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT uk_categoria_nome_por_origem UNIQUE (usuario_id, exemplo, nome_normalizado),
    DROP INDEX uk_categoria_nome;
ALTER TABLE forma_pagamento
    ADD COLUMN exemplo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT uk_forma_pagamento_nome_por_origem UNIQUE (usuario_id, exemplo, nome_normalizado),
    DROP INDEX uk_forma_pagamento_nome;
ALTER TABLE lancamento ADD COLUMN exemplo BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE fixo ADD COLUMN exemplo BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE parcelamento ADD COLUMN exemplo BOOLEAN NOT NULL DEFAULT FALSE;
