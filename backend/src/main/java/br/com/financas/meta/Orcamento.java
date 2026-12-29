package br.com.financas.meta;

import br.com.financas.lancamento.ResumoDoMes;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** O planejamento de um mês, todo calculado na consulta. */
public record Orcamento(YearMonth mes, BigDecimal renda, boolean rendaDasReceitasFixas, BigDecimal aporte,
        BigDecimal disponivel, BigDecimal totalDasMetas, BigDecimal parcelas, List<LinhaDeMeta> linhas, ResumoDoMes resumo) {
}
