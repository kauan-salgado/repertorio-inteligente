package br.com.repertorio;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Guarda as músicas na tabela "musicas" do MySQL. */
public final class MusicaRepositoryMySql implements MusicaRepository {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String COLUNAS = "id, titulo, artista, tom, ritmo, bpm, progressao";
    private static final String INSERIR =
            "INSERT INTO musicas (titulo, artista, tom, ritmo, bpm, progressao) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String LISTAR = "SELECT " + COLUNAS + " FROM musicas ORDER BY titulo";
    private static final String BUSCAR = "SELECT " + COLUNAS + " FROM musicas WHERE id = ?";
    private static final String ATUALIZAR =
            "UPDATE musicas SET titulo = ?, artista = ?, tom = ?, ritmo = ?, bpm = ?, progressao = ? WHERE id = ?";
    private static final String EXCLUIR = "DELETE FROM musicas WHERE id = ?";

    private final String url;
    private final String usuario;
    private final String senha;

    public MusicaRepositoryMySql(String url, String usuario, String senha) {
        carregarDriver();
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
    }

    @Override
    public Musica salvar(Musica musica) {
        try (Connection conexao = conectar();
             PreparedStatement comando = conexao.prepareStatement(INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            preencherCampos(comando, musica);
            comando.executeUpdate();
            try (ResultSet chaves = comando.getGeneratedKeys()) {
                chaves.next();
                return musica.comId(chaves.getLong(1));
            }
        } catch (SQLException erro) {
            throw new BancoIndisponivelException("Não foi possível salvar a música.", erro);
        }
    }

    @Override
    public List<Musica> listar() {
        try (Connection conexao = conectar();
             PreparedStatement comando = conexao.prepareStatement(LISTAR);
             ResultSet linhas = comando.executeQuery()) {
            List<Musica> musicas = new ArrayList<>();
            while (linhas.next()) {
                musicas.add(lerMusica(linhas));
            }
            return List.copyOf(musicas);
        } catch (SQLException erro) {
            throw new BancoIndisponivelException("Não foi possível listar as músicas.", erro);
        }
    }

    @Override
    public Optional<Musica> buscarPorId(long id) {
        try (Connection conexao = conectar();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR)) {
            comando.setLong(1, id);
            try (ResultSet linhas = comando.executeQuery()) {
                return linhas.next() ? Optional.of(lerMusica(linhas)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new BancoIndisponivelException("Não foi possível buscar a música.", erro);
        }
    }

    @Override
    public boolean atualizar(Musica musica) {
        try (Connection conexao = conectar();
             PreparedStatement comando = conexao.prepareStatement(ATUALIZAR)) {
            preencherCampos(comando, musica);
            comando.setLong(7, musica.id());
            return comando.executeUpdate() > 0;
        } catch (SQLException erro) {
            throw new BancoIndisponivelException("Não foi possível atualizar a música.", erro);
        }
    }

    /** Os seis primeiros "?" do INSERT e do UPDATE, na mesma ordem. */
    private static void preencherCampos(PreparedStatement comando, Musica musica) throws SQLException {
        comando.setString(1, musica.titulo());
        comando.setString(2, musica.artista());
        comando.setString(3, musica.tom().nome());
        comando.setString(4, musica.ritmo());
        comando.setInt(5, musica.bpm());
        comando.setString(6, musica.textoDaProgressao());
    }

    @Override
    public boolean excluir(long id) {
        try (Connection conexao = conectar();
             PreparedStatement comando = conexao.prepareStatement(EXCLUIR)) {
            comando.setLong(1, id);
            return comando.executeUpdate() > 0;
        } catch (SQLException erro) {
            throw new BancoIndisponivelException("Não foi possível excluir a música.", erro);
        }
    }

    /** Registra o driver na hora; sem isso, as linhas de execução do servidor web não o encontram. */
    private static void carregarDriver() {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException erro) {
            throw new BancoIndisponivelException("O driver do MySQL não está instalado.", erro);
        }
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
    }

    private static Musica lerMusica(ResultSet linha) throws SQLException {
        String textoDoTom = linha.getString("tom");
        Tom tom = Tom.ler(textoDoTom)
                .orElseThrow(() -> new SQLException("Tom inválido no banco: " + textoDoTom));
        return new Musica(
                linha.getLong("id"),
                linha.getString("titulo"),
                linha.getString("artista"),
                tom,
                linha.getString("ritmo"),
                linha.getInt("bpm"),
                LeitorDeCifra.extrairAcordes(linha.getString("progressao")));
    }
}
