package com.cilove;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.security.Principal;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController @RequestMapping("/api/photos")
public class PhotoController {
  private final PhotoRepo photos; private final UserRepo users; private final PhotoStorage storage; private final RelationService rel;
  public PhotoController(PhotoRepo p, UserRepo u, PhotoStorage s, RelationService r){ photos=p; users=u; storage=s; rel=r; }
  private AppUser me(Principal p){ return users.findByEmail(p.getName()).orElseThrow(); }

  @PostMapping(consumes = "multipart/form-data")
  public ResponseEntity<?> upload(@RequestParam("file") MultipartFile f, Principal p){
    AppUser u = me(p);
    if (photos.countByUserId(u.getId()) >= 6) return ResponseEntity.badRequest().body(Map.of("error","MAX_PHOTOS"));
    try {
      byte[] jpg = normalize(f.getBytes());
      String key = "u" + u.getId() + "/" + UUID.randomUUID() + ".jpg";
      storage.put(key, jpg);
      return ResponseEntity.ok(Map.of("id", photos.save(new Photo(u.getId(), key)).getId()));
    } catch (IOException e) { return ResponseEntity.badRequest().body(Map.of("error","INVALID_IMAGE")); }
  }
  /** Accepte JPEG/PNG uniquement, limite la taille, REDIMENSIONNE et RÉ-ENCODE en JPEG : supprime les métadonnées EXIF (GPS, appareil). */
  private byte[] normalize(byte[] raw) throws IOException {
    try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(raw))) {
      var it = ImageIO.getImageReaders(in);
      if (!it.hasNext()) throw new IOException("format");
      var rd = it.next(); rd.setInput(in);
      String fmt = rd.getFormatName().toLowerCase();
      if (!(fmt.equals("jpeg") || fmt.equals("png")) || rd.getWidth(0) > 8000 || rd.getHeight(0) > 8000) throw new IOException("format");
      BufferedImage img = rd.read(0); rd.dispose();
      double s = Math.min(1.0, 1080.0 / Math.max(img.getWidth(), img.getHeight()));
      int w = Math.max(1,(int)(img.getWidth()*s)), h = Math.max(1,(int)(img.getHeight()*s));
      BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
      Graphics2D g = out.createGraphics();
      g.setColor(Color.WHITE); g.fillRect(0,0,w,h);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.drawImage(img, 0, 0, w, h, null); g.dispose();
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(out, "jpg", bo); return bo.toByteArray();
    }
  }
  @GetMapping("/{id}")
  public ResponseEntity<byte[]> get(@PathVariable Long id, Principal p){
    Photo ph = photos.findById(id).orElse(null); Long m = me(p).getId();
    if (ph == null || (!ph.getUserId().equals(m) && rel.blocked(m, ph.getUserId()))) return ResponseEntity.notFound().build();
    try {
      return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
        .header("X-Content-Type-Options","nosniff").body(storage.get(ph.getStorageKey()));
    } catch (Exception e) { return ResponseEntity.notFound().build(); }
  }
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id, Principal p){
    Photo ph = photos.findById(id).orElse(null);
    if (ph == null || !ph.getUserId().equals(me(p).getId())) return ResponseEntity.notFound().build();
    storage.delete(ph.getStorageKey()); photos.delete(ph); return ResponseEntity.noContent().build();
  }
}
