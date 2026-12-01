package com.finnest.storage;

import java.io.InputStream;

public interface FileStorage {

    void save(String key, byte[] data);

    InputStream open(String key);

    void delete(String key);
}
