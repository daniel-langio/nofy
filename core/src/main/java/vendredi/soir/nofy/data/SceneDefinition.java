package vendredi.soir.nofy.data;

import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SceneDefinition {
  private String id;
  private List<EntityInstanceDefinition> entities;
  private boolean depthSorted; // draw entities back to front by their feet; false keeps list order
  private Float simulationRange; // world units around the camera target; null = unbounded
}
