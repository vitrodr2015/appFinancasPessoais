package br.com.financas.auth;

import br.com.financas.comum.Nomes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/** Corpos aceitos em /api/v1/auth. */
final class Pedidos {

    private static final String FORMATO_EMAIL = "[^\\s\\p{C}@]+@[^\\s\\p{C}@.]+(\\.[^\\s\\p{C}@.]+)+";
    private static final String EMAIL_OBRIGATORIO = "Informe o e-mail.";
    private static final String EMAIL_INVALIDO = "Informe um e-mail no formato nome@exemplo.com.";
    private static final String SENHA_OBRIGATORIA = "Informe a senha.";
    private static final String SENHA_CURTA = "A senha precisa ter pelo menos 8 caracteres.";

    private Pedidos() {
    }

    static String normalizarEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    record Cadastro(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.")
            String nome,
            @NotBlank(message = EMAIL_OBRIGATORIO)
            @Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
            @Pattern(regexp = FORMATO_EMAIL, message = EMAIL_INVALIDO)
            String email,
            @NotBlank(message = SENHA_OBRIGATORIA)
            @Size(min = 8, message = SENHA_CURTA)
            @Senha
            String senha) {

        Cadastro {
            nome = Nomes.limpar(nome);
            email = normalizarEmail(email);
        }
    }

    record Entrada(
            @NotBlank(message = EMAIL_OBRIGATORIO)
            @Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
            String email,
            @NotBlank(message = SENHA_OBRIGATORIA) @Senha String senha) {

        Entrada {
            email = normalizarEmail(email);
        }
    }

    record Recuperacao(
            @NotBlank(message = EMAIL_OBRIGATORIO)
            @Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
            @Pattern(regexp = FORMATO_EMAIL, message = EMAIL_INVALIDO)
            String email) {

        Recuperacao {
            email = normalizarEmail(email);
        }
    }

    record Redefinicao(
            @NotBlank(message = "O link está incompleto. Abra o link do e-mail outra vez.")
            @Size(max = 200, message = "O link está incompleto. Abra o link do e-mail outra vez.")
            String codigo,
            @NotBlank(message = "Informe a nova senha.")
            @Size(min = 8, message = SENHA_CURTA)
            @Senha
            String novaSenha) {
    }

    record Exclusao(@NotBlank(message = "Informe sua senha para confirmar.") @Senha String senha) {
    }
}
