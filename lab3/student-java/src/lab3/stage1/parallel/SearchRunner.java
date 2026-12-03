package lab3.stage1.parallel;

import lab3.stage1.search.SearchResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;

public final class SearchRunner implements AutoCloseable {
    public static final int DEFAULT_THRESHOLD = 4;
    private final int threads;
    private final int threshold;
    private final ExecutorService pool;

    public SearchRunner(String mode, int threads, int threshold) {
        if (threads < 1 || threshold < 1) {
            throw new IllegalArgumentException("threads and threshold must be positive");
        }
        this.threads = threads;
        this.threshold = threshold;
        pool = switch (mode) {
            case "seq" -> null;
            case "static" -> Executors.newFixedThreadPool(threads);
            case "forkjoin" -> new ForkJoinPool(threads);
            default -> throw new IllegalArgumentException("Unknown mode: " + mode);
        };
    }

    public SearchResult run(int size, RangeSearch search) throws InterruptedException, ExecutionException {
        if (size == 0 || pool == null) return search.search(0, size);
        if (pool instanceof ForkJoinPool forkJoin) {
            return forkJoin.invoke(new ForkJoinSearchTask(search, 0, size, threshold));
        }

        int parts = Math.min(threads, size);
        List<Callable<SearchResult>> tasks = new ArrayList<>(parts);
        for (int i = 0; i < parts; i++) {
            int from = (int) ((long) i * size / parts);
            int to = (int) ((i + 1L) * size / parts);
            tasks.add(() -> search.search(from, to));
        }
        var result = new SearchResult();
        for (var future : pool.invokeAll(tasks)) result.merge(future.get());
        return result;
    }

    @Override
    public void close() {
        if (pool != null) pool.close();
    }
}
