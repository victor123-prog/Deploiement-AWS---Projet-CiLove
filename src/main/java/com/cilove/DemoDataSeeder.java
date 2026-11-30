package com.cilove;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import javax.imageio.ImageIO;
import org.slf4j.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Comptes de démonstration (désactivé par défaut). Actif uniquement si app.seed-demo=true (variable SEED_DEMO=true).
 * Mot de passe de tous les comptes : Demo1234!   —   e-mails : prenom@demo.cilove.local (sans accent) (déjà confirmés).
 * Les photos sont des avatars illustrés générés par le code (aucune vraie personne) : à remplacer via « Mon profil ».
 * NE JAMAIS activer en production.
 */
@Component @ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
  // prénom, genre, année de naissance, ville, célibataire, « à propos de moi », nombre de photos
  private static final Object[][] DATA = {
    {"Aya","Femme",1998,"Abidjan",true,"Passionnée de cuisine ivoirienne, de voyages et de musique afro. J'adore les randonnées le week-end.",3},
    {"Fatou","Femme",1995,"Bouaké",true,"Enseignante, j'aime la lecture, le cinéma et les voyages. Je rêve de visiter le Maroc.",2},
    {"Mariam","Femme",2000,"Abidjan",true,"Étudiante en droit, fan de football et de séries. J'aime rire et sortir entre amis.",3},
    {"Adjoua","Femme",1993,"Yamoussoukro",true,"Entrepreneuse dans la mode. Je fais du sport tous les matins et je cuisine des plats sains.",1},
    {"Nadia","Femme",1990,"San-Pédro",false,"En couple pour le moment : profil de démonstration.",2},
    {"Estelle","Femme",2002,"Abidjan",true,"Créative : dessin, photographie et danse. Toujours partante pour une expo ou un concert.",4},
    {"Salimata","Femme",1996,"Abidjan",true,"Infirmière et croyante, j'aime la danse, la musique gospel et passer du temps en famille.",2},
    {"Christelle","Femme",1999,"Daloa",true,"Développeuse web, gameuse, fan de mangas et de nouvelles technologies.",3},
    {"Rokia","Femme",1994,"Korhogo",true,"Passionnée de randonnée, de nature et de photographie. J'adore camper et voyager.",2},
    {"Inès","Femme",2001,"Abidjan",true,"Étudiante en médecine, sportive (basket, natation). J'aime la cuisine et les bons films.",1},
    {"Yasmine","Femme",1992,"Abidjan",true,"Journaliste : j'aime lire, écrire, aller au théâtre et visiter des expositions d'art.",3},
    {"Béatrice","Femme",1997,"Bouaké",true,"Passionnée de musique et de chant, j'adore la danse et l'humour. Je cherche quelqu'un de joyeux.",2},
    {"Koffi","Homme",1994,"Abidjan",true,"Ingénieur, football le week-end, cuisine et voyages. J'aime la bonne musique afro.",3},
    {"Yao","Homme",1991,"Bouaké",true,"Photographe, amoureux de la nature, de randonnée et de voyages. J'adore la cuisine locale.",2},
    {"Ibrahim","Homme",1997,"Korhogo",true,"Musicien (guitare et chant), j'aime la danse, les concerts et rire avec mes amis.",3},
    {"Serge","Homme",1989,"Abidjan",false,"Déjà en couple : profil de démonstration.",1},
    {"Kevin","Homme",2001,"Daloa",true,"Étudiant en informatique, gamer, fan de mangas, de technologie et de basket.",2},
    {"Aristide","Homme",1996,"Yamoussoukro",true,"Médecin, calme, sportif (natation, course à pied), j'adore la lecture et le cinéma.",4},
    {"Jean-Marc","Homme",1993,"Abidjan",true,"Entrepreneur dans la restauration, j'adore cuisiner, voyager et le football.",3},
    {"Moussa","Homme",1995,"Abidjan",true,"Croyant, la famille avant tout. J'aime la musique gospel, la danse et les repas partagés.",2},
    {"Cédric","Homme",1998,"San-Pédro",true,"Journaliste sportif, j'aime la lecture, le théâtre, le cinéma et l'art.",2},
    {"Emmanuel","Homme",1999,"Abidjan",true,"Designer graphiste : dessin, photographie, expos d'art et concerts.",3},
    {"Arnaud","Homme",1992,"Abidjan",true,"Coach sportif : course, basket, natation. Je cuisine sain et j'aime le yoga.",2},
    {"Désiré","Homme",1996,"Bouaké",true,"Humoriste amateur, j'adore rire, chanter et danser. Je cherche quelqu'un de joyeux.",3}
  };
  // Simulation : matchs (likes réciproques), likes en attente, conversations
  private static final String[][] MATCHES = {{"Aya","Koffi"},{"Fatou","Aristide"},{"Estelle","Emmanuel"},{"Salimata","Moussa"}};
  private static final String[][] PENDING_LIKES = {{"Mariam","Kevin"},{"Christelle","Kevin"},{"Rokia","Yao"},{"Jean-Marc","Aya"},{"Ibrahim","Béatrice"}};
  // de, à, texte, il y a (minutes)
  private static final Object[][] CHAT = {
    {"Koffi","Aya","Salut Aya ! Ton profil m'a fait sourire. Tu cuisines quoi en ce moment ?",190},
    {"Aya","Koffi","Salut Koffi ! Du kedjenou le dimanche. Et toi, tu te débrouilles en cuisine ?",150},
    {"Koffi","Aya","Je me débrouille ! On s'appelle ce soir en vidéo pour comparer nos recettes ?",20},
    {"Aristide","Fatou","Bonsoir Fatou, tu as lu un bon roman récemment ?",300},
    {"Fatou","Aristide","Oui ! Et toi, tu trouves le temps de lire entre deux gardes ?",240},
    {"Emmanuel","Estelle","Salut ! Tu vas à l'expo de photo ce week-end ?",500},
    {"Estelle","Emmanuel","Oui avec plaisir, on s'y retrouve ?",45},
    {"Moussa","Salimata","Bonjour Salimata, on a la même passion pour le gospel !",700}
  };
  private static final Color[][] PALETTE = {
    {new Color(0xff8a1f), new Color(0xe5304f)}, {new Color(0x7a1d63), new Color(0xe5304f)},
    {new Color(0x138a53), new Color(0x2a1233)}, {new Color(0x3a1450), new Color(0xff8a1f)},
    {new Color(0x1f6feb), new Color(0x7a1d63)}, {new Color(0xe5304f), new Color(0xffc857)}};

  private final UserRepo users; private final PhotoRepo photos; private final PhotoStorage storage; private final PasswordEncoder enc;
  private final CrushRepo crushes; private final MessageRepo msgs;
  public DemoDataSeeder(UserRepo u, PhotoRepo p, PhotoStorage s, PasswordEncoder e, CrushRepo c, MessageRepo m){ users=u; photos=p; storage=s; enc=e; crushes=c; msgs=m; }

  private static String slug(String n){ return Normalizer.normalize(n, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().replace(" ", ""); }
  private static String emailOf(String n){ return slug(n) + "@demo.cilove.local"; }

  @Override public void run(ApplicationArguments args){
    int created = 0; Map<String, Long> ids = new HashMap<>();
    for (Object[] d : DATA) {
      String name = (String) d[0], email = emailOf(name);
      try {
        AppUser u = users.findByEmail(email).orElse(null);
        boolean isNew = u == null;
        if (isNew) { u = new AppUser(); u.setEmail(email); u.setPassword(enc.encode("Demo1234!")); u.setEmailVerified(true); }
        u.setFirstName(name); u.setGender((String) d[1]); u.setBirthDate(LocalDate.of((Integer) d[2], 6, 15)); u.setCity((String) d[3]);
        u.setSingle((Boolean) d[4]); u.setBio((String) d[5]);     // les comptes démo sont remis à jour à chaque démarrage
        users.save(u); ids.put(name, u.getId());
        if (photos.countByUserId(u.getId()) == 0) {
          int n = (Integer) d[6];
          for (int i = 0; i < n; i++) {
            String key = "u" + u.getId() + "/demo-" + i + ".jpg";
            storage.put(key, avatar(u.getId().intValue() + i, "Femme".equals(u.getGender()), i));
            photos.save(new Photo(u.getId(), key));
          }
        }
        if (isNew) created++;
      } catch (Exception e) { log.error("Seed démo : échec pour {}", email, e); }
    }
    try { simulateRelations(ids); } catch (Exception e) { log.error("Seed démo : échec de la simulation de relations", e); }
    if (created > 0) log.warn("Seed démo : {} comptes créés (mot de passe Demo1234!). À désactiver en production.", created);
  }

  private void like(Map<String, Long> ids, String a, String b){
    Long x = ids.get(a), y = ids.get(b);
    if (x != null && y != null && !crushes.existsByFromIdAndToId(x, y)) crushes.save(new Crush(x, y));
  }
  private void simulateRelations(Map<String, Long> ids){
    for (String[] m : MATCHES) { like(ids, m[0], m[1]); like(ids, m[1], m[0]); }
    for (String[] l : PENDING_LIKES) like(ids, l[0], l[1]);
    for (Object[] c : CHAT) {
      Long from = ids.get((String) c[0]), to = ids.get((String) c[1]);
      if (from == null || to == null || !msgs.conversation(from, to, PageRequest.of(0, 1)).isEmpty()) continue;   // pas de doublon au redémarrage
      Message m = new Message(); m.setFromId(from); m.setToId(to); m.setContent((String) c[2]);
      m.setSentAt(Instant.now().minusSeconds(60L * (Integer) c[3]));
      boolean unread = (Integer) c[3] < 60 || "Aya".equals(c[1]);          // démo : Aya a 2 messages non lus ; les autres anciens sont « lus »
      if (!unread) m.setReadAt(m.getSentAt().plusSeconds(120));
      msgs.save(m);
    }
  }

  /** Avatar illustré (dégradé + silhouette), sans texte pour ne dépendre d'aucune police système. */
  private static byte[] avatar(int seed, boolean female, int variant) throws Exception {
    int w = 600, h = 800;
    Color[] c = PALETTE[Math.floorMod(seed, PALETTE.length)];
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    boolean flip = variant % 2 == 1;
    g.setPaint(new GradientPaint(flip ? w : 0, 0, c[0], flip ? 0 : w, h, c[1]));
    g.fillRect(0, 0, w, h);
    g.setColor(new Color(255, 255, 255, 40));
    for (int i = 0; i < 3; i++) g.fillOval(60 + i * 150 + variant * 20, 80 + i * 40, 220 - i * 30, 220 - i * 30);
    Color skin = new Color(255, 255, 255, 215);
    int cx = w / 2 + (variant - 1) * 25;
    g.setColor(skin);
    g.fillOval(cx - 95, 170 + variant * 10, 190, 190);                 // tête
    g.fillRoundRect(cx - 210, 420 + variant * 10, 420, 520, 360, 360); // épaules
    if (female) { g.setColor(new Color(30, 15, 40, 200)); g.fillArc(cx - 115, 150 + variant * 10, 230, 230, 0, 180); g.fillRoundRect(cx - 120, 250 + variant * 10, 40, 190, 40, 40); g.fillRoundRect(cx + 80, 250 + variant * 10, 40, 190, 40, 40); }
    else { g.setColor(new Color(30, 15, 40, 200)); g.fillArc(cx - 100, 160 + variant * 10, 200, 150, 0, 180); }
    g.dispose();
    ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(img, "jpg", bo); return bo.toByteArray();
  }
}
