package vendredi.soir.nofy.data;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** One drawable choice of a slot, placed like a bone's own part (see BoneDefinition). */
@Getter
@NoArgsConstructor
public class SlotVariantDefinition {
  private String id;
  private String part;
  private float trimX;
  private float trimY;
  private float partWidth;
  private float partHeight;
}
