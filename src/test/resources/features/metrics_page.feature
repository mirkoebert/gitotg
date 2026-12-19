Feature: Metrics page showing metrics
  The metrics page charts lost balls, double bogey+, bogey+, handicap, and eclectic and lets the player switch the time range.

  @metrics-page
  Scenario: Show metric page
    Given I am authenticated for the metrics page
    And I have only twenty played rounds for the same course over three years
    When I open the metrics page
    Then My metrics chart is shown
    And The selected time range is 'last year'
    And I can switch the time range to 'last two years' and 'all'
    And The chart updates dynamically when the time range is changed
    And The chart is responsive and works on mobile and desktop
    And Each metric is displayed with a distinct color
    And The tooltip shows exact values when hovering over data points
    And The chart contains all metric types: Lost Balls, Double Bogey+, Bogey+, Handicap, Eclectic, Consistency, Played Rounds
    And A legend below the chart explains each metric

  Scenario: average strokes carry into the current month
    Given I am authenticated for average strokes
    And I have ten Fischland par rounds on days 1 to 10 of the previous month
    When I open the metrics page
    Then the last year chart average strokes at the current month are "35.0", "3.0", "4.0" and "5.0"
    And the last year chart average strokes at the month before the previous month are null

  Scenario: average strokes are null with nine rounds
    Given I am authenticated for average strokes
    And I have nine Fischland par rounds in the previous month
    When I open the metrics page
    Then every last year average strokes entry is null

  Scenario: average strokes share one window across courses
    Given I am authenticated for average strokes
    And I have eleven Fischland par rounds and two Tessin sixes rounds in the previous month
    When I open the metrics page
    Then the last year chart average strokes at the current month are "35.0", "3.4", "4.5" and "5.2"

  Scenario: average strokes on All use every round of a full year
    Given I am authenticated for average strokes
    And I have twelve Fischland rounds in December of the current year
    When I open the metrics page
    Then the all chart average strokes at the current year are "36.5", "3.2", "4.2" and "5.2"
    And the all chart current year average strokes are not "35.0"

  Scenario: average strokes on All fall back when the year is short
    Given I am authenticated for average strokes
    And I have ten Fischland par rounds last June and three one-over rounds this March
    When I open the metrics page
    Then the all chart average strokes at the previous year are "35.0", "3.0", "4.0" and "5.0"
    And the all chart average strokes at the current year are "37.7", "3.3", "4.3" and "5.3"
    And the all chart current year average strokes are not null and not "44.0"

  Scenario: average strokes ignore another user
    Given I am authenticated for average strokes
    And I have ten Fischland par rounds on days 1 to 10 of the previous month
    And another user has a newer Tessin sixes round in the previous month
    When I open the metrics page
    Then the last year chart average strokes at the current month are "35.0", "3.0", "4.0" and "5.0"

  Scenario: average strokes appear in the legend
    Given I am authenticated for average strokes
    When I open the metrics page
    Then the metrics legend lists average strokes for all players
    And the German metrics page resolves average strokes message keys
    And the metrics page wires the average strokes series
    And the last year chart JSON contains the average strokes keys
