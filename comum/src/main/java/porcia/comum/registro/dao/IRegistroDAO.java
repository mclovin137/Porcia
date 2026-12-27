package porcia.comum.registro.dao;

import porcia.comum.registro.dominio.Registro;

public interface IRegistroDAO {

    /** Chamar dentro da transação que faz a mudança. */
    void incluir(Registro registro);

    /** Um ano. */
    int apagarAntigos();
}
