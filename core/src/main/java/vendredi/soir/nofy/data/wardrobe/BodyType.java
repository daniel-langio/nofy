package vendredi.soir.nofy.data.wardrobe;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One parametric torso: shoulder, chest, waist and hip widths, plus thickness factors. The "own"
 * type carries no parameters; the character's own {@link CharacterBody} applies instead.
 */
@Getter
@NoArgsConstructor
public class BodyType {
  private String name;
  private BodyGroup group;
  private float sh;
  private float ch;
  private float wa;
  private float hp;
  private float bust;
  private float waistY;
  private float arm = 1f;
  private float leg = 1f;
  private float legLen = 1f;
  private float thigh = 1f;

  /** A boxy outline whose corners the exporter softens with a round-joined stroke. */
  private boolean angular;
}
