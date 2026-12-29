package br.com.financas.lancamento;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** LAN-03: maior que zero (ou zero, com {@code aceitaZero}), no máximo 2 casas e dentro de DECIMAL(15,2). Nada é arredondado. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValorEmDinheiro.Validador.class)
public @interface ValorEmDinheiro {

    String message() default "Valor inválido.";

    boolean aceitaZero() default false;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<ValorEmDinheiro, String> {

        private static final Pattern NUMERO = Pattern.compile("(-?)(\\d+)(?:\\.(\\d+))?");

        private boolean aceitaZero;

        @Override
        public void initialize(ValorEmDinheiro anotacao) {
            aceitaZero = anotacao.aceitaZero();
        }

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            String problema = valor == null ? null : problema(valor, aceitaZero);
            if (problema == null) {
                return true;
            }
            contexto.disableDefaultConstraintViolation();
            contexto.buildConstraintViolationWithTemplate(problema).addConstraintViolation();
            return false;
        }

        private static String problema(String valor, boolean aceitaZero) {
            Matcher m = NUMERO.matcher(valor);
            if (!m.matches()) {
                return "Digite o valor só com números, como 1.234,56.";
            }
            boolean zero = m.group(2).chars().allMatch(c -> c == '0')
                    && (m.group(3) == null || m.group(3).chars().allMatch(c -> c == '0'));
            if (aceitaZero && !m.group(1).isEmpty()) {
                return "O valor não pode ser negativo.";
            }
            if (!aceitaZero && (!m.group(1).isEmpty() || zero)) {
                return "O valor deve ser maior que zero.";
            }
            if (m.group(3) != null && m.group(3).length() > 2) {
                return "Use no máximo 2 casas depois da vírgula.";
            }
            if (m.group(2).replaceFirst("^0+", "").length() > 13) {
                return "O maior valor aceito é 9.999.999.999.999,99.";
            }
            return null;
        }
    }
}
