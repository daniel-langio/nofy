package vendredi.soir.nofy.entity;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Getter;

/** Interchangeable parts on one bone, of which at most one is drawn. */
public class Slot implements Drawable {
  @Getter private final String id;
  @Getter private final int z;
  private final Map<String, BodyPart> variants;
  private BodyPart active;

  public Slot(String id, int z, Map<String, BodyPart> variants) {
    this.id = id;
    this.z = z;
    this.variants = variants;
  }

  /** Shows the variant, or nothing if this slot has no such variant. */
  public void activate(String variantId) {
    this.active = variants.get(variantId);
  }

  public boolean hasActive() {
    return active != null;
  }

  public String getActiveVariantId() {
    return variants.entrySet().stream()
        .filter(entry -> entry.getValue() == active)
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(null);
  }

  @Override
  public void draw(Batch batch) {
    if (active != null) {
      active.draw(batch);
    }
  }

  @Override
  public Set<Texture> getTexturesToDispose() {
    Set<Texture> textures = new HashSet<>();
    variants.values().forEach(part -> textures.addAll(part.getTexturesToDispose()));
    return textures;
  }
}
