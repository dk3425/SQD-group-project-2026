import java.util.List;
import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class NeighborhoodTestData {
    static RestaurantProcessor example() {
        return withRatings(
                new Rating("Ziti", "10002", "ITALIAN", "4.80", "2"),
                new Rating("Alba", "10001", "Italian", "4.1", "2"),
                new Rating("Miso", "10001", "Japanese", "3.9", "2"),
                new Rating("Basil", "10001", "italian", "4.8", "2"),
                new Rating("Dino", "10001", "Italian", "4.0", "2"),
                new Rating("Away", "10003", "Italian", "5.0", "2"));
    }

    static RestaurantProcessor withRatings(Rating... rows) {
        return withData(List.of(rows),
                List.of(new Inspection("Basil", "Manhattan", "Oak St", "10001",
                        "", "", "8", "A", "")));
    }

    // Same zip codes as withRatings, but the caller also chooses the inspections.
    static RestaurantProcessor withData(List<Rating> ratingRows, List<Inspection> inspectionRows) {
        // giving processor data w/out file
        RatingReader ratings = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratingRows;
            }
        };

        InspectionReader inspections = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return inspectionRows;
            }
        };

        ZipCodeReader zips = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return List.of(new ZipCode("Manhattan", "Downtown", "10001"),
                        new ZipCode("Manhattan", "Downtown", "10002"),
                        new ZipCode("Manhattan", "Uptown", "10003"));
            }
        };

        return new RestaurantProcessor(ratings, inspections, zips);
    }
}