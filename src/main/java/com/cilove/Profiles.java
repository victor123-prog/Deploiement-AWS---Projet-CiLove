package com.cilove;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Service;
@Service
public class Profiles {
  private final PhotoRepo photos; @PersistenceContext private EntityManager em;
  public Profiles(PhotoRepo p){ photos=p; }
  public List<ProfileDto> dtos(List<AppUser> l){
    if (l.isEmpty()) return List.of();
    Map<Long,List<Long>> m = photos.findByUserIdInOrderByIdAsc(l.stream().map(AppUser::getId).toList()).stream()
      .collect(Collectors.groupingBy(Photo::getUserId, Collectors.mapping(Photo::getId, Collectors.toList())));
    return l.stream().map(u -> new ProfileDto(u.getId(),u.getFirstName(),u.getAge(),u.getGender(),u.getCity(),u.getBio(),m.getOrDefault(u.getId(),List.of()),u.isSingle())).toList();
  }
  public ProfileDto dto(AppUser u){ return dtos(List.of(u)).get(0); }
  public List<AppUser> discover(Long me, Integer minAge, Integer maxAge, String gender, String city){
    // Recherche : uniquement des célibataires, vérifiés et non suspendus

    StringBuilder q = new StringBuilder("select u from AppUser u where u.id<>:me and u.suspended=false and u.emailVerified=true and u.single=true"
      + " and u.id not in (select c.toId from Crush c where c.fromId=:me)"
      + " and u.id not in (select d.fromId from Crush d where d.toId=:me and d.declined=true)"
      + " and u.id not in (select b.blockedId from Block b where b.blockerId=:me)"
      + " and u.id not in (select b.blockerId from Block b where b.blockedId=:me)");
    if (minAge!=null) q.append(" and u.birthDate<=:maxBirth");
    if (maxAge!=null) q.append(" and u.birthDate>:minBirth");
    if (gender!=null) q.append(" and u.gender=:g");
    if (city!=null) q.append(" and lower(u.city) like :city");
    q.append(" order by u.id desc");
    LocalDate today = LocalDate.now();
    TypedQuery<AppUser> tq = em.createQuery(q.toString(), AppUser.class).setParameter("me", me).setMaxResults(50);
    if (minAge!=null) tq.setParameter("maxBirth", today.minusYears(Math.max(18,minAge)));
    if (maxAge!=null) tq.setParameter("minBirth", today.minusYears(maxAge+1L));
    if (gender!=null) tq.setParameter("g", gender);
    if (city!=null) tq.setParameter("city", city.toLowerCase().replaceAll("[%_\\\\]","").trim() + "%");
    return tq.getResultList();
  }
}
