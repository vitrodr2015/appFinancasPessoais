package br.com.financas.reserva;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** RN12 (meta da reserva) e CON-04. */
class RegraRN12Test {

    private static MediaDeDespesas media(String... despesas) {
        return MediaDeDespesas.de(Arrays.stream(despesas).map(BigDecimal::new).toList());
    }

    @Test
    void osMesesDaMediaSaoOsTresAnterioresAoSelecionado() {
        assertThat(MediaDeDespesas.mesesAnteriores(YearMonth.of(2027, 4)))
                .containsExactly(YearMonth.of(2027, 1), YearMonth.of(2027, 2), YearMonth.of(2027, 3));
        assertThat(MediaDeDespesas.mesesAnteriores(YearMonth.of(2027, 2)))
                .containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12), YearMonth.of(2027, 1));
    }

    @Test
    void exemploDoDocumento() {
        assertThat(media("2000", "3000", "4000").meta(6).orElseThrow()).isEqualByComparingTo("18000");
    }

    @Test
    void comMenosDeTresUsaAMediaDosDisponiveis() {
        assertThat(media("0", "2000", "4000").valor().orElseThrow()).isEqualByComparingTo("3000");
        assertThat(media("0", "0", "1500").valor().orElseThrow()).isEqualByComparingTo("1500");
        assertThat(media("0", "0", "0").valor()).isEmpty();
        assertThat(media("0", "0", "0").meta(6)).isEmpty();
    }

    @Test
    void aMetaUsaAMediaExataESoArredondaNoFim() {
        var media = media("100", "0.01", "0.01");
        assertThat(media.valor().orElseThrow()).isEqualTo(new BigDecimal("33.34"));
        assertThat(media.meta(60).orElseThrow()).isEqualTo(new BigDecimal("2000.40"));
    }

    private static SituacaoDaReserva situacao(MediaDeDespesas media, String guardado, String aporte) {
        return SituacaoDaReserva.de(media, 6, new BigDecimal(guardado), new BigDecimal(aporte), YearMonth.of(2027, 11));
    }

    @Test
    void faltaMesesPrevisaoECobertura() {
        var s = situacao(media("3000"), "4000", "5000");
        assertThat(s.meta()).isEqualByComparingTo("18000");
        assertThat(s.falta()).isEqualByComparingTo("14000");
        assertThat(s.mesesParaCompletar()).isEqualTo(3);
        assertThat(s.previsao()).isEqualTo(YearMonth.of(2028, 2));
        assertThat(s.cobertura()).isEqualTo(new BigDecimal("1.3"));
    }

    @Test
    void jaCompletaFaltaZeroMesmoSemAporte() {
        var s = situacao(media("3000"), "20000", "0");
        assertThat(s.falta()).isEqualByComparingTo("0");
        assertThat(s.mesesParaCompletar()).isZero();
        assertThat(s.previsao()).isEqualTo(YearMonth.of(2027, 11));
    }

    @Test
    void semAporteOuSemMediaNaoHaPrevisao() {
        var semAporte = situacao(media("3000"), "0", "0");
        assertThat(semAporte.mesesParaCompletar()).isNull();
        assertThat(semAporte.previsao()).isNull();
        var semMedia = situacao(media("0"), "100", "50");
        assertThat(semMedia.meta()).isNull();
        assertThat(semMedia.falta()).isNull();
        assertThat(semMedia.mesesParaCompletar()).isNull();
        assertThat(semMedia.previsao()).isNull();
        assertThat(semMedia.cobertura()).isNull();
        assertThat(semMedia.guardado()).isEqualByComparingTo("100");
    }

    @Test
    void prazoForaDoCalendarioNaoQuebra() {
        var s = SituacaoDaReserva.de(media("9999999999999.99"), 60, BigDecimal.ZERO, new BigDecimal("0.01"),
                YearMonth.of(2027, 1));
        assertThat(s.mesesParaCompletar()).isPositive();
        assertThat(s.previsao()).isNull();
    }
}
