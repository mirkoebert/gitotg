# SPEC: Refactor Analyze weaknesses

## Goal
Provide more insides of the weaknesses  

## Desired behavior
Package 'analytics'
Show a list of rule checks: Passed (green) or Not Passed (red), Name of the rule, Description, Reason, Suggested field to improve

## Technical notes
Add new class 'AnalyticsRule' with:
- String: Name of the rule
- String: Description
- List of String: Suggested Field to improve

Add new class 'AnalyticRuleResult'
- AnalyticsRule
- Boolean: Result
- String Reason

If a rule is evaluated but can't return a result, the Result is null.
If a rule is evaluated but can't return a result, the Reason contains the reason why no result can't be returned.
If a rule evaluation is true then set result to true
If a rule evaluation is false then set result to false

The rules evaluation is done by the service 'WeaknessAnalyzer', input for anlaysis is 'GolfSnapshot'. If GolfSnapshot can be extended.

AnalyticRuleResult:

| id | name | description | Suggested Field |
|----|------|-------------|---| 
| 1| Short Game | Handicap is below Short Game Index  | Short Game |
| 2| Lost Balls | Lost Balls is greater then 1 | Mental Game, Long Game |
| 3| High Handicaper | Handicap is over 20 | Mental Game, Short Game |
| 4| High High Handicaper Improvement | Handicap drops below 30 | Fitting |
| 5| Played Rounds Less Data| Played rounds below 10 | Playing |
| 6| Short Game Less Data | Count of Short Game Index entries below 10 | Short Game |
| 7| High Handicaper Improvement | Handicap drops below 18 | Fitting |
| 8| Last Played Round | If last played round date is older then one month | Playing |
| 9| Consistency | If consitency is over 2 | Course Management |



Show the AnalyticRuleResult as table on the page: analytics, AnalyticsPrimaryController
add icon to show result:
- null: gray
- success: red
- false: green

## Out of scope
Metric calculation, Metric types, Don't modify any other RestController
