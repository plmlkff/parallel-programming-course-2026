package lab3.stage1.search;

import java.util.Comparator;

public record Route(long price, int duration, int first, int second, int third) {
    public static final Comparator<Route> ORDER = Comparator.comparingLong(Route::price)
            .thenComparingInt(Route::duration).thenComparingInt(Route::first)
            .thenComparingInt(Route::second).thenComparingInt(Route::third);

    @Override
    public String toString() {
        return price + " " + duration + " " + first
                + (second < 0 ? "" : "-" + second) + (third < 0 ? "" : "-" + third);
    }
}
