-- MET-01 a MET-04: um plano por usuário. aporte é o valor fixo ou o percentual, conforme o tipo.
CREATE TABLE plano_reserva (
    usuario_id       BIGINT        NOT NULL PRIMARY KEY,
    renda_informada  DECIMAL(15,2) NOT NULL,
    tipo_aporte      VARCHAR(12)   NOT NULL,
    modo             VARCHAR(20)   NOT NULL,
    aporte           DECIMAL(15,2) NOT NULL,
    ja_guardado      DECIMAL(15,2) NOT NULL,
    meses_desejados  INT           NOT NULL,
    CONSTRAINT fk_plano_reserva_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT ck_plano_reserva_tipo CHECK (tipo_aporte IN ('VALOR_FIXO', 'PERCENTUAL')),
    CONSTRAINT ck_plano_reserva_modo CHECK (modo IN ('RESERVA_PRIMEIRO', 'CONTAS_PRIMEIRO')),
    CONSTRAINT ck_plano_reserva_valores CHECK (renda_informada >= 0 AND aporte >= 0 AND ja_guardado >= 0),
    CONSTRAINT ck_plano_reserva_percentual CHECK (tipo_aporte <> 'PERCENTUAL' OR aporte <= 100),
    CONSTRAINT ck_plano_reserva_meses CHECK (meses_desejados BETWEEN 1 AND 60)
);
