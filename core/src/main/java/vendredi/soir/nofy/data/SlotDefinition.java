package vendredi.soir.nofy.data;

import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Interchangeable parts pinned to one bone, one active at a time: eyes, brows, mouth and mustache
 * on the head, the gesture of a hand.
 *
 * <p>A slot whose id is its bone's id (hand_near, hand_far) replaces the bone's own part while a
 * variant is active; any other slot is drawn over it.
 */
@Getter
@NoArgsConstructor
public class SlotDefinition {
  private String id;
  private String bone;
  private int z;
  private List<SlotVariantDefinition> variants;
}
