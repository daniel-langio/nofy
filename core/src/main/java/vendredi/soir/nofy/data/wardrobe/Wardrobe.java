package vendredi.soir.nofy.data.wardrobe;

import java.util.HashMap;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** wardrobe.json: the body types and outfits every character can wear, and each one's own body. */
@Getter
@NoArgsConstructor
public class Wardrobe {
  private HashMap<String, BodyType> bodyTypes;
  private HashMap<String, Outfit> outfits;
  private HashMap<String, CharacterBody> characterBodies;
}
