package porcia.pedidos.pedido.dominio;

/** RESERVADO e EM_ANALISE seguram estoque; os outros três são finais. */
public enum EstadoDoPedido {
    RESERVADO, EM_ANALISE, CONFIRMADO, RECUSADO, EXPIRADO
}
