package br.com.sistemacores.controller;

import br.com.sistemacores.Cor;
import br.com.sistemacores.CorEspecial;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formato JSON trocado com a interface web. */
public record CorDTO(
        Integer id,
        @NotBlank(message = "Informe o nome da cor.")
        @Size(max = 50, message = "O nome aceita até 50 caracteres.")
        String nome,
        @NotBlank(message = "Informe a família da cor.")
        @Size(max = 50, message = "A família aceita até 50 caracteres.")
        String familia,
        @NotBlank(message = "Informe o código HEX.")
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Use o formato #RRGGBB, por exemplo #FFD700.")
        String codigoHex,
        @Pattern(regexp = "COMUM|ESPECIAL", message = "O tipo deve ser COMUM ou ESPECIAL.")
        String tipo,
        Boolean metalica,
        String acabamento) {

    public Cor paraEntidade() {
        String hex = codigoHex.toUpperCase();
        if ("ESPECIAL".equals(tipo)) {
            return new CorEspecial(nome.trim(), familia.trim(), hex,
                    Boolean.TRUE.equals(metalica), acabamento.trim());
        }
        return new Cor(nome.trim(), familia.trim(), hex, "COMUM");
    }

    public static CorDTO de(Cor cor) {
        if (cor instanceof CorEspecial e) {
            return new CorDTO(e.getId(), e.getNome(), e.getFamilia(), e.getCodigoHex(),
                    e.getTipo(), e.isMetalica(), e.getAcabamento());
        }
        return new CorDTO(cor.getId(), cor.getNome(), cor.getFamilia(), cor.getCodigoHex(),
                cor.getTipo(), null, null);
    }
}
