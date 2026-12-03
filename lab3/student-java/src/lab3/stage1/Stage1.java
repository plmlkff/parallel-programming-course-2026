package lab3.stage1;

import lab3.schedule.Schedule;
import lab3.stage1.parallel.SearchRunner;
import lab3.stage1.search.RouteSearch;

import java.nio.file.Path;
import java.util.Locale;

public final class Stage1 {
    private Stage1() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 4) {
            throw new IllegalArgumentException("Usage: Stage1 [seq|static|forkjoin [threads [threshold [data-dir]]]]");
        }
        String mode = args.length > 0 ? args[0] : "seq";
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : Runtime.getRuntime().availableProcessors();
        int threshold = args.length > 2 ? Integer.parseInt(args[2]) : SearchRunner.DEFAULT_THRESHOLD;
        Path data = Path.of(args.length > 3 ? args[3] : "../data");

        try (var runner = new SearchRunner(mode, threads, threshold)) {
            var index = new RouteSearch(Schedule.open(data.resolve("schedule.bin")));
            for (var request : SearchRequest.readQueries(data.resolve("queries.txt"))) {
                var run = request.run(index, runner);
                System.out.printf(Locale.ROOT, "Q%d %s %s %d count=%d ms=%.3f%n", request.number(),
                        request.from(), request.to(), request.day(), run.count(), run.nanos() / 1e6);
                for (var route : run.top()) System.out.println("  " + route);
            }
        }
    }
}
