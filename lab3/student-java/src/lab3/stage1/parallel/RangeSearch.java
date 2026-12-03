package lab3.stage1.parallel;

import lab3.stage1.search.SearchResult;

@FunctionalInterface
public interface RangeSearch {
    public SearchResult search(int from, int to);
}
