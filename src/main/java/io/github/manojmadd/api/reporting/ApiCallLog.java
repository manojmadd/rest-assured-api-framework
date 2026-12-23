package io.github.manojmadd.api.reporting;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The last few HTTP exchanges made on the current thread. The reporting filter pushes one entry per
 * call; the TestNG listener attaches them to a failed test so the report shows exactly what was
 * sent and received without re-running anything.
 */
public final class ApiCallLog {
  private static final int KEEP = 5;
  private static final ThreadLocal<Deque<Entry>> CALLS = ThreadLocal.withInitial(ArrayDeque::new);

  private ApiCallLog() {}

  /** One request/response pair, already rendered as text. */
  public record Entry(
      String method, String uri, int status, long millis, String request, String response) {
    public String title() {
      return method + " " + uri + " -> " + status + " (" + millis + " ms)";
    }
  }

  public static void push(Entry entry) {
    Deque<Entry> deque = CALLS.get();
    deque.addLast(entry);
    while (deque.size() > KEEP) {
      deque.removeFirst();
    }
  }

  public static List<Entry> recent() {
    return List.copyOf(CALLS.get());
  }

  public static Entry last() {
    return CALLS.get().peekLast();
  }

  public static void clear() {
    CALLS.get().clear();
  }
}
