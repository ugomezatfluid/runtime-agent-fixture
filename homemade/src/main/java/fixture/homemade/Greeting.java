package fixture.homemade;

public final class Greeting {
  private Greeting() {}

  public static String text() {
    return "hello from a jar no registry knows";
  }
}
