package lab3.stage1.search;

import java.util.List;
import java.util.PriorityQueue;

public final class SearchResult {
    private static final int TOP = 10;
    private final PriorityQueue<Route> best = new PriorityQueue<>(TOP, Route.ORDER.reversed());
    private long count;

    public void addCount(int amount) {
        count += amount;
    }

    public long count() {
        return count;
    }

    public List<Route> top() {
        return best.stream().sorted(Route.ORDER).toList();
    }

    public void merge(SearchResult other) {
        count += other.count;
        other.best.forEach(this::offer);
    }

    public long priceLimit() {
        return best.size() < TOP ? Long.MAX_VALUE : best.element().price();
    }

    public void consider(long price, int duration, int first, int second, int third) {
        if (price <= priceLimit()) offer(new Route(price, duration, first, second, third));
    }

    private void offer(Route route) {
        if (best.size() == TOP) {
            if (Route.ORDER.compare(route, best.element()) >= 0) return;
            best.remove();
        }
        best.add(route);
    }
}
