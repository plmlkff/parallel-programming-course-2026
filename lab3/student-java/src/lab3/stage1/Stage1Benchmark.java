package lab3.stage1;

import lab3.schedule.Schedule;
import lab3.stage1.parallel.SearchRunner;
import lab3.stage1.search.RouteSearch;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public final class Stage1Benchmark {
    private static final int WARMUPS = 3;
    private static final int SAMPLES = 7;

    private Stage1Benchmark() {}

    public static void main(String[] args) throws Exception {
        Path data = Path.of(args.length > 0 ? args[0] : "../data");
        var index = new RouteSearch(Schedule.open(data.resolve("schedule.bin")));
        var all = SearchRequest.readQueries(data.resolve("queries.txt"));
        var selected = List.of(all.get(0), all.get(1), all.get(5), all.get(10));
        int cpus = Runtime.getRuntime().availableProcessors();
        System.out.println("kind,query,mode,threads,threshold,worker,ms");

        measure(index, selected, "seq", 1);
        for (int n = 1; n < cpus; n *= 2) measureBoth(index, selected, n);
        measureBoth(index, selected, cpus);
        measureBoth(index, selected, 2 * cpus);

        var first = selected.getFirst();
        int size = index.query(first.from(), first.to(), first.day()).size();
        long bestTime = Long.MAX_VALUE;
        int bestThreshold = 1;
        for (int threshold = 1; ; threshold *= 2) {
            try (var runner = new SearchRunner("forkjoin", cpus, threshold)) {
                long time = median(index, first, runner);
                row("threshold", first, "forkjoin", cpus, threshold, 0, time);
                if (time < bestTime) {
                    bestTime = time;
                    bestThreshold = threshold;
                }
            }
            if (threshold >= size && threshold >= 16) break;
        }
        for (String mode : List.of("static", "forkjoin")) {
            try (var runner = new SearchRunner(mode, cpus, SearchRunner.DEFAULT_THRESHOLD)) {
                for (var request : selected.subList(0, 3)) {
                    profile(index, request, runner, mode, cpus, SearchRunner.DEFAULT_THRESHOLD);
                }
            }
        }
        if (bestThreshold != SearchRunner.DEFAULT_THRESHOLD) {
            try (var runner = new SearchRunner("forkjoin", cpus, bestThreshold)) {
                profile(index, first, runner, "forkjoin", cpus, bestThreshold);
            }
        }
    }

    private static void measureBoth(RouteSearch index, List<SearchRequest> requests, int threads) throws Exception {
        for (String mode : List.of("static", "forkjoin")) {
            measure(index, requests, mode, threads);
        }
    }

    private static void measure(RouteSearch index, List<SearchRequest> requests, String mode, int threads)
            throws Exception {
        int threshold = SearchRunner.DEFAULT_THRESHOLD;
        try (var runner = new SearchRunner(mode, threads, threshold)) {
            for (var request : requests) {
                row("time", request, mode, threads, threshold, 0, median(index, request, runner));
            }
        }
    }

    private static long median(RouteSearch index, SearchRequest request, SearchRunner runner) throws Exception {
        for (int i = 0; i < WARMUPS; i++) request.run(index, runner);
        long[] samples = new long[SAMPLES];
        for (int i = 0; i < samples.length; i++) samples[i] = request.run(index, runner).nanos();
        Arrays.sort(samples);
        return samples[SAMPLES / 2];
    }

    private static void profile(RouteSearch index, SearchRequest request, SearchRunner runner,
                                String mode, int cpus, int threshold) throws Exception {
        for (int i = 0; i < WARMUPS; i++) request.run(index, runner);
        var query = index.query(request.from(), request.to(), request.day());
        var activeNanos = new ConcurrentHashMap<Long, Long>();
        runner.run(query.size(), (from, to) -> {
            long start = System.nanoTime();
            var result = index.search(query, from, to);
            activeNanos.merge(Thread.currentThread().threadId(), System.nanoTime() - start, Long::sum);
            return result;
        });
        var ids = activeNanos.keySet().stream().sorted().toList();
        for (int i = 0; i < cpus; i++) {
            long nanos = i < ids.size() ? activeNanos.get(ids.get(i)) : 0;
            row("work", request, mode, cpus, threshold, i + 1, nanos);
        }
    }

    private static void row(String kind, SearchRequest request, String mode, int threads, int threshold,
                            int worker, long nanos) {
        System.out.printf(Locale.ROOT, "%s,%d,%s,%d,%d,%d,%.6f%n", kind, request.number(), mode, threads,
                mode.equals("forkjoin") ? threshold : 0, worker, nanos / 1e6);
    }
}
