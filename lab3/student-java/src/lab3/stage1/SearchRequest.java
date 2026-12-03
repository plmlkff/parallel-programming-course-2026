package lab3.stage1;

import lab3.stage1.parallel.SearchRunner;
import lab3.stage1.search.RouteSearch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public record SearchRequest(int number, String from, String to, int day) {
    public SearchRun run(RouteSearch index, SearchRunner runner) throws InterruptedException, ExecutionException {
        long start = System.nanoTime();
        var query = index.query(from, to, day);
        var result = runner.run(query.size(), (lo, hi) -> index.search(query, lo, hi));
        var top = result.top();
        return new SearchRun(result.count(), top, System.nanoTime() - start);
    }

    public static List<SearchRequest> readQueries(Path file) throws IOException {
        var requests = new ArrayList<SearchRequest>();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank()) continue;
            String[] fields = line.strip().split("\\s+");
            if (fields.length != 3) throw new IllegalArgumentException("Expected FROM TO DAY: " + line);
            requests.add(new SearchRequest(requests.size() + 1, fields[0], fields[1], Integer.parseInt(fields[2])));
        }
        return requests;
    }
}
