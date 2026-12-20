package vendredi.soir.nofy.data.wardrobe;

import lombok.Getter;
import lombok.NoArgsConstructor;

/** Clothing shapes and colours; an outfit never changes the body. Colours are #RRGGBB. */
@Getter
@NoArgsConstructor
public class Outfit {
  private String name;
  private String top;
  private String sleeves;
  private String legwear;
  private String shoe;
  private String shoeC;
  private String shirt;
  private String jacket;
  private String tie;
  private String suit;
  private String pants;
  private String sock;
  private String pattern;
  private String drawstring;
}
