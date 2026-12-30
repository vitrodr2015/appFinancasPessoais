package br.com.financas.exemplo;

import br.com.financas.auth.UsuarioRepository;
import br.com.financas.comum.ErroDaApi;
import br.com.financas.comum.Nomes;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Os registros de demonstração (RN14), todos com {@code exemplo = TRUE}. Ficam aqui, e não nos cadastros, porque
 * só este serviço cria um registro marcado. A exclusão da conta os apaga junto com os demais, tabela a tabela.
 */
@Service
@Transactional
class ExemploService {

    private final JdbcClient jdbc;
    private final UsuarioRepository usuarios;
    private final Clock relogio;

    ExemploService(JdbcClient jdbc, UsuarioRepository usuarios, Clock relogio) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    /** Sem efeito se já houver exemplos. O "(exemplo)" no nome evita confundir com as prontas (CAD-09). */
    void adicionar(Long usuarioId) {
        // a trava impede que dois cliques ao mesmo tempo criem tudo em dobro
        travar(usuarioId);
        if (jdbc.sql("SELECT COUNT(*) FROM categoria WHERE usuario_id = ? AND exemplo")
                .param(usuarioId).query(Long.class).single() > 0) {
            return;
        }
        LocalDate inicioDoMes = LocalDate.now(relogio).withDayOfMonth(1);

        long salario = categoria(usuarioId, "Salário (exemplo)", "RECEITA", "FIXA");
        long moradia = categoria(usuarioId, "Moradia (exemplo)", "DESPESA", "FIXA");
        long mercado = categoria(usuarioId, "Mercado (exemplo)", "DESPESA", "VARIAVEL");
        long reserva = categoria(usuarioId, "Reserva (exemplo)", "GUARDAR", "VARIAVEL");
        long conta = forma(usuarioId, "Conta corrente (exemplo)", false);
        long cartao = forma(usuarioId, "Cartão da casa (exemplo)", true);

        fixo(usuarioId, "Salário do mês", salario, conta, "3000.00", 5, inicioDoMes);
        fixo(usuarioId, "Aluguel", moradia, conta, "900.00", 10, inicioDoMes);
        lancamento(usuarioId, inicioDoMes, "Compras da semana", mercado, cartao, "250.00");
        lancamento(usuarioId, inicioDoMes, "Depósito na reserva", reserva, conta, "200.00");
        jdbc.sql("""
                INSERT INTO parcelamento (usuario_id, nome, categoria_id, forma_pagamento_id, valor_parcela,
                    quantidade, data, ja_pagas, exemplo)
                VALUES (?, 'Geladeira', ?, ?, 150.00, 10, ?, 1, TRUE)""")
                .params(usuarioId, moradia, cartao, inicioDoMes)
                .update();
    }

    /** Apaga primeiro os movimentos, que apontam para os cadastros. Registros reais não os usam. */
    void remover(Long usuarioId) {
        travar(usuarioId);
        for (String tabela : new String[] {"lancamento", "fixo", "parcelamento", "categoria", "forma_pagamento"}) {
            jdbc.sql("DELETE FROM " + tabela + " WHERE usuario_id = ? AND exemplo").param(usuarioId).update();
        }
    }

    private void travar(Long usuarioId) {
        usuarios.travar(usuarioId).orElseThrow(ErroDaApi::naoEncontrado);
    }

    private long categoria(Long usuarioId, String nome, String tipo, String natureza) {
        return inserir(jdbc.sql("""
                INSERT INTO categoria (usuario_id, nome, nome_normalizado, tipo, natureza, peso, ativa, exemplo)
                VALUES (?, ?, ?, ?, ?, 1, TRUE, TRUE)""")
                .params(usuarioId, nome, Nomes.comparavel(nome), tipo, natureza));
    }

    private long forma(Long usuarioId, String nome, boolean cartao) {
        return inserir(jdbc.sql("""
                INSERT INTO forma_pagamento (usuario_id, nome, nome_normalizado, ativa, cartao, dia_fechamento,
                    dia_vencimento, exemplo)
                VALUES (?, ?, ?, TRUE, ?, ?, ?, TRUE)""")
                .params(usuarioId, nome, Nomes.comparavel(nome), cartao, cartao ? 5 : null, cartao ? 12 : null));
    }

    private void fixo(Long usuarioId, String nome, long categoria, long forma, String valor, int dia,
            LocalDate inicio) {
        jdbc.sql("""
                INSERT INTO fixo (usuario_id, nome, categoria_id, forma_pagamento_id, valor, dia, inicio, exemplo)
                VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)""")
                .params(usuarioId, nome, categoria, forma, valor, dia, inicio)
                .update();
    }

    private void lancamento(Long usuarioId, LocalDate data, String descricao, long categoria, long forma,
            String valor) {
        jdbc.sql("""
                INSERT INTO lancamento (usuario_id, data, descricao, categoria_id, forma_pagamento_id, valor, exemplo)
                VALUES (?, ?, ?, ?, ?, ?, TRUE)""")
                .params(usuarioId, data, descricao, categoria, forma, valor)
                .update();
    }

    private static long inserir(JdbcClient.StatementSpec comando) {
        var chave = new GeneratedKeyHolder();
        comando.update(chave);
        return chave.getKey().longValue();
    }
}
