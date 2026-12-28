package br.com.financas.comum;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Limpeza e comparação de nomes. A comparação é a mesma de RN04. */
public final class Nomes {

    private static final Pattern ESPACOS = Pattern.compile("[\\s\\p{Z}\\u0085]+");
    private static final Pattern CONTROLE = Pattern.compile("[\\p{Cc}\\p{Cs}]");
    private static final Pattern ACENTOS_E_INVISIVEIS = Pattern.compile("[\\p{M}\\p{Cf}]");

    private Nomes() {
    }

    /** O nome como será gravado. Devolve vazio se não sobrar nenhum caractere visível. */
    public static String limpar(String nome) {
        if (nome == null) {
            return null;
        }
        String espacado = ESPACOS.matcher(nome).replaceAll(" ");
        String limpo = CONTROLE.matcher(espacado).replaceAll("").strip();
        return comparavel(limpo).isEmpty() ? "" : limpo;
    }

    /** Ignora maiúsculas, acentos e espaços extras. */
    public static String comparavel(String nome) {
        String minusculo = Normalizer.normalize(nome, Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
        String semAcentos = ACENTOS_E_INVISIVEIS.matcher(Normalizer.normalize(minusculo, Normalizer.Form.NFD))
                .replaceAll("");
        return ESPACOS.matcher(semAcentos).replaceAll(" ").strip();
    }
}
