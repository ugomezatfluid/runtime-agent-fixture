package fixture;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Exercises the cases and then serves: {@code /} repeats what the start did, {@code /lazy} runs
 * the late case, {@code /exit} leaves in order. {@code --once} leaves right after the start.
 */
public final class Main {
  private Main() {}

  public static void main(String[] args) throws IOException {
    String did = table(Cases.atStart());
    System.out.println(did);
    if (Arrays.asList(args).contains("--once")) {
      return;
    }
    int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    HttpServer server = HttpServer.create(new InetSocketAddress(System.getenv().getOrDefault("BIND", "127.0.0.1"), port), 0);
    server.createContext("/", exchange -> answer(exchange, () -> did));
    server.createContext("/lazy", exchange -> answer(exchange, Cases::lazy));
    server.createContext(
        "/exit",
        exchange -> {
          answer(exchange, () -> "leaving");
          new Thread(() -> System.exit(0)).start();
        });
    server.start();
    System.out.println("serving on http://127.0.0.1:" + port + " (/, /lazy, /exit)");
  }

  private static String table(Map<String, String> did) {
    return did.entrySet().stream()
        .map(row -> row.getKey() + ": " + row.getValue())
        .collect(Collectors.joining("\n"));
  }

  private static void answer(HttpExchange exchange, Supplier<String> said) throws IOException {
    byte[] body = (said.get() + "\n").getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
    exchange.sendResponseHeaders(200, body.length);
    try (exchange) {
      exchange.getResponseBody().write(body);
    }
  }
}
