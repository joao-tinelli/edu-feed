package br.edu.utfpr.edufeed.storage;

public interface ImageStorage {

    void save(String key, byte[] content);

    byte[] load(String key);

    void delete(String key);

    boolean exists(String key);
}
