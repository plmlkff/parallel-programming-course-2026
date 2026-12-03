package lab3.stage1.parallel;

import lab3.stage1.search.SearchResult;

import java.util.concurrent.RecursiveTask;

public final class ForkJoinSearchTask extends RecursiveTask<SearchResult> {
    private final RangeSearch search;
    private final int from, to, threshold;

    public ForkJoinSearchTask(RangeSearch search, int from, int to, int threshold) {
        this.search = search;
        this.from = from;
        this.to = to;
        this.threshold = threshold;
    }

    @Override
    public SearchResult compute() {
        if (to - from <= threshold) return search.search(from, to);
        int mid = from + (to - from) / 2;
        var left = new ForkJoinSearchTask(search, from, mid, threshold);
        left.fork();
        var right = new ForkJoinSearchTask(search, mid, to, threshold).compute();
        right.merge(left.join());
        return right;
    }
}
