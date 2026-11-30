package com.cilove;
import java.io.IOException;
public interface PhotoStorage { void put(String key, byte[] data) throws IOException; byte[] get(String key) throws IOException; void delete(String key); }
