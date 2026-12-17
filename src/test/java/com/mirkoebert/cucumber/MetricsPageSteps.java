package com.mirkoebert.cucumber;

import com.mirkoebert.playedrounds.CourseService;
import com.mirkoebert.playedrounds.PlayedRoundRepository;
import com.mirkoebert.golfmetric.GMetricRepository;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class MetricsPageSteps {
        private static final String USER_ID = "gherkin-metrics-page-user";
        private static final String AVERAGE_STROKES_USER = "gherkin-average-strokes-user";
        private static final String OTHER_USER = "gherkin-average-strokes-other-user";
        private static final List<Integer> FISCHLAND_STROKES = List.of(6, 5, 3, 6, 4, 5, 5, 4, 5);
        private static final List<Integer> FISCHLAND_PAR = List.of(5, 4, 3, 5, 3, 4, 4, 3, 4);
        private static final List<Integer> FISCHLAND_ONE_OVER = List.of(6, 5, 4, 6, 4, 5, 5, 4, 5);
        private static final List<Integer> TESSIN_SIXES = List.of(6, 6, 6, 6, 6, 6, 6, 6, 6);
        private static final List<String> AVERAGE_SERIES = List.of(
                        "averageStrokes",
                        "averageStrokesPar3",
                        "averageStrokesPar4",
                        "averageStrokesPar5"
        );
        private static final List<String> AVERAGE_STROKE_PHRASES = List.of(
                        "average strokes per round",
                        "average strokes per par 3 holes",
                        "average strokes per par 4 holes",
                        "average strokes per par 5 holes"
        );
        private static final List<String> MISSING_AVERAGE_STROKE_KEYS = List.of(
                        "??gmetric.type.averageStrokes",
                        "??gmetric.type.averageStrokesPar3",
                        "??gmetric.type.averageStrokesPar4",
                        "??gmetric.type.averageStrokesPar5"
        );
        private static final Pattern BORDER_COLOR = Pattern.compile("'rgba\\((\\d+), (\\d+), (\\d+), 1\\)'");
        private static final Pattern EMPTY_CELL = Pattern.compile("<td>\\s*</td>");
        private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MM-yyyy");
        private static final DateTimeFormatter YEAR_LABEL = DateTimeFormatter.ofPattern("yyyy");
        private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
        @Autowired
        private WebApplicationContext webApplicationContext;
        @Autowired
        private CourseService courseService;
        @Autowired
        private PlayedRoundRepository playedRoundRepository;
        @Autowired
        private GMetricRepository gMetricRepository;
        private MockMvc mockMvc;
        private String pageHtml;
        private String lastYearChart;
        private String lastTwoYearsChart;
        private String allChart;

        @After
        public void clearAuthentication() {
                clearFixtureUser(AVERAGE_STROKES_USER);
                clearFixtureUser(OTHER_USER);
                SecurityContextHolder.clearContext();
        }

        @Given("I am authenticated for the metrics page")
        public void iAmAuthenticatedForTheMetricsPage() {
                playedRoundRepository.findByUserId(USER_ID).forEach(playedRoundRepository::delete);
                gMetricRepository.findByUserId(USER_ID).forEach(gMetricRepository::delete);

                OAuth2User oauth2User = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                                Map.of("sub", USER_ID, "name", "Metrics Golfer"),
                                "sub"
                );
                SecurityContextHolder
                        .getContext()
                        .setAuthentication(
                                        new OAuth2AuthenticationToken(oauth2User, oauth2User.getAuthorities(), "google")
                        );
                mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        }

        @Given("I am authenticated for average strokes")
        public void iAmAuthenticatedForAverageStrokes() {
                clearFixtureUser(AVERAGE_STROKES_USER);
                clearFixtureUser(OTHER_USER);
                final OAuth2User oauth2User = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                                Map.of("sub", AVERAGE_STROKES_USER, "name", "Average Strokes Golfer"),
                                "sub"
                );
                SecurityContextHolder
                        .getContext()
                        .setAuthentication(
                                        new OAuth2AuthenticationToken(oauth2User, oauth2User.getAuthorities(), "google")
                        );
                mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        }

        @Given("I have ten Fischland par rounds on days 1 to 10 of the previous month")
        public void iHaveTenFischlandParRoundsOnDays1To10OfThePreviousMonth() {
                submitRounds(AVERAGE_STROKES_USER, "Fischland", FISCHLAND_PAR, previousMonth().atDay(1), 10);
                assertThat(playedRoundRepository.findByUserId(AVERAGE_STROKES_USER)).hasSize(10);
        }

        @Given("I have nine Fischland par rounds in the previous month")
        public void iHaveNineFischlandParRoundsInThePreviousMonth() {
                submitRounds(AVERAGE_STROKES_USER, "Fischland", FISCHLAND_PAR, previousMonth().atDay(1), 9);
                assertThat(playedRoundRepository.findByUserId(AVERAGE_STROKES_USER)).hasSize(9);
        }

        @Given("I have eleven Fischland par rounds and two Tessin sixes rounds in the previous month")
        public void iHaveElevenFischlandParRoundsAndTwoTessinSixesRoundsInThePreviousMonth() {
                final YearMonth previous = previousMonth();
                submitRounds(AVERAGE_STROKES_USER, "Fischland", FISCHLAND_PAR, previous.atDay(1), 11);
                submitRounds(AVERAGE_STROKES_USER, "Tessin", TESSIN_SIXES, previous.atDay(12), 2);
                assertThat(playedRoundRepository.findByUserId(AVERAGE_STROKES_USER)).hasSize(13);
        }

        @Given("I have twelve Fischland rounds in December of the current year")
        public void iHaveTwelveFischlandRoundsInDecemberOfTheCurrentYear() {
                final int year = Year.now().getValue();
                submitRounds(AVERAGE_STROKES_USER, "Fischland", FISCHLAND_ONE_OVER, LocalDate.of(year, 12, 1), 2);
                submitRounds(AVERAGE_STROKES_USER, "Fischland", FISCHLAND_PAR, LocalDate.of(year, 12, 3), 10);
                assertThat(playedRoundRepository.findByUserId(AVERAGE_STROKES_USER)).hasSize(12);
        }

        @Given("I have ten Fischland par rounds last June and three one-over rounds this March")
        public void iHaveTenFischlandParRoundsLastJuneAndThreeOneOverRoundsThisMarch() {
                final int currentYear = Year.now().getValue();
                submitRounds(
                                AVERAGE_STROKES_USER,
                                "Fischland",
                                FISCHLAND_PAR,
                                LocalDate.of(currentYear - 1, 6, 1),
                                10
                );
                submitRounds(
                                AVERAGE_STROKES_USER,
                                "Fischland",
                                FISCHLAND_ONE_OVER,
                                LocalDate.of(currentYear, 3, 1),
                                3
                );
                assertThat(playedRoundRepository.findByUserId(AVERAGE_STROKES_USER)).hasSize(13);
        }

        @Given("another user has a newer Tessin sixes round in the previous month")
        public void anotherUserHasANewerTessinSixesRoundInThePreviousMonth() {
                clearFixtureUser(OTHER_USER);
                assertThat(courseService.submitRound(
                                OTHER_USER,
                                "Tessin",
                                previousMonth().atDay(11),
                                TESSIN_SIXES,
                                0
                )).isTrue();
                assertThat(playedRoundRepository.findByUserId(OTHER_USER)).hasSize(1);
        }

        @Given("I have only twenty played rounds for the same course over three years")
        public void iHaveOnlyTwentyPlayedRoundsForTheSameCourseOverThreeYears() {
                LocalDate first = LocalDate.now().minusYears(3);
                for (int i = 0; i < 20; i++) {
                        LocalDate date = first.plusDays(i * (365L * 3) / 19);
                        assertThat(courseService.submitRound(USER_ID, "Fischland", date, FISCHLAND_STROKES, 1)).isTrue();
                }
                assertThat(playedRoundRepository.findByUserId(USER_ID)).hasSize(20);
        }

        @When("I open the metrics page")
        public void iOpenTheMetricsPage() throws Exception {
                pageHtml = mockMvc
                        .perform(get("/gmetric").param("lang", "en"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        }

        @Then("My metrics chart is shown")
        public void myMetricsChartIsShown() {
                assertThat(pageHtml).contains("id=\"lineChart\"");
                assertThat(pageHtml).contains("type: 'line'");
                assertThat(pageHtml).contains("beginAtZero: true");
        }

        @Then("The selected time range is 'last year'")
        public void theSelectedTimeRangeIsLastYear() {
                assertThat(pageHtml).contains("class=\"btn btn-outline-primary active\" data-range=\"lastYear\"");
                assertThat(pageHtml).contains("currentRange = 'lastYear'");
                assertThat(pageHtml).doesNotContain("active\" data-range=\"lastTwoYears\"");
                assertThat(pageHtml).doesNotContain("active\" data-range=\"all\"");
        }

        @Then("I can switch the time range to 'last two years' and 'all'")
        public void iCanSwitchTheTimeRangeToLastTwoYearsAndAll() {
                assertThat(pageHtml).contains("data-range=\"lastTwoYears\"");
                assertThat(pageHtml).contains("data-range=\"all\"");
                assertThat(pageHtml).contains("Last two years");
                assertThat(pageHtml).contains("All");
                assertThat(pageHtml).contains("selectRange");
        }

        @Then("The chart updates dynamically when the time range is changed")
        public void theChartUpdatesDynamicallyWhenTheTimeRangeIsChanged() throws Exception {
                assertThat(pageHtml).contains("chartDataUrl");
                assertThat(pageHtml).contains("'range=' + encodeURIComponent(range)");
                assertThat(pageHtml).contains("applyChartData");

                lastYearChart = chartJson("lastYear");
                lastTwoYearsChart = chartJson("lastTwoYears");
                allChart = chartJson("all");

                assertThat(lastTwoYearsChart).isNotEqualTo(lastYearChart);
                assertThat(allChart).isNotEqualTo(lastYearChart);
                assertThat(allChart).isNotEqualTo(lastTwoYearsChart);

                String oldestYear = String.valueOf(LocalDate.now().minusYears(3).getYear());
                assertThat(allChart).contains(oldestYear);
                assertThat(lastYearChart).doesNotContain(oldestYear);
                assertThat(lastTwoYearsChart).doesNotContain(oldestYear);
        }

        @Then("The chart is responsive and works on mobile and desktop")
        public void theChartIsResponsiveAndWorksOnMobileAndDesktop() {
                assertThat(pageHtml).contains("width=device-width");
                assertThat(pageHtml).contains("responsive: true");
                assertThat(pageHtml).contains("width: 100%");
                assertThat(pageHtml).contains("class=\"chart-wrap\"");
                assertThat(pageHtml).doesNotContain("col-lg-8");
                assertThat(pageHtml).doesNotContain("col-md-10");
        }

        @Then("Each metric is displayed with a distinct color")
        public void eachMetricIsDisplayedWithADistinctColor() {
                Matcher matcher = BORDER_COLOR.matcher(pageHtml);
                List<String> colors = new ArrayList<>();
                while (matcher.find()) {
                        colors.add(matcher.group(1) + "," + matcher.group(2) + "," + matcher.group(3));
                }
                assertThat(colors).hasSize(11).doesNotHaveDuplicates();
                assertThat(pageHtml).contains("'rgba(253, 126, 20, 1)'");
                assertThat(pageHtml).contains("data.handicap");
                assertThat(pageHtml).contains("data.eclectic");
                assertThat(pageHtml).contains("data.playedRounds");
                assertAverageStrokesBindings(pageHtml);
        }

        @Then("The tooltip shows exact values when hovering over data points")
        public void theTooltipShowsExactValuesWhenHoveringOverDataPoints() {
                // Chart.js default tooltips show parsed values; aggregator already rounds to 1 decimal
                assertThat(pageHtml).contains("chart.js");
                assertThat(pageHtml).doesNotContain("toFixed");
                assertThat(pageHtml).doesNotContain("exactTooltipLabel");
        }

        @Then(
                        "The chart contains all metric types: Lost Balls, Double Bogey+, "
                        + "Bogey+, Handicap, Eclectic, Consistency, Played Rounds"
        )
        public void theChartContainsAllMetricTypes() throws Exception {
                assertThat(pageHtml).contains("Lost Balls");
                assertThat(pageHtml).contains("Double Bogey+");
                assertThat(pageHtml).contains("Bogey+");
                assertThat(pageHtml).contains("Handicap");
                assertThat(pageHtml).contains("Eclectic");
                assertThat(pageHtml).contains("labelEclectic");
                assertThat(pageHtml).contains("data.eclectic");
                assertThat(pageHtml).contains("Consistency");
                assertThat(pageHtml).contains("labelConsistency");
                assertThat(pageHtml).contains("data.consistency");
                assertThat(pageHtml).contains("Played Rounds");
                assertThat(pageHtml).contains("labelPlayedRounds");
                assertThat(pageHtml).contains("data.playedRounds");
                for (final String phrase : AVERAGE_STROKE_PHRASES) {
                        assertThat(pageHtml).contains(phrase);
                }
                assertAverageStrokesBindings(pageHtml);

                String chart = lastYearChart != null ? lastYearChart : chartJson("lastYear");
                assertThat(chart).contains("\"eclectic\"");
                assertThat(chart).containsPattern("\"eclectic\"\\s*:\\s*\\[[^\\]]*[0-9]");
                assertThat(chart).contains("\"consistency\"");
                assertThat(chart).containsPattern("\"consistency\"\\s*:\\s*\\[[^\\]]*[0-9]");
                assertThat(chart).contains("\"playedRounds\"");
                assertThat(chart).containsPattern("\"playedRounds\"\\s*:\\s*\\[[^\\]]*[1-9]");
        }

        @Then("A legend below the chart explains each metric")
        public void aLegendBelowTheChartExplainsEachMetric() throws Exception {
                assertThat(pageHtml.indexOf("id=\"lineChart\"")).isLessThan(pageHtml.indexOf("id=\"metric-legend\""));
                assertThat(pageHtml).contains("id=\"metric-legend-heading\"");
                assertThat(pageHtml).contains("Legend");
                assertThat(pageHtml).contains("Count of lost balls per round");
                assertThat(pageHtml).contains("Count of double bogeys or higher per round");
                assertThat(pageHtml).contains("Count of bogeys or higher per round");
                assertThat(pageHtml).contains("Official handicap, the number everyone wants to improve");
                assertThat(pageHtml).contains("Eclectic of your home course over the last 10 rounds or the year");
                assertThat(pageHtml).contains(
                                "How strongly your stroke count fluctuates on your home course. Low numbers are better"
                );
                assertThat(pageHtml).contains("Played rounds per month or per year. It shows how often you play");
                assertThat(pageHtml).contains("High handicapper");
                assertThat(pageHtml).contains("Mid handicapper");
                assertThat(pageHtml).contains(">All<");

                String german = mockMvc
                        .perform(get("/gmetric").param("lang", "de"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
                assertThat(german).contains("Legende");
                assertThat(german).contains("Anzahl verlorener Bälle pro Runde");
                assertThat(german).contains(
                                "Wie stark die Schlagzahl auf dem Heimatplatz schwankt. Niedrige Werte sind besser"
                );
                assertThat(german).contains("Hohes Handicap");
                assertThat(german).contains("Mittleres Handicap");
                assertThat(german).contains(">Alle<");
        }

        @Then("the last year chart average strokes at the current month are {string}, {string}, {string} and {string}")
        public void theLastYearChartAverageStrokesAtTheCurrentMonthAre(
                        final String strokes,
                        final String par3,
                        final String par4,
                        final String par5
        ) throws Exception {
                assertPoint(chartRoot("lastYear"), monthLabel(YearMonth.now()), strokes, par3, par4, par5);
        }

        @Then("the last year chart average strokes at the month before the previous month are null")
        public void theLastYearChartAverageStrokesAtTheMonthBeforeThePreviousMonthAreNull() throws Exception {
                final JsonNode root = chartRoot("lastYear");
                final int index = labelIndex(root, monthLabel(YearMonth.now().minusMonths(2)));
                assertNullPoint(root, index);
        }

        @Then("every last year average strokes entry is null")
        public void everyLastYearAverageStrokesEntryIsNull() throws Exception {
                final JsonNode root = chartRoot("lastYear");
                final JsonNode labels = root.get("labels");
                assertThat(labels).isNotNull();
                assertThat(labels.isArray()).isTrue();
                assertThat(labels.size()).isPositive();
                for (final String field : AVERAGE_SERIES) {
                        final JsonNode series = requiredSeries(root, field);
                        assertThat(series.size()).as(field).isEqualTo(labels.size());
                        for (final JsonNode value : series) {
                                assertThat(value.isNull()).as(field).isTrue();
                        }
                }
        }

        @Then("the all chart average strokes at the current year are {string}, {string}, {string} and {string}")
        public void theAllChartAverageStrokesAtTheCurrentYearAre(
                        final String strokes,
                        final String par3,
                        final String par4,
                        final String par5
        ) throws Exception {
                assertPoint(chartRoot("all"), yearLabel(Year.now()), strokes, par3, par4, par5);
        }

        @Then("the all chart average strokes at the previous year are {string}, {string}, {string} and {string}")
        public void theAllChartAverageStrokesAtThePreviousYearAre(
                        final String strokes,
                        final String par3,
                        final String par4,
                        final String par5
        ) throws Exception {
                assertPoint(chartRoot("all"), yearLabel(Year.now().minusYears(1)), strokes, par3, par4, par5);
        }

        @Then("the all chart current year average strokes are not {string}")
        public void theAllChartCurrentYearAverageStrokesAreNot(final String forbidden) throws Exception {
                final JsonNode root = chartRoot("all");
                final JsonNode value = seriesValue(root, "averageStrokes", labelIndex(root, yearLabel(Year.now())));
                assertThat(value.isNull()).isFalse();
                assertThat(value.isNumber()).isTrue();
                assertThat(value.decimalValue()).isNotEqualByComparingTo(new BigDecimal(forbidden));
        }

        @Then("the all chart current year average strokes are not null and not {string}")
        public void theAllChartCurrentYearAverageStrokesAreNotNullAndNot(final String forbidden) throws Exception {
                final JsonNode root = chartRoot("all");
                final int index = labelIndex(root, yearLabel(Year.now()));
                for (final String field : AVERAGE_SERIES) {
                        final JsonNode value = seriesValue(root, field, index);
                        assertThat(value.isNull()).as(field).isFalse();
                        assertThat(value.isNumber()).as(field).isTrue();
                }
                assertThat(seriesValue(root, "averageStrokes", index).decimalValue())
                        .isNotEqualByComparingTo(new BigDecimal(forbidden));
        }

        @Then("the metrics legend lists average strokes for all players")
        public void theMetricsLegendListsAverageStrokesForAllPlayers() {
                for (final String phrase : AVERAGE_STROKE_PHRASES) {
                        final int start = pageHtml.indexOf(phrase);
                        assertThat(start).as(phrase).isGreaterThanOrEqualTo(0);
                        final int rowEnd = pageHtml.indexOf("</tr>", start);
                        assertThat(rowEnd).as(phrase).isGreaterThan(start);
                        final String row = pageHtml.substring(start, rowEnd);
                        final Matcher emptyCell = EMPTY_CELL.matcher(row);
                        assertThat(emptyCell.find()).as(phrase).isTrue();
                        assertThat(row.indexOf(">All<")).as(phrase).isGreaterThan(emptyCell.start());
                }
        }

        @Then("the German metrics page resolves average strokes message keys")
        public void theGermanMetricsPageResolvesAverageStrokesMessageKeys() throws Exception {
                final String german = mockMvc
                        .perform(get("/gmetric").param("lang", "de"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
                assertThat(german).contains(">Alle<");
                for (final String missingKey : MISSING_AVERAGE_STROKE_KEYS) {
                        assertThat(german).doesNotContain(missingKey);
                }
        }

        @Then("the metrics page wires the average strokes series")
        public void theMetricsPageWiresTheAverageStrokesSeries() {
                assertAverageStrokesBindings(pageHtml);
        }

        @Then("the last year chart JSON contains the average strokes keys")
        public void theLastYearChartJsonContainsTheAverageStrokesKeys() throws Exception {
                final JsonNode root = chartRoot("lastYear");
                for (final String field : AVERAGE_SERIES) {
                        assertThat(root.has(field)).as("missing JSON field %s", field).isTrue();
                }
        }

        private String chartJson(String range) throws Exception {
                MvcResult result = mockMvc
                        .perform(get("/api/gmetric/chart-data").param("range", range))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.labels").isArray())
                        .andExpect(jsonPath("$.lostBalls").isArray())
                        .andExpect(jsonPath("$.doubleBogey").isArray())
                        .andExpect(jsonPath("$.bogey").isArray())
                        .andExpect(jsonPath("$.handicap").isArray())
                        .andExpect(jsonPath("$.eclectic").isArray())
                        .andExpect(jsonPath("$.consistency").isArray())
                        .andExpect(jsonPath("$.playedRounds").isArray())
                        .andReturn();
                return result.getResponse().getContentAsString();
        }

        private void clearFixtureUser(final String userId) {
                playedRoundRepository.findByUserId(userId).forEach(playedRoundRepository::delete);
                gMetricRepository.findByUserId(userId).forEach(gMetricRepository::delete);
        }

        private void submitRounds(
                        final String userId,
                        final String course,
                        final List<Integer> strokes,
                        final LocalDate firstDate,
                        final int count
        ) {
                for (int day = 0; day < count; day++) {
                        assertThat(courseService.submitRound(userId, course, firstDate.plusDays(day), strokes, 0))
                                .isTrue();
                }
        }

        private static YearMonth previousMonth() {
                return YearMonth.now().minusMonths(1);
        }

        private static String monthLabel(final YearMonth month) {
                return MONTH_LABEL.format(month);
        }

        private static String yearLabel(final Year year) {
                return YEAR_LABEL.format(year);
        }

        private JsonNode chartRoot(final String range) throws Exception {
                return JSON_MAPPER.readTree(chartJson(range));
        }

        private static void assertPoint(
                        final JsonNode root,
                        final String label,
                        final String strokes,
                        final String par3,
                        final String par4,
                        final String par5
        ) {
                final int index = labelIndex(root, label);
                assertDecimal(seriesValue(root, "averageStrokes", index), new BigDecimal(strokes));
                assertDecimal(seriesValue(root, "averageStrokesPar3", index), new BigDecimal(par3));
                assertDecimal(seriesValue(root, "averageStrokesPar4", index), new BigDecimal(par4));
                assertDecimal(seriesValue(root, "averageStrokesPar5", index), new BigDecimal(par5));
        }

        private static void assertNullPoint(final JsonNode root, final int index) {
                for (final String field : AVERAGE_SERIES) {
                        final JsonNode value = seriesValue(root, field, index);
                        assertThat(value.isNull()).as(field).isTrue();
                }
        }

        private static void assertDecimal(final JsonNode value, final BigDecimal expected) {
                assertThat(value.isNull()).isFalse();
                assertThat(value.isNumber()).isTrue();
                assertThat(value.decimalValue()).isEqualByComparingTo(expected);
        }

        private static JsonNode requiredSeries(final JsonNode root, final String field) {
                assertThat(root.has(field)).as("missing JSON field %s", field).isTrue();
                final JsonNode series = root.get(field);
                assertThat(series.isArray()).as(field).isTrue();
                return series;
        }

        private static JsonNode seriesValue(final JsonNode root, final String field, final int index) {
                final JsonNode series = requiredSeries(root, field);
                assertThat(series.size()).as(field).isGreaterThan(index);
                return series.get(index);
        }

        private static int labelIndex(final JsonNode root, final String label) {
                final JsonNode labels = root.get("labels");
                assertThat(labels).as("labels").isNotNull();
                assertThat(labels.isArray()).isTrue();
                final List<String> texts = new ArrayList<>();
                for (final JsonNode node : labels) {
                        texts.add(node.asString());
                }
                assertThat(texts).contains(label);
                return texts.indexOf(label);
        }

        private static void assertAverageStrokesBindings(final String html) {
                assertThat(html).containsPattern("data\\.averageStrokes(?![A-Za-z0-9])");
                assertThat(html).contains("data.averageStrokesPar3");
                assertThat(html).contains("data.averageStrokesPar4");
                assertThat(html).contains("data.averageStrokesPar5");
        }
}
