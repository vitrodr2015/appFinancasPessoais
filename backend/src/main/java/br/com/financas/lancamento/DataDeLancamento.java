package br.com.financas.lancamento;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/** Data existente, escrita como AAAA-MM-DD, dentro dos anos que a lista de meses alcança. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DataDeLancamento.Validador.class)
public @interface DataDeLancamento {

    String message() default "Informe uma data que exista, com o ano entre 2000 e 2102.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<DataDeLancamento, String> {

        private static final Pattern FORMATO = Pattern.compile("(20\\d\\d|210[0-2])-\\d\\d-\\d\\d");

        @Override
        public boolean isValid(String data, ConstraintValidatorContext contexto) {
            if (data == null || data.isEmpty()) {
                return true; // o @NotBlank avisa
            }
            if (!FORMATO.matcher(data).matches()) {
                return false;
            }
            try {
                LocalDate.parse(data);
                return true;
            } catch (DateTimeParseException e) {
                return false;
            }
        }
    }
}
