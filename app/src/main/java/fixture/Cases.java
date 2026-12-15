package fixture;

import fixture.homemade.Greeting;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.util.StringUtils;

/** One method per case of the README's table; each answers what it did, never throws. */
final class Cases {
  private Cases() {}

  /** Everything a start exercises, in the table's order. */
  static Map<String, String> atStart() {
    Map<String, String> did = new LinkedHashMap<>();
    did.put("1 commons-text (declared, executed)", executed());
    did.put("2 jackson-databind (declared, loaded only)", loadedOnly());
    did.put("3 snakeyaml (declared, never touched)", "untouched");
    did.put("4 gson (declared, executed on /lazy)", "waiting for /lazy");
    did.put("5 spring-core (declared, no pom.properties)", hashOnly());
    did.put("6 homemade (declared, unknown to registries)", Greeting.text());
    did.put("7 commons-collections (NOT declared)", undeclared());
    return did;
  }

  private static String executed() {
    return new StringSubstitutor(Map.of("who", "agent")).replace("hello ${who}");
  }

  /** Loads the class and stops before its initialiser, so nothing of the jar runs. */
  private static String loadedOnly() {
    return named("com.fasterxml.jackson.databind.ObjectMapper", false);
  }

  private static String hashOnly() {
    return StringUtils.capitalize("ran");
  }

  /** Reached by name only: the pom declares no such jar, the run script may add one. */
  private static String undeclared() {
    try {
      Class<?> map = Class.forName("org.apache.commons.collections.map.LRUMap");
      return "built " + map.getConstructor().newInstance().getClass().getSimpleName();
    } catch (ReflectiveOperationException | LinkageError absent) {
      return "absent from this run";
    }
  }

  /** The late one: nothing of gson loads until a request asks for it. */
  static String lazy() {
    try {
      Object gson = Class.forName("com.google.gson.Gson").getConstructor().newInstance();
      return (String)
          gson.getClass().getMethod("toJson", Object.class).invoke(gson, Map.of("lazy", "ran"));
    } catch (ReflectiveOperationException | LinkageError absent) {
      return "absent from this run";
    }
  }

  private static String named(String type, boolean initialise) {
    try {
      Class<?> held = Class.forName(type, initialise, Cases.class.getClassLoader());
      return "loaded " + held.getSimpleName();
    } catch (ReflectiveOperationException | LinkageError absent) {
      return "absent from this run";
    }
  }
}
