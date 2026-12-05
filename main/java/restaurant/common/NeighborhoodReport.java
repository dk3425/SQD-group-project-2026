package restaurant.common;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Feature 3: summary statistics for the restaurants in one neighborhood. */
public class NeighborhoodReport {
    public final int restaurantCount;
    // An average is empty when no restaurant had a usable value for it.
    public final Optional<Double> averageRating;
    public final Optional<Double> averageInspectionScore;
    public final Optional<Double> averagePriceLevel;
    // More than one entry means a tie; empty when no restaurant had a cuisine.
    public final List<String> mostCommonCuisines;

    public NeighborhoodReport(int restaurantCount,
                              Optional<Double> averageRating,
                              Optional<Double> averageInspectionScore,
                              Optional<Double> averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        // unmodifiable so callers can't change the report.
        this.mostCommonCuisines = Collections.unmodifiableList(mostCommonCuisines);
    }

    @Override
    public String toString() {
        String cuisines = "";
        for (String cuisine : mostCommonCuisines) {
            if (!cuisines.isEmpty()) {
                cuisines += ", ";
            }
            cuisines += cuisine;
        }
        if (cuisines.isEmpty()) {
            cuisines = "N/A";
        }

        return "Number of restaurants: " + restaurantCount
                + "\nAverage review rating: " + format(averageRating)
                + "\nAverage inspection score: " + format(averageInspectionScore)
                + "\nAverage price level: " + format(averagePriceLevel)
                + "\nMost common cuisine(s): " + cuisines;
    }

    /** Rounds to 2 decimal places for display, or "N/A" if there was nothing to average. */
    private static String format(Optional<Double> average) {
        if (!average.isPresent()) {
            return "N/A";
        }
        double rounded = Math.round(average.get() * 100) / 100.0;
        return "" + rounded;
    }
}
