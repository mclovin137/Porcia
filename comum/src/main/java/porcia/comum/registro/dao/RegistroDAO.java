package porcia.comum.registro.dao;

import jakarta.enterprise.context.ApplicationScoped;
import porcia.comum.Banco;
import porcia.comum.registro.dominio.Registro;

/** Só inclui: o banco recusa alteração na tabela {@code registro}. */
@ApplicationScoped
public class RegistroDAO implements IRegistroDAO {

    private final Banco banco;

    RegistroDAO(Banco banco) {
        this.banco = banco;
    }

    @Override
    public void incluir(Registro r) {
        banco.executar("insert into registro (quem, acao, alvo, resultado, correlacao) values (?, ?, ?, ?, ?)", r.quem().name(), r.acao(), r.alvo(),
                r.resultado(), r.correlacao());
    }

    @Override
    public int apagarAntigos() {
        return banco.executar("delete from registro where quando < now() - interval '365 days'");
    }
}
