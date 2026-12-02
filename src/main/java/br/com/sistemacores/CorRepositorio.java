package br.com.sistemacores;

import java.sql.SQLException;
import java.util.List;

/** Contrato de acesso às cores: MySQL (CorDAO) ou memória (CorMemoria). */
public interface CorRepositorio {

    record Resumo(int total, int comuns, int especiais, int metalicas) {}

    void cadastrar(Cor cor) throws SQLException;

    boolean atualizar(Cor cor) throws SQLException;

    boolean excluir(int id) throws SQLException;

    List<Cor> listar(String busca) throws SQLException;

    Resumo resumo() throws SQLException;
}
