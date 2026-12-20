package vendredi.soir.nofy.data.wardrobe;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** A character's own torso widths and bottom edge, used by the "own" body type. */
@Getter
@NoArgsConstructor
public class CharacterBody {
  private float sh;
  private float ch;
  private float wa;
  private float hp;
  private float yb;
}
