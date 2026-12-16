package br.edu.utfpr.edufeed.vlm.service;

public interface VlmProvider {

    String providerName();

    VlmResponse generate(VlmRequest request);
}
