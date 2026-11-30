package com.cilove;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
/** Bucket S3 PRIVÉ : les photos ne sont servies que par l'application (utilisateurs connectés). */
@Service @ConditionalOnExpression("!'${app.s3.bucket:}'.isEmpty()")
public class S3PhotoStorage implements PhotoStorage {
  private final S3Client s3; private final String bucket;
  public S3PhotoStorage(@Value("${app.s3.bucket}") String b, @Value("${app.s3.region}") String r){ bucket=b; s3 = S3Client.builder().region(Region.of(r)).build(); }
  public void put(String key, byte[] d){ s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType("image/jpeg").build(), RequestBody.fromBytes(d)); }
  public byte[] get(String key){ return s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray(); }
  public void delete(String key){ try { s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build()); } catch (Exception ignored) {} }
}
