package br.com.sistemacores;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
@ConditionalOnProperty(name = "app.modo-mock", havingValue = "false")
public class CorDAO implements CorRepositorio {

    private static final String SELECT = """
            SELECT c.id, c.nome, c.familia, c.codigo_hex, c.tipo,
                   e.metalica, e.acabamento
            FROM cor c
            LEFT JOIN cor_especial e ON e.cor_id = c.id
            """;

    private final Conexao conexao;

    public CorDAO(Conexao conexao) {
        this.conexao = conexao;
    }

    @Override
    public void cadastrar(Cor cor) throws SQLException {
        try (Connection conn = conexao.conectar()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO cor (nome, familia, codigo_hex, tipo) VALUES (?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, cor.getNome());
                    stmt.setString(2, cor.getFamilia());
                    stmt.setString(3, cor.getCodigoHex());
                    stmt.setString(4, cor.getTipo());
                    stmt.executeUpdate();

                    try (ResultSet chaves = stmt.getGeneratedKeys()) {
                        if (chaves.next()) {
                            cor.setId(chaves.getInt(1));
                        }
                    }
                }
                salvarDadosEspeciais(conn, cor);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** Retorna false quando o id não existe. */
    @Override
    public boolean atualizar(Cor cor) throws SQLException {
        try (Connection conn = conexao.conectar()) {
            conn.setAutoCommit(false);
            try {
                String sql = "UPDATE cor SET nome = ?, familia = ?, codigo_hex = ?, tipo = ? WHERE id = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, cor.getNome());
                    stmt.setString(2, cor.getFamilia());
                    stmt.setString(3, cor.getCodigoHex());
                    stmt.setString(4, cor.getTipo());
                    stmt.setInt(5, cor.getId());
                    if (stmt.executeUpdate() == 0) {
                        conn.rollback();
                        return false;
                    }
                }
                salvarDadosEspeciais(conn, cor);
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    @Override
    public boolean excluir(int id) throws SQLException {
        // cor_especial é removida junto (ON DELETE CASCADE)
        try (Connection conn = conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM cor WHERE id = ?")) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public List<Cor> listar(String busca) throws SQLException {
        String sql = SELECT + " WHERE c.nome LIKE ? ORDER BY c.nome";
        List<Cor> cores = new ArrayList<>();

        try (Connection conn = conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + (busca == null ? "" : busca.trim()) + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cores.add(mapearCor(rs));
                }
            }
        }
        return cores;
    }

    @Override
    public Resumo resumo() throws SQLException {
        String sql = """
                SELECT COUNT(*) AS total,
                       COALESCE(SUM(c.tipo = 'COMUM'), 0) AS comuns,
                       COALESCE(SUM(c.tipo = 'ESPECIAL'), 0) AS especiais,
                       COALESCE(SUM(e.metalica), 0) AS metalicas
                FROM cor c
                LEFT JOIN cor_especial e ON e.cor_id = c.id
                """;

        try (Connection conn = conexao.conectar();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            rs.next();
            return new Resumo(rs.getInt("total"), rs.getInt("comuns"),
                    rs.getInt("especiais"), rs.getInt("metalicas"));
        }
    }

    private void salvarDadosEspeciais(Connection conn, Cor cor) throws SQLException {
        if (cor instanceof CorEspecial especial) {
            String sql = """
                    INSERT INTO cor_especial (cor_id, metalica, acabamento)
                    VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        metalica = VALUES(metalica),
                        acabamento = VALUES(acabamento)
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, cor.getId());
                stmt.setBoolean(2, especial.isMetalica());
                stmt.setString(3, especial.getAcabamento());
                stmt.executeUpdate();
            }
        } else {
            // virou cor comum: remove os dados especiais, se existirem
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM cor_especial WHERE cor_id = ?")) {
                stmt.setInt(1, cor.getId());
                stmt.executeUpdate();
            }
        }
    }

    private Cor mapearCor(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String nome = rs.getString("nome");
        String familia = rs.getString("familia");
        String codigoHex = rs.getString("codigo_hex");
        String tipo = rs.getString("tipo");

        if ("ESPECIAL".equalsIgnoreCase(tipo)) {
            return new CorEspecial(id, nome, familia, codigoHex,
                    rs.getBoolean("metalica"), rs.getString("acabamento"));
        }
        return new Cor(id, nome, familia, codigoHex, tipo);
    }
}
