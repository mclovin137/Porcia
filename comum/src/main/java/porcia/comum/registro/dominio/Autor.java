package porcia.comum.registro.dominio;

/** Quem causou a mudança. Nunca uma pessoa: a loja não tem cadastro, e a sessão não entra aqui. */
public enum Autor {
    ADMINISTRACAO, CLIENTE, PAGAMENTO
}
