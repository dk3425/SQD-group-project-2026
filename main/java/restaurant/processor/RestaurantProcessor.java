package restaurant.processor;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;

import java.util.*;


public class RestaurantProcessor {

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // System.out.println(z.neighborhood);
            if (sameText(z.neighborhood, neighborhood)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();//findInspection(r.restaurant);
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static boolean sameText(String a, String b) {
        // Part 1.1 bug fixes
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }

    //Part 1.2 getRestaurantInfo method
    public Optional<RestaurantSummary> getRestaurantInfo(String name) {
        requireNonBlank(name, "Restaurant name");

        for (Rating r: ratings){
            if (sameText(r.restaurant, name)){
                return Optional.of(buildSummary(r));
            }
        }
        return Optional.empty();

    }

    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        // pre-checks neighborhood + sorts summaries by name.
        List<RestaurantSummary> local = getRestaurantsInNeighborhood(neighborhood);
        List<RestaurantSummary> matches = new ArrayList<>();

        for (RestaurantSummary place : local) {
            if (sameText(place.cuisine, cuisine)) {
                matches.add(place);
            }
        }
        return matches;
    }

    public Map<String, List<RestaurantSummary>> getBestByCuisineInNeighborhood(String neighborhood) {
        List<RestaurantSummary> local = getRestaurantsInNeighborhood(neighborhood);

        // ex: "Italian" and "ITALIAN" in one list; cuisines printed alphabet order.
        Map<String, List<RestaurantSummary>> best = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary place : local) {
            if (place.cuisine == null || place.cuisine.isBlank() || place.rating == null) {
                continue;
            }

            double score;
            try {
                score = Double.parseDouble(place.rating);
            } catch (NumberFormatException e) {
                // if rows from reader have text where score should be
                continue;
            }
            if (!Double.isFinite(score)) {
                continue;
            }

            String cuisine = place.cuisine.trim();
            List<RestaurantSummary> winners = best.get(cuisine);

            if (winners == null) {
                winners = new ArrayList<>();
                best.put(cuisine, winners);
            } else {
                // everyone on list has same score, check the first.
                double bestScore = Double.parseDouble(winners.get(0).rating);
                if (score < bestScore) {
                    continue;
                }
                if (score > bestScore) {
                    winners.clear();
                }
            }

            // new high --> start over. tie adds another
            winners.add(place);
        }

        if (!local.isEmpty() && best.isEmpty()) {
            throw new IllegalStateException("Restaurants found but none have usable cuisine & rating.");
        }
        return best;
    }

    // Feature 3: Neighborhood Report
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        // throws IllegalArgumentException for null/blank; matching ignores case and whitespace.
        List<RestaurantSummary> local = getRestaurantsInNeighborhood(neighborhood);
        if (local.isEmpty()) {
            return Optional.empty();
        }

        // collect each column so one average() method can handle all three.
        List<String> reviewRatings = new ArrayList<>();
        List<String> inspectionScores = new ArrayList<>();
        List<String> priceLevels = new ArrayList<>();
        for (RestaurantSummary place : local) {
            reviewRatings.add(place.rating);
            inspectionScores.add(place.inspectionScore);
            priceLevels.add(place.priceLevel);
        }

        return Optional.of(new NeighborhoodReport(
                local.size(),
                average(reviewRatings),
                average(inspectionScores),
                average(priceLevels),
                mostCommonCuisines(local)));
    }

    /** Averages the values that are numbers; skips missing or non-numeric ones (e.g. "N/A"). */
    private static Optional<Double> average(List<String> values) {
        double total = 0;
        int count = 0;

        for (String value : values) {
            if (value == null) {
                continue;
            }

            double number;
            try {
                number = Double.parseDouble(value.trim());
            } catch (NumberFormatException e) {
                // e.g. "N/A" when a restaurant has no inspection
                continue;
            }
            if (!Double.isFinite(number)) {
                continue;
            }

            total += number;
            count++;
        }

        // to prevent dividing by 0
        if (count == 0) {
            return Optional.empty();
        }
        return Optional.of(total / count);
    }

    /** Returns every cuisine tied for the highest count, alphabetically; "Italian" and "ITALIAN" count as one. */
    private static List<String> mostCommonCuisines(List<RestaurantSummary> places) {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary place : places) {
            if (place.cuisine == null || place.cuisine.isBlank()) {
                continue;
            }

            String cuisine = place.cuisine.trim();
            Integer soFar = counts.get(cuisine);
            if (soFar == null) {
                counts.put(cuisine, 1);
            } else {
                counts.put(cuisine, soFar + 1);
            }
        }

        // keySet() is alphabetical, so the winners list comes out alphabetical too.
        int highest = 0;
        List<String> winners = new ArrayList<>();
        for (String cuisine : counts.keySet()) {
            int count = counts.get(cuisine);
            if (count > highest) {
                // new high --> start over
                highest = count;
                winners.clear();
                winners.add(cuisine);
            } else if (count == highest) {
                // tie --> add another
                winners.add(cuisine);
            }
        }
        return winners;
    }

    // Feature 4: Restaurants by Price Level
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maxPriceLevel) {
        if (maxPriceLevel < 1 || maxPriceLevel > 4) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }
        // throws IllegalArgumentException for null/blank; already sorted by name.
        List<RestaurantSummary> local = getRestaurantsInNeighborhood(neighborhood);

        // highest level first; local is alphabetical, so each level stays alphabetical.
        List<RestaurantSummary> matches = new ArrayList<>();
        for (int level = maxPriceLevel; level >= 1; level--) {
            for (RestaurantSummary place : local) {
                if (parsePriceLevel(place.priceLevel) == level) {
                    matches.add(place);
                }
            }
        }
        return matches;
    }

    /** Returns the price level as a whole number, or 0 if it is missing or not a number. */
    private static int parsePriceLevel(String text) {
        if (text == null) {
            return 0;
        }
        try {
            // unlike Double.parseDouble, Integer.parseInt does not ignore spaces
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    //Phase 2 Part 2.1: Feature 5: Top N Restaurants by Inspection Grade and Rating
    public List<RestaurantSummary> getTopNRestaurants(
            String neighborhood, float minRating, String minGrade, int n
    ){
        //check args are valid
        requireNonBlank(neighborhood, "Neighborhood");

        if (!Float.isFinite(minRating) || minRating < 0 || minRating > 5) {
            throw new IllegalArgumentException("Rating must be between 0 and 5.");
        }

        requireNonBlank(minGrade, "Inspection grade");
        minGrade = minGrade.trim().toUpperCase(Locale.ROOT);

        if (!minGrade.equals("A") && !minGrade.equals("B") && !minGrade.equals("C")) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }

        if (n <= 0) {
            throw new IllegalArgumentException("Number of restaurants must be positive.");
        }

        //retrieve and review restaurants
        List<RestaurantSummary> local = getRestaurantsInNeighborhood(neighborhood);
        List<RestaurantSummary> matches = new ArrayList<>();
        for (RestaurantSummary place : local) {
            //check rating requirements
            if (place.rating == null) {
                continue;
            }

            float rating;
            try {
                rating = Float.parseFloat(place.rating);
            } catch (NumberFormatException e) {
                continue;
            }

            if (!Float.isFinite(rating) || rating < minRating || rating > 5) {
                continue;
            }

            //check grade requirements
            String grade = place.inspectionGrade.trim().toUpperCase(Locale.ROOT);

            if (!grade.equals("A") && !grade.equals("B") && !grade.equals("C")) {
                continue;
            }

            if (grade.compareTo(minGrade) > 0) {
                continue;
            }

            //add restaurant (meets requirements)
            matches.add(place);

            if (matches.size() == n) {
                break;
            }


        }
        return matches;
    }

    //Phase 2 Part 2.1: Feature 6: Restaurants by Cuisine
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine){
        requireNonBlank(cuisine, "Cuisine");

        //Zip code and neighborhood
        Map<String, String> neighborhoods = new HashMap<>();

        for (ZipCode z : zipCodes) {
            if (z.zip != null && !z.zip.isBlank()
                    && z.neighborhood != null && !z.neighborhood.isBlank()) {
                neighborhoods.put(z.zip.trim(), z.neighborhood.trim());
            }
        }

        //find results
        Map<String, List<RestaurantSummary>> matches =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Rating r : ratings) {
            if (!sameText(r.cuisine, cuisine)) {
                continue;
            }

            String neighborhood = neighborhoods.get(
                    r.zip == null ? "" : r.zip.trim());

            if (neighborhood == null) {
                neighborhood = "Unknown neighborhood";
            }

            if (!matches.containsKey(neighborhood)) {
                matches.put(neighborhood, new ArrayList<>());
            }

            matches.get(neighborhood).add(buildSummary(r));
        }

        //sort restaurants within each neighborhood
        for (List<RestaurantSummary> places : matches.values()) {
            places.sort((a, b) ->
                    a.restaurant.compareToIgnoreCase(b.restaurant));
        }



        return matches;
    }


}
