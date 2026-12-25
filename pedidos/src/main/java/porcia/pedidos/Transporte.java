package porcia.pedidos;

/** De onde vem o preço do frete. Pode lançar qualquer exceção: quem chama usa a tabela de reserva. */
interface Transporte {

    Frete cotar(String uf, Carga carga);
}
