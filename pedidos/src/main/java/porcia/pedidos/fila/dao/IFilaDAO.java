package porcia.pedidos.fila.dao;

import java.time.Duration;
import java.util.OptionalLong;

public interface IFilaDAO {

    /** Quem já está na fila mantém o número. Quem deixou o passe vencer volta para o fim. */
    void entrar(String sessao);

    /** No máximo uma vez por segundo entre todas as réplicas. Tempo parado não acumula vaga além do ritmo de um segundo. */
    void avancar(int porSegundo);

    void darPasseSeForAVez(String sessao, Duration passe);

    /** Vazio para quem tem passe ou não está na fila. */
    OptionalLong posicao(String sessao);

    /** Falso se não há passe valendo. Entre chamadas simultâneas com o mesmo passe, só uma recebe verdadeiro. */
    boolean gastarPasse(String sessao);

    void apagarAntigos();
}
