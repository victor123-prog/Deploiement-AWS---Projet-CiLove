package com.cilove;
import org.springframework.stereotype.Service;
@Service
public class RelationService {
  private final UserRepo users; private final CrushRepo crushes; private final BlockRepo blocks;
  public RelationService(UserRepo u, CrushRepo c, BlockRepo b){ users=u; crushes=c; blocks=b; }
  public boolean mutual(Long a, Long b){ return crushes.existsByFromIdAndToId(a,b) && crushes.existsByFromIdAndToId(b,a); }
  public boolean blocked(Long a, Long b){ return blocks.existsByBlockerIdAndBlockedId(a,b) || blocks.existsByBlockerIdAndBlockedId(b,a); }
  /** Chat et appel : match mutuel, aucun blocage, l'autre compte est actif et vérifié. */
  public boolean canInteract(Long a, Long b){
    return mutual(a,b) && !blocked(a,b) && users.findById(b).map(u -> u.isEmailVerified() && !u.isSuspended()).orElse(false);
  }
}
