package com.estoque.application.port.in;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, String identifier) {
        super(resource + " não encontrado: " + identifier);
    }
}
