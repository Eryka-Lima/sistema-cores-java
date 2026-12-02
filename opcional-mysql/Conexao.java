package br.com.sistemacores;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Entrega conexões JDBC usando o DataSource configurado em
 * application.properties (nada de senha dentro do código).
 */
@Component
public class Conexao {

    private final DataSource dataSource;

    public Conexao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Connection conectar() throws SQLException {
        return dataSource.getConnection();
    }
}
