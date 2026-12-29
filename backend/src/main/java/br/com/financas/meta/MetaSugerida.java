package br.com.financas.meta;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RN11: o que sobra depois do valor a guardar, dividido pelos pesos das categorias. */
final class MetaSugerida {

    private MetaSugerida() {
    }

    static BigDecimal disponivel(BigDecimal renda, BigDecimal aporte) {
        return renda.subtract(aporte).max(BigDecimal.ZERO).setScale(2);
    }

    /**
     * Divide em centavos pelo método dos maiores restos, para a soma fechar exatamente no disponível. No empate,
     * vale a ordem recebida. Peso 0, ou todos 0, dá meta 0.
     */
    static <K> Map<K, BigDecimal> dividir(BigDecimal disponivel, Map<K, Integer> pesos) {
        BigInteger total = disponivel.movePointRight(2).toBigIntegerExact();
        BigInteger soma = BigInteger.valueOf(pesos.values().stream().mapToLong(Integer::longValue).sum());
        Map<K, BigInteger> centavos = new LinkedHashMap<>();
        Map<K, BigInteger> restos = new LinkedHashMap<>();
        BigInteger sobra = soma.signum() == 0 ? BigInteger.ZERO : total;
        for (var categoria : pesos.entrySet()) {
            BigInteger[] parte = soma.signum() == 0
                    ? new BigInteger[] {BigInteger.ZERO, BigInteger.ZERO}
                    : total.multiply(BigInteger.valueOf(categoria.getValue())).divideAndRemainder(soma);
            centavos.put(categoria.getKey(), parte[0]);
            restos.put(categoria.getKey(), parte[1]);
            sobra = sobra.subtract(parte[0]);
        }
        List<K> maioresRestos = new ArrayList<>(restos.keySet());
        maioresRestos.sort(Comparator.comparing((K k) -> restos.get(k)).reversed());
        // sobra menos centavos do que há categorias com resto
        maioresRestos.stream().limit(sobra.longValueExact())
                .forEach(k -> centavos.merge(k, BigInteger.ONE, BigInteger::add));
        Map<K, BigDecimal> metas = new LinkedHashMap<>();
        centavos.forEach((categoria, valor) -> metas.put(categoria, new BigDecimal(valor, 2)));
        return metas;
    }
}
