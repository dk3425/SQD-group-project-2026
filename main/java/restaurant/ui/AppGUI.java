package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Graphical interface for the restaurant app (Phase 2, Part 2.3).
 *
 * This one class is the whole GUI. It belongs to the user-interface tier, next to the
 * console UI, and like the console UI it only calls public methods of RestaurantProcessor.
 *
 * The sidebar lists the three original features and the six new ones. Each feature has one
 * screen: a title, a form with a button, and a results area underneath.
 *
 * Run AppGUI.main from the folder that holds the three .csv files.
 */
public class AppGUI {

    // ------------------------------------------------------------------
    // Look: white surfaces, navy text and one accent color, the blue of
    // the "A" grade card that New York restaurants post in their windows.
    // ------------------------------------------------------------------
    private static final Color PAPER = new Color(0xFFFFFF);
    private static final Color SIDEBAR = new Color(0xF1F3F6);
    private static final Color HOVER = new Color(0xE3E7ED);
    private static final Color INK = new Color(0x1B2A41);
    private static final Color MUTED = new Color(0x5A6779);
    private static final Color RULE = new Color(0xD8DDE4);
    private static final Color FIELD_LINE = new Color(0x97A2AF);
    private static final Color BLUE = new Color(0x1A5FB4);      // grade A, and the accent
    private static final Color BLUE_DARK = new Color(0x154C91);
    private static final Color GREEN = new Color(0x23803A);     // grade B
    private static final Color ORANGE = new Color(0xB85C00);    // grade C
    private static final Color GRAY = new Color(0x6B7684);      // any other grade
    private static final Color RED = new Color(0xB3261E);       // input errors only
    private static final Color BAND = new Color(0xEEF2F7);      // group heading rows in tables
    private static final Color SELECTED_ROW = new Color(0xE4EDF9);

    // Three New York touches: subway-line bullets in the sidebar and taxi-yellow rating stars.
    private static final Color SUBWAY_RED = new Color(0xEE352E);     // the 1, 2 and 3 trains
    private static final Color SUBWAY_GREEN = new Color(0x00933C);   // the 4, 5 and 6 trains
    private static final Color TAXI_YELLOW = new Color(0xF7B500);
    private static final Color STAR_EMPTY = new Color(0xD5DAE1);
    private static final Color DOLLAR_FADED = new Color(0xC3CAD3);

    private static final String FAMILY = fontFamily();
    private static final Font TITLE = new Font(FAMILY, Font.BOLD, 24);
    private static final Font HEADING = new Font(FAMILY, Font.BOLD, 18);
    private static final Font BODY = new Font(FAMILY, Font.PLAIN, 14);
    private static final Font BODY_BOLD = new Font(FAMILY, Font.BOLD, 14);
    private static final Font CELL = new Font(FAMILY, Font.PLAIN, 13);
    private static final Font CELL_BOLD = new Font(FAMILY, Font.BOLD, 13);
    private static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    private static final Font SMALL_BOLD = new Font(FAMILY, Font.BOLD, 12);

    private static final int PAD = 32;            // left and right padding of every screen
    private static final int WIDE_FIELD = 190;    // names, neighborhoods, cuisines
    private static final int NARROW_FIELD = 128;  // numbers and grades

    // The exact messages the project description asks for.
    private static final String NO_DATA = "No data found";
    private static final String NO_RESTAURANTS = "No restaurants found";
    private static final String INVALID = "Invalid selection";

    // Table columns, in the same order as RestaurantSummary.toString().
    private static final String[] COLUMNS =
            {"Restaurant", "Street", "Zip", "Cuisine", "Rating", "Price level", "Grade", "Score"};
    private static final int[] COLUMN_WIDTHS = {240, 170, 62, 150, 122, 86, 60, 58};
    // Narrowest each column may get; the three text columns (0 = no limit) give up space first.
    private static final int[] COLUMN_MIN_WIDTHS = {0, 0, 62, 0, 118, 84, 56, 54};
    private static final int RATING_COLUMN = 4;
    private static final int PRICE_COLUMN = 5;
    private static final int GRADE_COLUMN = 6;
    private static final int SCORE_COLUMN = 7;

    // Length of each part of the grade-card "stamp" animation, in milliseconds.
    private static final int STAMP_DROP = 200;
    private static final int STAMP_SETTLE = 140;
    private static final int STAMP_SHAKE = 360;

    private final RestaurantProcessor processor;
    private final JFrame frame = new JFrame("NYC Restaurants");
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = new JPanel();
    private final List<JButton> navButtons = new ArrayList<>();
    private JButton selectedNav;
    private JTextField firstInvalid;   // first field that failed validation in the current search
    private final Map<String, Icon> cellIcons = new HashMap<>();   // star bars and dollar signs, each drawn once
    private Runnable finishStamp;      // ends the stamp animation; null when none is playing

    // ------------------------------------------------------------------
    // Startup
    // ------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            applyTheme();

            // Same wiring as Main: read the three files once and hand them to the processor.
            RestaurantProcessor processor;
            try {
                processor = new RestaurantProcessor(
                        new RatingReader("ratings.csv"),
                        new InspectionReader("inspections.csv"),
                        new ZipCodeReader("nyc-zip-codes.csv"));
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "The restaurant data could not be loaded.\n\n" + e.getMessage()
                                + "\n\nStart the app from the folder that holds ratings.csv,"
                                + " inspections.csv and nyc-zip-codes.csv.",
                        "NYC Restaurants", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }

            new AppGUI(processor).open();
        });
    }

    public AppGUI(RestaurantProcessor processor) {
        this.processor = processor;

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR);
        sidebar.setBorder(new CompoundBorder(new MatteBorder(0, 0, 0, 1, RULE), new EmptyBorder(26, 0, 20, 0)));
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.add(appName());

        sidebar.add(groupLabel("Original features"));
        inspectionScreen();
        restaurantInfoScreen();
        neighborhoodScreen();

        sidebar.add(groupLabel("New features"));
        neighborhoodAndCuisineScreen();
        bestByCuisineScreen();
        neighborhoodReportScreen();
        priceLevelScreen();
        topNScreen();
        byCuisineScreen();

        content.setBackground(PAPER);
        frame.getContentPane().add(sidebar, BorderLayout.WEST);
        frame.getContentPane().add(content, BorderLayout.CENTER);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 780);
        frame.setMinimumSize(new Dimension(1080, 640));
        frame.setLocationRelativeTo(null);

        // Redraw a field or button whenever keyboard focus enters or leaves it, so the focus is always visible.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner", event -> {
            restyle(event.getOldValue());
            restyle(event.getNewValue());
        });
    }

    private void open() {
        frame.setVisible(true);
        select(navButtons.get(0));
    }

    /** Nimbus draws the same on every operating system; these settings recolor it to match the palette above. */
    private static void applyTheme() {
        UIManager.put("control", PAPER);
        UIManager.put("nimbusLightBackground", PAPER);
        UIManager.put("text", INK);
        UIManager.put("nimbusFocus", BLUE);
        UIManager.put("nimbusSelectionBackground", BLUE);
        UIManager.put("info", PAPER);
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // Keep the default look. Every color and font is also set on the components themselves.
        }
        // Nimbus reads its component settings from the look-and-feel's own table, so they are changed there.
        UIDefaults nimbus = UIManager.getLookAndFeelDefaults();
        nimbus.put("defaultFont", BODY);
        nimbus.put("ToolTip.font", SMALL);

        // Slim, flat scroll bars with no arrow buttons.
        Painter<JComponent> track = (g, c, width, height) -> {
            g.setColor(PAPER);
            g.fillRect(0, 0, width, height);
        };
        Painter<JComponent> nothing = (g, c, width, height) -> { };
        nimbus.put("ScrollBar:ScrollBarTrack[Enabled].backgroundPainter", track);
        nimbus.put("ScrollBar:ScrollBarTrack[Disabled].backgroundPainter", track);
        nimbus.put("ScrollBar:ScrollBarThumb[Enabled].backgroundPainter", thumbPainter(new Color(0xC3CAD3)));
        nimbus.put("ScrollBar:ScrollBarThumb[MouseOver].backgroundPainter", thumbPainter(FIELD_LINE));
        nimbus.put("ScrollBar:ScrollBarThumb[Pressed].backgroundPainter", thumbPainter(GRAY));
        for (String state : new String[] {"Enabled", "Disabled", "MouseOver", "Pressed"}) {
            nimbus.put("ScrollBar:\"ScrollBar.button\"[" + state + "].foregroundPainter", nothing);
        }
        nimbus.put("ScrollBar:\"ScrollBar.button\".size", 0);
        nimbus.put("ScrollBar.incrementButtonGap", 0);
        nimbus.put("ScrollBar.decrementButtonGap", 0);
        nimbus.put("ScrollBar.thumbHeight", 12);
    }

    private static Painter<JComponent> thumbPainter(Color color) {
        return (g, c, width, height) -> {
            g.setColor(color);
            g.fillRect(2, 3, width - 4, height - 6);
        };
    }

    /** Helvetica Neue matches the lettering on the real grade cards; Arial is the closest font on Windows. */
    private static String fontFamily() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String family : new String[] {"Helvetica Neue", "Arial"}) {
            if (installed.contains(family)) {
                return family;
            }
        }
        return Font.SANS_SERIF;
    }

    // ------------------------------------------------------------------
    // Sidebar and screen switching
    // ------------------------------------------------------------------

    private JComponent appName() {
        JLabel mark = gradeTile(26);
        showGrade(mark, "A", 2, new Font(FAMILY, Font.BOLD, 15));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setBackground(SIDEBAR);
        row.setBorder(new EmptyBorder(0, 20, 8, 0));
        row.add(mark);
        row.add(Box.createHorizontalStrut(10));
        row.add(text("NYC Restaurants", HEADING, INK));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private JComponent groupLabel(String name) {
        JLabel label = text(name, SMALL_BOLD, MUTED);
        label.setBorder(new EmptyBorder(22, 20, 8, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    /**
     * Adds one feature to the window: its sidebar entry and its screen.
     * number is the feature's number in the project description, or null for an original feature.
     */
    private void addScreen(String key, String number, String sidebarTitle, String title, String description,
                           JPanel form, JPanel results, JTextField firstField) {
        JLabel titleLabel = text(title, TITLE, INK);
        titleLabel.setBorder(new EmptyBorder(0, 0, 6, 0));
        JLabel descriptionLabel = text(description, BODY, MUTED);
        descriptionLabel.setBorder(new EmptyBorder(0, 0, 24, 0));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(PAPER);
        header.setBorder(new EmptyBorder(30, PAD, 6, PAD));
        header.add(titleLabel);
        header.add(descriptionLabel);
        header.add(form);

        results.setName(key + ".results");

        JPanel screen = new JPanel(new BorderLayout());
        screen.add(header, BorderLayout.NORTH);
        screen.add(results, BorderLayout.CENTER);
        content.add(screen, key);

        // The sidebar entry. A new feature shows its number as a subway-style bullet; the title may run to two lines.
        JButton nav = new JButton("<html>" + sidebarTitle + "</html>");
        if (number != null) {
            nav.setIcon(subwayBullet(number));
            nav.setIconTextGap(10);
            nav.setVerticalTextPosition(SwingConstants.TOP);   // keeps the bullet beside the first line
        }
        nav.setName("nav." + key);
        nav.putClientProperty("kind", "nav");
        nav.putClientProperty("screen", key);
        nav.putClientProperty("firstField", firstField);
        nav.setHorizontalAlignment(SwingConstants.LEFT);
        nav.setContentAreaFilled(false);   // no standard button look, only our own flat background
        nav.setOpaque(true);               // must come second: the line above switches opaque off
        nav.setFocusPainted(false);
        nav.setRolloverEnabled(true);
        nav.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nav.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.addActionListener(event -> select(nav));
        nav.getModel().addChangeListener(event -> styleNav(nav));   // hover
        styleNav(nav);
        nav.setMaximumSize(new Dimension(Integer.MAX_VALUE, nav.getPreferredSize().height));
        navButtons.add(nav);
        sidebar.add(nav);
    }

    private void select(JButton nav) {
        cancelStamp();
        selectedNav = nav;
        cards.show(content, (String) nav.getClientProperty("screen"));
        for (JButton button : navButtons) {
            styleNav(button);
        }
        ((JTextField) nav.getClientProperty("firstField")).requestFocusInWindow();
    }

    // ------------------------------------------------------------------
    // The nine screens. Each one mirrors a do... method in the console UI
    // and calls the same RestaurantProcessor method.
    // ------------------------------------------------------------------

    private void inspectionScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a restaurant name to see its inspection.");
        JTextField name = addField(form, "inspection.name", "Restaurant name", "e.g. Shake Shack", WIDE_FIELD + 60);

        addButton(form, "inspection.run", "Show inspection", results, () -> {
            String restaurant = name.getText().trim();
            if (restaurant.isEmpty()) {
                showMessage(results, NO_DATA, "Enter a restaurant name.");
                return;
            }

            Optional<Inspection> found = processor.getInspectionForRestaurant(restaurant);
            if (!found.isPresent()) {
                showMessage(results, NO_DATA, "No inspection matches " + quoted(restaurant) + ". Check the spelling.");
                return;
            }

            Inspection inspection = found.get();
            showDetail(results, inspection.grade, inspection.restaurant,
                    inspection.street + ", " + inspection.borough + " " + inspection.zip,
                    new String[][] {
                            {"Score", inspection.score},
                            {"Grade date", inspection.gradeDate},
                            {"Critical flag", inspection.flag},
                            {"Violation", inspection.violation}});
        });

        addScreen("inspection", null, "Inspection for restaurant", "Inspection for restaurant",
                "The health inspection on file for a restaurant, with its grade and violation.",
                form, results, name);
    }

    private void restaurantInfoScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a restaurant name to see its details.");
        JTextField name = addField(form, "info.name", "Restaurant name", "e.g. Shake Shack", WIDE_FIELD + 60);

        addButton(form, "info.run", "Show restaurant", results, () -> {
            String restaurant = name.getText().trim();
            if (restaurant.isEmpty()) {
                showMessage(results, NO_DATA, "Enter a restaurant name.");
                return;
            }

            Optional<RestaurantSummary> found = processor.getRestaurantInfo(restaurant);
            if (!found.isPresent()) {
                showMessage(results, NO_DATA, "No restaurant matches " + quoted(restaurant) + ". Check the spelling.");
                return;
            }

            RestaurantSummary summary = found.get();
            showDetail(results, summary.inspectionGrade, summary.restaurant,
                    summary.street + ", " + summary.zip,
                    new String[][] {
                            {"Cuisine", summary.cuisine},
                            {"Review rating", summary.rating},
                            {"Price level", summary.priceLevel},
                            {"Inspection score", summary.inspectionScore}});
        });

        addScreen("info", null, "Restaurant info", "Restaurant info",
                "A restaurant's cuisine, review rating, price level and inspection result.",
                form, results, name);
    }

    private void neighborhoodScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood to list its restaurants.");
        JTextField neighborhoodField = addNeighborhoodField(form, "neighborhood.name");

        addButton(form, "neighborhood.run", "Show restaurants", results, () -> {
            String neighborhood = neighborhoodField.getText().trim();
            if (neighborhood.isEmpty()) {
                showMessage(results, NO_DATA, "Enter a neighborhood name.");
                return;
            }

            List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(neighborhood);
            if (list.isEmpty()) {
                showMessage(results, NO_DATA, "No restaurants are listed for " + quoted(neighborhood) + ".");
            } else {
                showTable(results, count(list.size(), "restaurant"), tableOf(list));
            }
        });

        addScreen("neighborhood", null, "Restaurants in neighborhood", "Restaurants in neighborhood",
                "Every restaurant in a neighborhood, in alphabetical order.",
                form, results, neighborhoodField);
    }

    // New feature 1
    private void neighborhoodAndCuisineScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood and a cuisine to search.");
        JTextField neighborhoodField = addNeighborhoodField(form, "search.neighborhood");
        JTextField cuisineField = addField(form, "search.cuisine", "Cuisine", "e.g. Pizza", WIDE_FIELD);

        addButton(form, "search.run", "Show restaurants", results, () -> {
            String neighborhood = neighborhoodField.getText().trim();
            String cuisine = cuisineField.getText().trim();
            if (neighborhood.isEmpty() || cuisine.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter both a neighborhood and a cuisine.");
                return;
            }

            List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
            if (matches.isEmpty()) {
                showMessage(results, NO_RESTAURANTS,
                        "No " + quoted(cuisine) + " restaurants are listed for " + quoted(neighborhood) + ".");
            } else {
                showTable(results, count(matches.size(), "restaurant"), tableOf(matches));
            }
        });

        addScreen("search", "1", "Search by neighborhood<br>and cuisine", "Search by neighborhood and cuisine",
                "Restaurants of one cuisine in a neighborhood, in alphabetical order.",
                form, results, neighborhoodField);
    }

    // New feature 2
    private void bestByCuisineScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood to see its best restaurant for each cuisine.");
        JTextField neighborhoodField = addNeighborhoodField(form, "best.neighborhood");

        addButton(form, "best.run", "Show restaurants", results, () -> {
            String neighborhood = neighborhoodField.getText().trim();
            if (neighborhood.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter a neighborhood name.");
                return;
            }

            // Like the console UI, an IllegalStateException from this method is shown as its message (see search()).
            Map<String, List<RestaurantSummary>> best = processor.getBestByCuisineInNeighborhood(neighborhood);
            if (best.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "No restaurants are listed for " + quoted(neighborhood) + ".");
            } else {
                showGroups(results, best, "cuisine");
            }
        });

        addScreen("best", "2", "Best restaurants by cuisine<br>in neighborhood",
                "Best restaurants by cuisine in neighborhood",
                "The highest-rated restaurant for each cuisine in a neighborhood, ties included.",
                form, results, neighborhoodField);
    }

    // New feature 3
    private void neighborhoodReportScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood to see its report.");
        JTextField neighborhoodField = addNeighborhoodField(form, "report.neighborhood");

        addButton(form, "report.run", "Show report", results, () -> {
            String neighborhood = neighborhoodField.getText().trim();
            if (neighborhood.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter a neighborhood name.");
                return;
            }

            Optional<NeighborhoodReport> report = processor.getNeighborhoodReport(neighborhood);
            if (!report.isPresent()) {
                showMessage(results, NO_RESTAURANTS, "No restaurants are listed for " + quoted(neighborhood) + ".");
            } else {
                showCard(results, reportCard(report.get()));
            }
        });

        addScreen("report", "3", "Neighborhood report", "Neighborhood report",
                "Restaurant count, averages and the most common cuisine for a neighborhood.",
                form, results, neighborhoodField);
    }

    // New feature 4
    private void priceLevelScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood and a price level from 1 to 4.");
        JTextField neighborhoodField = addNeighborhoodField(form, "price.neighborhood");
        JTextField levelField = addField(form, "price.level", "Max price level", "1 to 4", NARROW_FIELD);

        addButton(form, "price.run", "Show restaurants", results, () -> {
            Integer level = readPriceLevel(levelField);
            if (level == null) {
                return;   // the field now says "Invalid selection" and has the focus again
            }

            String neighborhood = neighborhoodField.getText().trim();
            if (neighborhood.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter a neighborhood name.");
                return;
            }

            List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel(neighborhood, level);
            if (matches.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "No restaurants in " + quoted(neighborhood)
                        + " have a price level of " + level + " or lower.");
            } else {
                showTable(results, count(matches.size(), "restaurant"), tableOf(matches));
            }
        });

        addScreen("price", "4", "Restaurants by price level", "Restaurants by price level",
                "Restaurants in a neighborhood at or below a price level, highest level first.",
                form, results, neighborhoodField);
    }

    // New feature 5
    private void topNScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a neighborhood, a minimum rating, a minimum grade and how many to show.");
        JTextField neighborhoodField = addNeighborhoodField(form, "top.neighborhood");
        JTextField ratingField = addField(form, "top.rating", "Minimum rating", "0 to 5", NARROW_FIELD);
        JTextField gradeField = addField(form, "top.grade", "Minimum grade", "A, B or C", NARROW_FIELD);
        JTextField countField = addField(form, "top.count", "Restaurants to show", "1 or more", NARROW_FIELD);

        addButton(form, "top.run", "Show restaurants", results, () -> {
            // Check all three so every bad entry is flagged at once.
            Float minRating = readRating(ratingField);
            String minGrade = readGrade(gradeField);
            Integer howMany = readCount(countField);
            if (minRating == null || minGrade == null || howMany == null) {
                return;
            }

            String neighborhood = neighborhoodField.getText().trim();
            if (neighborhood.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter a neighborhood name.");
                return;
            }

            List<RestaurantSummary> matches = processor.getTopNRestaurants(neighborhood, minRating, minGrade, howMany);
            if (matches.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "No restaurants in " + quoted(neighborhood)
                        + " have a rating of at least " + minRating + " and a grade of " + minGrade + " or better.");
            } else {
                showTable(results, count(matches.size(), "restaurant"), tableOf(matches));
            }
        });

        addScreen("top", "5", "Top N restaurants by<br>inspection grade and rating",
                "Top N restaurants by inspection grade and rating",
                "Up to N restaurants in a neighborhood that meet a minimum rating and grade.",
                form, results, neighborhoodField);
    }

    // New feature 6
    private void byCuisineScreen() {
        JPanel form = newForm();
        JPanel results = newResults("Enter a cuisine to list its restaurants by neighborhood.");
        JTextField cuisineField = addField(form, "cuisine.name", "Cuisine", "e.g. Pizza", WIDE_FIELD + 60);

        addButton(form, "cuisine.run", "Show restaurants", results, () -> {
            String cuisine = cuisineField.getText().trim();
            if (cuisine.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "Enter a cuisine.");
                return;
            }

            Map<String, List<RestaurantSummary>> matches = processor.getRestaurantsByCuisine(cuisine);
            if (matches.isEmpty()) {
                showMessage(results, NO_RESTAURANTS, "No restaurants are listed with the cuisine " + quoted(cuisine) + ".");
            } else {
                showGroups(results, matches, "neighborhood");
            }
        });

        addScreen("cuisine", "6", "Restaurants by cuisine", "Restaurants by cuisine",
                "Every restaurant of one cuisine, grouped by neighborhood in alphabetical order.",
                form, results, cuisineField);
    }

    // ------------------------------------------------------------------
    // Forms
    // ------------------------------------------------------------------

    private JPanel newForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(PAPER);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        return form;
    }

    private JTextField addNeighborhoodField(JPanel form, String name) {
        return addField(form, name, "Neighborhood", "e.g. Central Harlem", WIDE_FIELD);
    }

    /** Adds a caption, a text field and a hint line as the next column of the form. */
    private JTextField addField(JPanel form, String name, String caption, String hint, int width) {
        GridBagConstraints at = new GridBagConstraints();
        at.gridx = form.getComponentCount() / 3;   // every field adds exactly three components
        at.anchor = GridBagConstraints.NORTHWEST;
        at.fill = GridBagConstraints.HORIZONTAL;

        JTextField field = new JTextField();
        field.setName(name);
        field.putClientProperty("kind", "field");
        field.setFont(BODY);
        field.setForeground(INK);
        field.setBackground(PAPER);
        field.setCaretColor(INK);
        field.setSelectionColor(new Color(0xCFE0F5));
        field.setSelectedTextColor(INK);
        styleField(field);
        Dimension size = new Dimension(width, field.getPreferredSize().height);
        field.setPreferredSize(size);
        field.setMinimumSize(size);

        JLabel captionLabel = text(caption, SMALL_BOLD, INK);
        captionLabel.setLabelFor(field);

        // Two lines tall so the form does not jump when an error message replaces the hint.
        JLabel hintLabel = text(hint, SMALL, MUTED);
        hintLabel.setName(name + ".hint");
        hintLabel.setVerticalAlignment(SwingConstants.TOP);
        hintLabel.setPreferredSize(new Dimension(width, 34));
        field.putClientProperty("hintLabel", hintLabel);
        field.putClientProperty("hint", hint);

        at.gridy = 0;
        at.insets = new Insets(0, 0, 6, 12);
        form.add(captionLabel, at);
        at.gridy = 1;
        at.insets = new Insets(0, 0, 5, 12);
        form.add(field, at);
        at.gridy = 2;
        at.insets = new Insets(0, 0, 0, 12);
        form.add(hintLabel, at);
        return field;
    }

    /** Adds the form's button. The button and the Enter key in any field both run the search. */
    private void addButton(JPanel form, String name, String label, JPanel results, Runnable search) {
        JButton button = new JButton(label);
        button.setName(name);
        button.putClientProperty("kind", "action");
        button.setFont(BODY_BOLD);
        button.setForeground(Color.WHITE);
        button.setContentAreaFilled(false);   // no standard button look, only our own flat background
        button.setOpaque(true);               // must come second: the line above switches opaque off
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getModel().addChangeListener(event -> styleAction(button));   // hover and press
        styleAction(button);

        button.addActionListener(event -> search(form, results, search));
        for (Component component : form.getComponents()) {
            if (component instanceof JTextField) {
                ((JTextField) component).addActionListener(event -> search(form, results, search));
            }
        }

        GridBagConstraints at = new GridBagConstraints();
        at.gridx = form.getComponentCount() / 3;
        at.gridy = 1;
        at.fill = GridBagConstraints.VERTICAL;
        at.anchor = GridBagConstraints.NORTHWEST;
        at.insets = new Insets(0, 0, 5, 0);
        form.add(button, at);

        // An empty stretchy column keeps everything packed to the left.
        at.gridx++;
        at.weightx = 1;
        form.add(Box.createGlue(), at);
    }

    /** Runs one search: clears old errors, shows any exception from the processor as a message. */
    private void search(JPanel form, JPanel results, Runnable search) {
        cancelStamp();
        firstInvalid = null;
        for (Component component : form.getComponents()) {
            if (component instanceof JTextField) {
                clearInvalid((JTextField) component);
            }
        }

        frame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            search.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The processor's defensive checks. The console UI prints these messages; so do we.
            showMessage(results, e.getMessage(), null);
        } finally {
            frame.setCursor(Cursor.getDefaultCursor());
        }

        // "Prompt again": put the cursor back in the first bad field with its text selected.
        if (firstInvalid != null) {
            showPrompt(results, "Correct what is highlighted in red to see results.");
            firstInvalid.requestFocusInWindow();
            firstInvalid.selectAll();
        }
    }

    // ------------------------------------------------------------------
    // Reading typed values. These accept exactly what the console UI accepts.
    // Each returns null and flags the field when the entry is invalid.
    // ------------------------------------------------------------------

    private Integer readPriceLevel(JTextField field) {
        try {
            int level = Integer.parseInt(field.getText().trim());
            if (level >= 1 && level <= 4) {
                return level;
            }
        } catch (NumberFormatException e) {
            // not a whole number
        }
        markInvalid(field, "Whole number 1 to 4");
        return null;
    }

    private Float readRating(JTextField field) {
        try {
            float rating = Float.parseFloat(field.getText().trim());
            if (Float.isFinite(rating) && rating >= 0 && rating <= 5) {
                return rating;
            }
        } catch (NumberFormatException e) {
            // not a number
        }
        markInvalid(field, "Number from 0 to 5");
        return null;
    }

    private String readGrade(JTextField field) {
        String grade = field.getText().trim().toUpperCase(Locale.ROOT);
        if (grade.equals("A") || grade.equals("B") || grade.equals("C")) {
            return grade;
        }
        markInvalid(field, "Enter A, B or C");
        return null;
    }

    private Integer readCount(JTextField field) {
        try {
            int count = Integer.parseInt(field.getText().trim());
            if (count > 0) {
                return count;
            }
        } catch (NumberFormatException e) {
            // not a whole number
        }
        markInvalid(field, "Whole number above 0");
        return null;
    }

    private void markInvalid(JTextField field, String guidance) {
        JLabel hintLabel = (JLabel) field.getClientProperty("hintLabel");
        hintLabel.setText("<html><b>" + INVALID + "</b><br>" + guidance + "</html>");
        hintLabel.setForeground(RED);
        field.putClientProperty("invalid", Boolean.TRUE);
        styleField(field);
        if (firstInvalid == null) {
            firstInvalid = field;
        }
    }

    private void clearInvalid(JTextField field) {
        JLabel hintLabel = (JLabel) field.getClientProperty("hintLabel");
        hintLabel.setText((String) field.getClientProperty("hint"));
        hintLabel.setForeground(MUTED);
        field.putClientProperty("invalid", null);
        styleField(field);
    }

    // ------------------------------------------------------------------
    // Results area: a prompt, a message, a table or a card
    // ------------------------------------------------------------------

    private JPanel newResults(String prompt) {
        JPanel results = new JPanel(new BorderLayout());
        results.setBackground(PAPER);
        results.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, RULE), new EmptyBorder(22, PAD, 24, PAD)));
        showPrompt(results, prompt);
        return results;
    }

    private void show(JPanel results, JComponent top, JComponent center) {
        results.removeAll();
        results.add(top, BorderLayout.NORTH);
        if (center != null) {
            results.add(center, BorderLayout.CENTER);
        }
        results.revalidate();
        results.repaint();
    }

    private void showPrompt(JPanel results, String prompt) {
        show(results, text(prompt, BODY, MUTED), null);
    }

    /** A headline such as "No restaurants found" with an optional line of detail under it. */
    private void showMessage(JPanel results, String headline, String detail) {
        JPanel message = new JPanel(new GridLayout(0, 1, 0, 6));
        message.setBackground(PAPER);
        JLabel headlineLabel = text(headline, HEADING, INK);
        headlineLabel.setName("message");
        message.add(headlineLabel);
        if (detail != null) {
            message.add(text(detail, BODY, MUTED));
        }
        show(results, message, null);
    }

    private void showCard(JPanel results, JComponent card) {
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.setBackground(PAPER);
        holder.add(card);
        show(results, holder, null);
    }

    private void showTable(JPanel results, String summary, JTable table) {
        JLabel summaryLabel = text(summary, BODY_BOLD, INK);
        summaryLabel.setName("summary");
        summaryLabel.setBorder(new EmptyBorder(0, 0, 12, 0));

        JPanel corner = new JPanel();
        corner.setBackground(PAPER);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PAPER);
        scroll.setCorner(ScrollPaneConstants.UPPER_TRAILING_CORNER, corner);
        show(results, summaryLabel, scroll);
    }

    /** Shows grouped results (by cuisine or by neighborhood) as one table with a heading row per group. */
    private void showGroups(JPanel results, Map<String, List<RestaurantSummary>> groups, String groupNoun) {
        List<Object[]> rows = new ArrayList<>();
        Set<Integer> headingRows = new HashSet<>();
        int total = 0;

        // The map's own order is kept, so groups appear exactly as the processor sorted them.
        for (String group : groups.keySet()) {
            List<RestaurantSummary> members = groups.get(group);
            headingRows.add(rows.size());
            rows.add(new Object[] {group, count(members.size(), "restaurant"), "", "", "", "", "", ""});
            for (RestaurantSummary summary : members) {
                rows.add(row(summary));
            }
            total += members.size();
        }

        showTable(results, count(groups.size(), groupNoun) + ", " + count(total, "restaurant"),
                buildTable(rows, headingRows));
    }

    // ------------------------------------------------------------------
    // Table of RestaurantSummary objects
    // ------------------------------------------------------------------

    private JTable tableOf(List<RestaurantSummary> summaries) {
        List<Object[]> rows = new ArrayList<>();
        for (RestaurantSummary summary : summaries) {
            rows.add(row(summary));
        }
        return buildTable(rows, new HashSet<>());
    }

    private static Object[] row(RestaurantSummary s) {
        return new Object[] {s.restaurant, s.street, s.zip, s.cuisine, s.rating, s.priceLevel,
                s.inspectionGrade, s.inspectionScore};
    }

    /** Rows are shown in the order given; the table cannot be re-sorted or edited. */
    private JTable buildTable(List<Object[]> rows, Set<Integer> headingRows) {
        JTable table = new JTable(new DefaultTableModel(rows.toArray(new Object[0][]), COLUMNS));
        table.setName("table");
        table.setDefaultEditor(Object.class, null);   // read-only
        table.setDefaultRenderer(Object.class, cellRenderer(headingRows));
        table.setRowHeight(34);
        table.setBackground(PAPER);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(RULE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (int column = 0; column < COLUMNS.length; column++) {
            if (COLUMN_MIN_WIDTHS[column] > 0) {
                table.getColumnModel().getColumn(column).setMinWidth(COLUMN_MIN_WIDTHS[column]);
            }
            table.getColumnModel().getColumn(column).setPreferredWidth(COLUMN_WIDTHS[column]);
        }

        JLabel headerCell = new JLabel();
        headerCell.setOpaque(true);
        headerCell.setBackground(PAPER);
        headerCell.setForeground(INK);
        headerCell.setFont(SMALL_BOLD);
        headerCell.setBorder(new CompoundBorder(new MatteBorder(0, 0, 2, 0, INK), new EmptyBorder(8, 10, 8, 10)));
        table.getTableHeader().setDefaultRenderer((t, value, selected, focused, row, column) -> {
            headerCell.setText(String.valueOf(value));
            headerCell.setHorizontalAlignment(alignment(column));
            return headerCell;
        });
        table.getTableHeader().setBackground(PAPER);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    /** Draws one cell. The same few components are reused for every cell, which is how Swing tables stay fast. */
    private TableCellRenderer cellRenderer(Set<Integer> headingRows) {
        JLabel textCell = new JLabel();
        textCell.setOpaque(true);
        textCell.setBorder(new EmptyBorder(0, 10, 0, 10));
        textCell.setIconTextGap(7);

        JLabel tile = gradeTile(24);
        JPanel tileCell = new JPanel(new GridBagLayout());   // centers the tile in the cell
        tileCell.add(tile);

        return (table, value, selected, focused, row, column) -> {
            boolean heading = headingRows.contains(row);
            Color background = heading ? BAND : selected ? SELECTED_ROW : PAPER;
            String shown = value == null ? "" : value.toString();

            if (column == GRADE_COLUMN && !heading && isLetter(shown)) {
                showGrade(tile, shown, 2, CELL_BOLD);
                tileCell.setBackground(background);
                return tileCell;
            }

            // A rating gets a bar of stars beside its number; a price level is shown as dollar signs.
            Icon picture = heading ? null : cellIcon(column, shown);
            boolean price = picture != null && column == PRICE_COLUMN;
            textCell.setIcon(picture);
            textCell.setText(price ? "" : shown);
            textCell.setToolTipText(shown.isEmpty() ? null : price ? "Price level " + shown
                    : picture != null ? shown + " out of 5" : shown);
            textCell.setBackground(background);
            textCell.setFont(heading && column == 0 ? CELL_BOLD : CELL);
            textCell.setForeground(heading && column > 0 || column == GRADE_COLUMN ? MUTED : INK);
            textCell.setHorizontalAlignment(heading ? SwingConstants.LEFT : alignment(column));
            return textCell;
        };
    }

    /** The score lines up on the right, the grade sits in the middle, everything else starts on the left. */
    private static int alignment(int column) {
        if (column == GRADE_COLUMN) {
            return SwingConstants.CENTER;
        }
        return column == SCORE_COLUMN ? SwingConstants.RIGHT : SwingConstants.LEFT;
    }

    /** The picture for a rating or price-level cell, or null when the cell should stay as plain text. */
    private Icon cellIcon(int column, String value) {
        if (column != RATING_COLUMN && column != PRICE_COLUMN) {
            return null;
        }
        String key = column + ":" + value;
        if (!cellIcons.containsKey(key)) {
            Icon picture = null;
            try {
                if (column == RATING_COLUMN) {
                    float rating = Float.parseFloat(value.trim());
                    picture = rating >= 0 && rating <= 5 ? starBar(rating) : null;
                } else {
                    int level = Integer.parseInt(value.trim());
                    picture = level >= 1 && level <= 4 ? dollarSigns(level) : null;
                }
            } catch (NumberFormatException e) {
                // Not a number (a few rows of the data file are like this): the cell keeps its text.
            }
            cellIcons.put(key, picture);
        }
        return cellIcons.get(key);
    }

    /** Five stars, filled in taxi yellow up to the rating: 3.5 fills three and a half of them. */
    private static Icon starBar(float rating) {
        int star = 12;
        int gap = 2;
        return icon(5 * star + 4 * gap, star, g -> {
            for (int i = 0; i < 5; i++) {
                int x = i * (star + gap);
                Path2D shape = starShape(x, star);
                g.setColor(STAR_EMPTY);
                g.fill(shape);
                double filled = Math.max(0, Math.min(1, rating - i));   // how much of this star is yellow
                g.setClip(new Rectangle2D.Double(x, 0, star * filled, star));
                g.setColor(TAXI_YELLOW);
                g.fill(shape);
                g.setClip(null);
            }
        });
    }

    /** The outline of a five-pointed star, as wide as size, with its left edge at x. */
    private static Path2D starShape(double x, double size) {
        double outer = size * 0.526;
        double inner = outer * 0.46;
        Path2D star = new Path2D.Double();
        for (int corner = 0; corner < 10; corner++) {   // tips and inner corners take turns around the middle
            double radius = corner % 2 == 0 ? outer : inner;
            double angle = Math.toRadians(-90 + 36 * corner);
            double cornerX = x + size / 2 + radius * Math.cos(angle);
            double cornerY = size * 0.55 + radius * Math.sin(angle);
            if (corner == 0) {
                star.moveTo(cornerX, cornerY);
            } else {
                star.lineTo(cornerX, cornerY);
            }
        }
        star.closePath();
        return star;
    }

    /** Four dollar signs, the first ones dark and the rest faded: level 2 reads as two dark, two faded. */
    private static Icon dollarSigns(int level) {
        FontMetrics metrics = new JLabel().getFontMetrics(CELL_BOLD);
        int step = metrics.charWidth('$') + 1;
        return icon(4 * step, metrics.getHeight(), g -> {
            g.setFont(CELL_BOLD);
            for (int i = 0; i < 4; i++) {
                g.setColor(i < level ? INK : DOLLAR_FADED);
                g.drawString("$", i * step, metrics.getAscent());
            }
        });
    }

    // ------------------------------------------------------------------
    // Cards: one inspection, one restaurant, or a neighborhood report
    // ------------------------------------------------------------------

    /** Shows one restaurant as a card and stamps its inspection grade onto it. */
    private void showDetail(JPanel results, String grade, String name, String address, String[][] rows) {
        String letter = grade == null || grade.trim().isEmpty() ? "–" : grade.trim();
        JLabel tile = gradeTile(108);
        tile.setName("grade");
        showGrade(tile, letter, 4, new Font(FAMILY, Font.BOLD, letter.length() == 1 ? 64 : 28));

        showCard(results, detailCard(tile, name, address, rows));
        stamp(tile, letter.equalsIgnoreCase("C"));
    }

    /** A large grade card on the left; name, address and labeled values on the right. */
    private JPanel detailCard(JLabel tile, String name, String address, String[][] rows) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(PAPER);
        GridBagConstraints at = new GridBagConstraints();
        at.anchor = GridBagConstraints.NORTHWEST;

        // The grade card sits in a slot of fixed size, so nothing moves while the stamp animation hides it.
        JPanel slot = new JPanel(new BorderLayout());
        slot.setBackground(PAPER);
        slot.setPreferredSize(tile.getPreferredSize());
        slot.setMinimumSize(tile.getPreferredSize());
        slot.add(tile);
        JLabel caption = text("Inspection grade", SMALL, MUTED);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel placard = new JPanel(new BorderLayout(0, 8));
        placard.setBackground(PAPER);
        placard.add(slot, BorderLayout.CENTER);
        placard.add(caption, BorderLayout.SOUTH);

        at.gridx = 0;
        at.gridy = 0;
        at.gridheight = rows.length + 2;
        at.insets = new Insets(2, 0, 0, 30);
        card.add(placard, at);

        at.gridx = 1;
        at.gridheight = 1;
        at.gridwidth = 2;
        at.insets = new Insets(0, 0, 4, 0);
        card.add(text(name, HEADING, INK), at);
        at.gridy = 1;
        at.insets = new Insets(0, 0, 18, 0);
        card.add(text(address, BODY, MUTED), at);

        at.gridwidth = 1;
        for (int i = 0; i < rows.length; i++) {
            at.gridy = i + 2;
            at.gridx = 1;
            at.insets = new Insets(0, 0, 10, 26);
            card.add(text(rows[i][0], BODY, MUTED), at);
            at.gridx = 2;
            at.insets = new Insets(0, 0, 10, 0);
            card.add(wrappedText(rows[i][1], 460), at);
        }
        return card;
    }

    /** The five figures of the report, formatted the same way NeighborhoodReport.toString() formats them. */
    private JPanel reportCard(NeighborhoodReport report) {
        String cuisines = report.mostCommonCuisines.isEmpty() ? "N/A" : String.join(", ", report.mostCommonCuisines);

        JPanel card = new JPanel(new GridLayout(0, 1));
        card.setBackground(PAPER);
        card.add(reportRow("Number of restaurants", String.valueOf(report.restaurantCount)));
        card.add(reportRow("Average review rating", average(report.averageRating)));
        card.add(reportRow("Average inspection score", average(report.averageInspectionScore)));
        card.add(reportRow("Average price level", average(report.averagePriceLevel)));
        card.add(reportRow(report.mostCommonCuisines.size() > 1 ? "Most common cuisines" : "Most common cuisine", cuisines));
        card.setPreferredSize(new Dimension(Math.max(480, card.getPreferredSize().width), card.getPreferredSize().height));
        return card;
    }

    private JPanel reportRow(String label, String value) {
        JLabel valueLabel = text(value, HEADING, INK);
        valueLabel.setName("report." + label);

        JPanel row = new JPanel(new BorderLayout(40, 0));
        row.setBackground(PAPER);
        row.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, RULE), new EmptyBorder(13, 0, 13, 0)));
        row.add(text(label, BODY, MUTED), BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    /** Rounds to 2 decimal places, or "N/A" when there was nothing to average. */
    private static String average(Optional<Double> value) {
        if (!value.isPresent()) {
            return "N/A";
        }
        return String.valueOf(Math.round(value.get() * 100) / 100.0);
    }

    // ------------------------------------------------------------------
    // Grade tiles: a small version of the grade card in a restaurant window
    // ------------------------------------------------------------------

    private JLabel gradeTile(int size) {
        JLabel tile = new JLabel("", SwingConstants.CENTER);
        tile.setOpaque(true);
        tile.setBackground(PAPER);
        Dimension square = new Dimension(size, size);
        tile.setPreferredSize(square);
        tile.setMinimumSize(square);
        return tile;
    }

    private void showGrade(JLabel tile, String grade, int borderWidth, Font font) {
        Color color = gradeColor(grade);
        tile.setText(grade);
        tile.setFont(font);
        tile.setForeground(color);
        tile.setBorder(new LineBorder(color, borderWidth));
    }

    private static Color gradeColor(String grade) {
        switch (grade.toUpperCase(Locale.ROOT)) {
            case "A": return BLUE;
            case "B": return GREEN;
            case "C": return ORANGE;
            default:  return GRAY;
        }
    }

    private static boolean isLetter(String text) {
        return text.length() == 1 && Character.isLetter(text.charAt(0));
    }

    // ------------------------------------------------------------------
    // The stamp: the large grade card lands on the page like an
    // inspector's stamp. A C grade also wobbles after it lands.
    // ------------------------------------------------------------------

    /**
     * Plays the animation for a grade card that has just been put on screen. While it plays, the real
     * card is hidden and a picture of it is drawn on a see-through layer above the window, where it can
     * be larger than its slot. When it ends, the picture is removed and the real card is shown.
     */
    private void stamp(JLabel tile, boolean wobble) {
        int size = tile.getPreferredSize().width;
        int room = size * 2;   // each frame is twice the card's size, so the oversized card fits inside it
        Container slot = tile.getParent();
        JLayeredPane layer = frame.getLayeredPane();
        JLabel picture = new JLabel();
        layer.add(picture, JLayeredPane.DRAG_LAYER);
        tile.setSize(size, size);
        tile.setVisible(false);

        // One picture of the finished card. Every frame draws this picture larger, smaller or tilted,
        // so the card itself is only ever drawn upright and at its real size. The clear one-pixel
        // margin around it keeps its edges smooth when the picture is tilted.
        Icon card = icon(size + 2, size + 2, g -> {
            g.translate(1, 1);
            tile.print(g);
        });

        long start = System.currentTimeMillis();
        int length = STAMP_DROP + STAMP_SETTLE + (wobble ? STAMP_SHAKE : 0);
        Timer timer = new Timer(15, null);   // one frame every 15 milliseconds
        finishStamp = () -> {
            timer.stop();
            layer.remove(picture);
            layer.repaint();
            tile.setVisible(true);
            finishStamp = null;
        };
        timer.addActionListener(frameDue -> {
            long now = System.currentTimeMillis() - start;
            if (now >= length || !slot.isShowing()) {
                cancelStamp();
                return;
            }
            double scale = stampScale(now);
            double tilt = stampTilt(now);
            float opacity = Math.min(1f, 3f * now / STAMP_DROP);   // fades in over the first third of the drop

            Point corner = SwingUtilities.convertPoint(slot, 0, 0, layer);
            picture.setBounds(corner.x - (room - size) / 2, corner.y - (room - size) / 2, room, room);
            picture.setIcon(icon(room, room, g -> {
                g.translate(room / 2.0, room / 2.0);   // turn and resize around the middle of the card
                g.rotate(Math.toRadians(tilt));
                g.scale(scale, scale);
                g.setComposite(AlphaComposite.SrcOver.derive(opacity));
                card.paintIcon(null, g, -size / 2 - 1, -size / 2 - 1);
            }));
        });
        timer.start();
    }

    /** Ends a stamp animation that is still playing, so the real grade card is back before anything changes. */
    private void cancelStamp() {
        if (finishStamp != null) {
            finishStamp.run();
        }
    }

    /** The card's size, where 1 is its real size: it shrinks as it comes down, then squashes a little on landing. */
    private static double stampScale(long now) {
        if (now < STAMP_DROP) {
            return 1 + 0.55 * (1 - fallen(now));
        }
        if (now < STAMP_DROP + STAMP_SETTLE) {
            // Dips quickly to 95% a quarter of the way through, then eases back so it is at rest well before the end.
            double settled = (double) (now - STAMP_DROP) / STAMP_SETTLE;
            return 1 - 0.05 * 9.48 * settled * Math.pow(1 - settled, 3);
        }
        return 1;
    }

    /** The card's tilt in degrees: it straightens as it comes down, and a C grade wobbles after landing. */
    private static double stampTilt(long now) {
        if (now < STAMP_DROP) {
            return -7 * (1 - fallen(now));
        }
        double shaken = (double) (now - STAMP_DROP - STAMP_SETTLE) / STAMP_SHAKE;
        if (shaken > 0) {
            // Three swings from side to side, each smaller than the last, fading to nothing by the end.
            return 4.5 * (1 - shaken) * (1 - shaken) * Math.sin(shaken * 6 * Math.PI);
        }
        return 0;
    }

    /** How far the card has come down: 0 at the start, 1 on landing. Squared, so it speeds up as it falls. */
    private static double fallen(long now) {
        double part = (double) now / STAMP_DROP;
        return part * part;
    }

    // ------------------------------------------------------------------
    // Small pictures drawn in code: subway bullets, stars, dollar signs
    // and the frames of the stamp animation
    // ------------------------------------------------------------------

    /**
     * Draws a small picture and wraps it as an icon. The picture is drawn twice, at normal and at
     * double size, and Java uses whichever suits the screen, so it stays sharp on high-resolution displays.
     */
    private static Icon icon(int width, int height, Consumer<Graphics2D> painter) {
        BufferedImage[] sizes = new BufferedImage[2];
        for (int i = 0; i < sizes.length; i++) {
            int zoom = i + 1;
            sizes[i] = new BufferedImage(width * zoom, height * zoom, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sizes[i].createGraphics();
            g.scale(zoom, zoom);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            painter.accept(g);
            g.dispose();
        }
        return new ImageIcon(new BaseMultiResolutionImage(sizes[0], sizes[1]));
    }

    /** A numbered circle like a subway line's bullet: red for the 1, 2 and 3 trains, green for the 4, 5 and 6. */
    private static Icon subwayBullet(String number) {
        int size = 22;
        Color line = Integer.parseInt(number) <= 3 ? SUBWAY_RED : SUBWAY_GREEN;
        return icon(size, size, g -> {
            g.setColor(line);
            g.fillOval(0, 0, size, size);

            // Center the digit on its drawn shape, which looks more even in a circle than centering its text box.
            g.setColor(Color.WHITE);
            g.setFont(SMALL_BOLD.deriveFont(13f));
            Rectangle2D digit = g.getFont().createGlyphVector(g.getFontRenderContext(), number).getVisualBounds();
            g.drawString(number, (float) ((size - digit.getWidth()) / 2 - digit.getX()),
                    (float) ((size - digit.getHeight()) / 2 - digit.getY()));
        });
    }

    // ------------------------------------------------------------------
    // Small helpers and the hover, focus and error styling
    // ------------------------------------------------------------------

    private static JLabel text(String content, Font font, Color color) {
        JLabel label = new JLabel(content);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** Read-only text that wraps at the given width, used for long values such as a violation. */
    private static JComponent wrappedText(String content, int width) {
        JTextArea area = new JTextArea(content == null || content.trim().isEmpty() ? "–" : content);
        area.setFont(BODY);
        area.setForeground(INK);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setBorder(null);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setSize(width, Short.MAX_VALUE);   // lets the area work out how tall the wrapped text is
        area.setPreferredSize(new Dimension(width, area.getPreferredSize().height));
        return area;
    }

    private static String count(int number, String noun) {
        return String.format("%,d %s", number, number == 1 ? noun : noun + "s");
    }

    private static String quoted(String typed) {
        return "“" + typed + "”";
    }

    private void restyle(Object component) {
        if (!(component instanceof JComponent)) {
            return;
        }
        Object kind = ((JComponent) component).getClientProperty("kind");
        if ("field".equals(kind)) {
            styleField((JTextField) component);
        } else if ("nav".equals(kind)) {
            styleNav((JButton) component);
        } else if ("action".equals(kind)) {
            styleAction((JButton) component);
        }
    }

    /** Gray outline normally, blue with the keyboard focus, red after an invalid entry. */
    private void styleField(JTextField field) {
        boolean invalid = field.getClientProperty("invalid") != null;
        boolean focused = field.isFocusOwner();
        int line = invalid || focused ? 2 : 1;
        Color color = invalid ? RED : focused ? BLUE : FIELD_LINE;
        field.setBorder(new CompoundBorder(new LineBorder(color, line),
                new EmptyBorder(8 - line, 10 - line, 8 - line, 10 - line)));
    }

    /** The selected entry is white with a blue bar; the others darken slightly under the mouse. */
    private void styleNav(JButton nav) {
        boolean selected = nav == selectedNav;
        Color background = selected ? PAPER : nav.getModel().isRollover() ? HOVER : SIDEBAR;
        nav.setBackground(background);
        nav.setFont(selected ? BODY_BOLD : BODY);
        nav.setForeground(INK);
        nav.setBorder(new CompoundBorder(
                new MatteBorder(0, 4, 0, 0, selected ? BLUE : background),
                new CompoundBorder(new LineBorder(nav.isFocusOwner() ? BLUE : background, 1),
                        new EmptyBorder(7, 15, 7, 10))));
    }

    private void styleAction(JButton button) {
        ButtonModel model = button.getModel();
        button.setBackground(model.isPressed() ? INK : model.isRollover() ? BLUE_DARK : BLUE);
        button.setBorder(button.isFocusOwner()
                ? new CompoundBorder(new LineBorder(INK, 2), new EmptyBorder(6, 16, 6, 16))
                : new EmptyBorder(8, 18, 8, 18));
    }
}
