package br.com.financas.apoio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** Relógio parado em uma data escolhida, que o teste pode adiantar. */
public class RelogioDeTeste extends Clock {

    public static final Instant INICIO = Instant.parse("2027-03-10T15:00:00Z");
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private volatile Instant agora = INICIO;

    public void fixar(Instant instante) {
        agora = instante;
    }

    public void adiantar(Duration tempo) {
        agora = agora.plus(tempo);
    }

    @Override
    public Instant instant() {
        return agora;
    }

    @Override
    public ZoneId getZone() {
        return FUSO;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return Clock.fixed(agora, zona);
    }
}
