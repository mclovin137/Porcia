package porcia.pedidos;

/** RESERVADO e EM_ANALISE seguram estoque; os outros três são finais. */
enum Estado {
    RESERVADO, EM_ANALISE, CONFIRMADO, RECUSADO, EXPIRADO
}
