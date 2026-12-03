package lab3.stage1;

import lab3.stage1.search.Route;

import java.util.List;

public record SearchRun(long count, List<Route> top, long nanos) {}
