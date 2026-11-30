package com.cilove;
import java.io.IOException;
import java.nio.file.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
@Service @ConditionalOnExpression("'${app.s3.bucket:}'.isEmpty()")
public class LocalPhotoStorage implements PhotoStorage {
  private final Path root;
  public LocalPhotoStorage(@Value("${app.photos.dir}") String dir){ root = Path.of(dir).toAbsolutePath().normalize(); }
  private Path path(String key){ Path p = root.resolve(key).normalize(); if (!p.startsWith(root)) throw new IllegalArgumentException(); return p; }
  public void put(String key, byte[] d) throws IOException { Path p = path(key); Files.createDirectories(p.getParent()); Files.write(p, d); }
  public byte[] get(String key) throws IOException { return Files.readAllBytes(path(key)); }
  public void delete(String key){ try { Files.deleteIfExists(path(key)); } catch (IOException ignored) {} }
}
