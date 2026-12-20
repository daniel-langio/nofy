package vendredi.soir.nofy.lwjgl3.demo.coop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import vendredi.soir.nofy.Main;
import vendredi.soir.nofy.lwjgl3.StartupHelper;

/** Hosts a co-op game (no arguments, or a port) or joins one ("host:port"). */
public class CoopLauncher {
  public static void main(String[] args) {
    if (StartupHelper.startNewJvmIfRequired()) return;

    if (args.length > 0 && args[0].contains(":")) {
      CoopDemo.joinAddress = args[0];
    } else if (args.length > 0) {
      CoopDemo.hostPort = Integer.parseInt(args[0]);
    }
    Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
    configuration.setTitle(
        CoopDemo.joinAddress == null ? "Nofy - co-op host" : "Nofy - co-op guest");
    configuration.useVsync(true);
    configuration.setWindowedMode(1000, 1000);

    new Lwjgl3Application(new Main(CoopDemo::new), configuration);
  }
}
