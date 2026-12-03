package lab3.stage1.search;

import lab3.schedule.Schedule;

import java.util.Arrays;

public final class RouteSearch {
    private static final int DAY = 1440;
    private static final int MIN_CONNECTION = 60;
    private static final int MAX_CONNECTION = 360;

    private final Schedule schedule;
    private final long[][] departures;
    private final long[][][] segments;
    private final int[][] minPrice;

    public RouteSearch(Schedule schedule) {
        this.schedule = schedule;
        int n = schedule.nAirports;
        int[] fromCount = new int[n];
        int[][] segmentCount = new int[n][n];
        for (int id = 0; id < schedule.nFlights; id++) {
            int from = schedule.from(id);
            fromCount[from]++;
            segmentCount[from][schedule.to(id)]++;
        }

        departures = new long[n][];
        segments = new long[n][n][];
        minPrice = new int[n][n];
        for (int from = 0; from < n; from++) {
            departures[from] = new long[fromCount[from]];
            Arrays.fill(minPrice[from], Integer.MAX_VALUE);
            for (int to = 0; to < n; to++) {
                segments[from][to] = new long[segmentCount[from][to]];
            }
        }
        for (int id = 0; id < schedule.nFlights; id++) {
            int from = schedule.from(id);
            int to = schedule.to(id);
            long key = ((long) schedule.dep(id) << 32) | id;
            departures[from][--fromCount[from]] = key;
            segments[from][to][--segmentCount[from][to]] = key;
            minPrice[from][to] = Math.min(minPrice[from][to], schedule.price(id));
        }
        for (int from = 0; from < n; from++) {
            Arrays.sort(departures[from]);
            for (long[] segment : segments[from]) Arrays.sort(segment);
        }
    }

    private static int lowerBound(long[] flights, int minute) {
        int index = Arrays.binarySearch(flights, (long) minute << 32);
        return index >= 0 ? index : -index - 1;
    }

    public RouteQuery query(String from, String to, int day) {
        int origin = schedule.airportId(from);
        int destination = schedule.airportId(to);
        if (origin < 0 || destination < 0 || day < 0 || day > 6) {
            throw new IllegalArgumentException("Invalid query: " + from + " " + to + " " + day);
        }
        long[] flights = departures[origin];
        int start = lowerBound(flights, day * DAY);
        int end = origin == destination ? start : lowerBound(flights, (day + 1) * DAY);
        return new RouteQuery(origin, destination, start, end - start);
    }

    public SearchResult search(RouteQuery query, int lo, int hi) {
        var result = new SearchResult();
        for (int i = query.start() + lo; i < query.start() + hi; i++) {
            int first = (int) departures[query.origin()][i];
            int via = schedule.to(first);
            if (via == query.origin()) continue;
            if (via == query.destination()) {
                result.addCount(1);
                result.consider(schedule.price(first), schedule.arr(first) - schedule.dep(first), first, -1, -1);
            } else {
                connections(query, first, via, result);
            }
        }
        return result;
    }

    private void connections(RouteQuery query, int first, int via, SearchResult result) {
        int departure = schedule.dep(first);
        long firstPrice = schedule.price(first);
        int arrival = schedule.arr(first);
        long[] flights = departures[via];
        int lo = lowerBound(flights, arrival + MIN_CONNECTION);
        int hi = lowerBound(flights, arrival + MAX_CONNECTION + 1);
        for (int i = lo; i < hi; i++) {
            int second = (int) flights[i];
            int next = schedule.to(second);
            if (next == query.origin() || next == via) continue;
            long price = firstPrice + schedule.price(second);
            int secondArrival = schedule.arr(second);
            if (next == query.destination()) {
                result.addCount(1);
                result.consider(price, secondArrival - departure, first, second, -1);
                continue;
            }

            long[] lastFlights = segments[next][query.destination()];
            int begin = lowerBound(lastFlights, secondArrival + MIN_CONNECTION);
            int end = lowerBound(lastFlights, secondArrival + MAX_CONNECTION + 1);
            result.addCount(end - begin);
            if (price + minPrice[next][query.destination()] > result.priceLimit()) continue;
            for (int j = begin; j < end; j++) {
                int third = (int) lastFlights[j];
                result.consider(price + schedule.price(third), schedule.arr(third) - departure,
                        first, second, third);
            }
        }
    }
}
