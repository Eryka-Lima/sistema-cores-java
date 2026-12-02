package br.com.sistemacores;

import org.springframework.stereotype.Repository;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Modo mock: guarda as cores em memória (somem ao reiniciar). */
@Repository
public class CorMemoria implements CorRepositorio {

    private final List<Cor> cores = new ArrayList<>();
    private int proximoId = 1;

    public CorMemoria() {
        try {
            cadastrar(new Cor("Vermelho Carmim", "Vermelhos", "#960018", "COMUM"));
            cadastrar(new Cor("Azul Royal", "Azuis", "#2451B7", "COMUM"));
            cadastrar(new Cor("Verde Musgo", "Verdes", "#5B6B3A", "COMUM"));
            cadastrar(new CorEspecial("Dourado", "Amarelos", "#D4AF37", true, "Brilhante"));
            cadastrar(new CorEspecial("Prata Lunar", "Cinzas", "#C0C4C8", true, "Cromado"));
            cadastrar(new CorEspecial("Rosa Pérola", "Rosas", "#F4D6DC", false, "Perolado"));
        } catch (SQLIntegrityConstraintViolationException ignorado) {
            // dados iniciais não se repetem
        }
    }

    @Override
    public synchronized void cadastrar(Cor cor) throws SQLIntegrityConstraintViolationException {
        verificarHexDuplicado(cor, -1);
        cor.setId(proximoId++);
        cores.add(cor);
    }

    @Override
    public synchronized boolean atualizar(Cor cor) throws SQLIntegrityConstraintViolationException {
        for (int i = 0; i < cores.size(); i++) {
            if (cores.get(i).getId() == cor.getId()) {
                verificarHexDuplicado(cor, cor.getId());
                cores.set(i, cor);
                return true;
            }
        }
        return false;
    }

    @Override
    public synchronized boolean excluir(int id) {
        return cores.removeIf(c -> c.getId() == id);
    }

    @Override
    public synchronized List<Cor> listar(String busca) {
        String termo = busca == null ? "" : busca.trim().toLowerCase();
        return cores.stream()
                .filter(c -> c.getNome().toLowerCase().contains(termo))
                .sorted(Comparator.comparing(c -> c.getNome().toLowerCase()))
                .toList();
    }

    @Override
    public synchronized Resumo resumo() {
        int especiais = (int) cores.stream().filter(c -> c instanceof CorEspecial).count();
        int metalicas = (int) cores.stream()
                .filter(c -> c instanceof CorEspecial e && e.isMetalica()).count();
        return new Resumo(cores.size(), cores.size() - especiais, especiais, metalicas);
    }

    private void verificarHexDuplicado(Cor nova, int idIgnorado) throws SQLIntegrityConstraintViolationException {
        for (Cor c : cores) {
            if (c.getId() != idIgnorado && c.getCodigoHex().equalsIgnoreCase(nova.getCodigoHex())) {
                throw new SQLIntegrityConstraintViolationException("Código HEX duplicado");
            }
        }
    }
}
