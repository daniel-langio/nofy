package vendredi.soir.nofy.lwjgl3.demo;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

/** Screen-space overlay listing what a demo shows and the commands that drive it. */
public class DemoHelp {
  private final String text;
  private final SpriteBatch batch = new SpriteBatch();
  private final BitmapFont font = new BitmapFont();

  /**
   * @param runCommand the Gradle command that starts the demo
   * @param lines the features on show and the keys that drive them
   */
  public DemoHelp(String runCommand, String... lines) {
    this.text = "$ " + runCommand + "\n" + String.join("\n", lines);
  }

  public void draw() {
    batch.setProjectionMatrix(
        new Matrix4().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
    batch.begin();
    font.draw(batch, text, 10, Gdx.graphics.getHeight() - 10);
    batch.end();
  }

  public void dispose() {
    batch.dispose();
    font.dispose();
  }
}
