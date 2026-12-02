package br.com.sistemacores.controller;

import br.com.sistemacores.Cor;
import br.com.sistemacores.CorRepositorio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/cores")
public class CorController {

    private final CorRepositorio dao;

    public CorController(CorRepositorio dao) {
        this.dao = dao;
    }

    @GetMapping
    public List<CorDTO> listar(@RequestParam(name = "busca", required = false) String busca) throws SQLException {
        return dao.listar(busca).stream().map(CorDTO::de).toList();
    }

    @GetMapping("/resumo")
    public CorRepositorio.Resumo resumo() throws SQLException {
        return dao.resumo();
    }

    @PostMapping
    public ResponseEntity<CorDTO> cadastrar(@Valid @RequestBody CorDTO dto) throws SQLException {
        exigirAcabamentoSeEspecial(dto);
        Cor cor = dto.paraEntidade();
        dao.cadastrar(cor);
        return ResponseEntity.status(HttpStatus.CREATED).body(CorDTO.de(cor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CorDTO> atualizar(@PathVariable("id") int id, @Valid @RequestBody CorDTO dto)
            throws SQLException {
        exigirAcabamentoSeEspecial(dto);
        Cor cor = dto.paraEntidade();
        cor.setId(id);
        return dao.atualizar(cor)
                ? ResponseEntity.ok(CorDTO.de(cor))
                : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable("id") int id) throws SQLException {
        return dao.excluir(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private void exigirAcabamentoSeEspecial(CorDTO dto) {
        if ("ESPECIAL".equals(dto.tipo()) && (dto.acabamento() == null || dto.acabamento().isBlank())) {
            throw new IllegalArgumentException("Selecione o acabamento da cor especial.");
        }
    }
}
