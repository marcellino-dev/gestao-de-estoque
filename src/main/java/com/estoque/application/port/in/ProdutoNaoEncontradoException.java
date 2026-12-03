package com.estoque.application.port.in;

public class ProdutoNaoEncontradoException extends ResourceNotFoundException {

    public ProdutoNaoEncontradoException(String codigoLido) {
        super("Produto", codigoLido);
    }
}
