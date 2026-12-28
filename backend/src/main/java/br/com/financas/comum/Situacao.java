package br.com.financas.comum;

import jakarta.validation.constraints.NotNull;

/** Corpo de PATCH .../situacao: ativar ou desativar um cadastro. */
public record Situacao(@NotNull(message = "Informe se fica ativa ou não.") Boolean ativa) {
}
